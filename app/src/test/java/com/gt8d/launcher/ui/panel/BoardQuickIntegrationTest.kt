package com.gt8d.launcher.ui.panel

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.boot.BootPhase
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.*
import com.gt8d.launcher.sets.Opening
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.ui.apps.AppListEntry
import com.gt8d.launcher.ui.gesture.twoFingerSwipe
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.IOException
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1400dp-h1000dp-mdpi")
class BoardQuickIntegrationTest : BoardComposeTest() {
    private val song = NowPlaying("music", "曲名", "歌手", null, 120_000, true, false, metaTitle = "曲名")
    private val music = BoardPlaybackState(BoardKind.Music, song, BoardPlaybackKey(Any(), Any()),
        setOf(BoardAction.Pause, BoardAction.Seek), Any())
    private fun binding(item: BoardPlaybackState) = BoardPanelBinding(item) { _, _, _ -> error("unexpected command") }
    private val playback = mutableStateOf<BoardPanelBinding?>(binding(music))
    private val mode = BoardDisplayMode()
    private val phase = MutableStateFlow(BootPhase.Idle)
    private val opening = MutableStateFlow<Opening?>(null)
    private var saved by mutableStateOf(Defaults.build(emptySet()).copy(boardEnabled = true, lyricsEnabled = false))
    private var tab by mutableStateOf(BoardTab.Board)
    private var height by mutableStateOf(700.dp)
    private var scale by mutableStateOf(1f)
    private var fail = false
    private var writes = 0
    private val events = mutableListOf<String>()
    private val menu = "board_quick_settings"
    private val info = { pkg: String -> AppInfo(pkg, pkg, null, true) }
    private val actions = PanelActions(
        { events += "play" }, { events += "seek" }, { events += it }, { events += "add" },
        {}, {}, { events += "list" }, { events += "settings" }, { events += "permission" },
        onSettings = { events += "device" }, onNewSet = { events += "new" },
    )

    private fun screen(side: PanelPlacement? = null, needsPermission: Boolean = side != null) = host {
        val home = side == null
        val state = PanelState(null, null, panelApps = listOf(info("app")), dockApps = listOf(info("dock")),
            dockStatus = DockStatus(true, null), settingsApp = info("device"), showCar = false,
            needsPermission = needsPermission, placement = side, lyricsEnabled = saved.lyricsEnabled,
            boardReduceMotion = saved.boardReduceMotion)
        val quick = BoardQuickSource({ saved }, playback, if (home) null else mode, phase, opening,
            save = { update ->
                writes++
                if (fail) throw IOException()
                saved = update(saved)
            })
        val player: @Composable () -> Unit = {
            val current = checkNotNull(playback.value)
            MusicBoard(state.copy(now = current.now), actions, current.playback.kind == BoardKind.Video,
                current.controls, current.playback.displayItemKey, onEdit = { events += "edit" },
                homeAppInfo = if (home) info else null, displayMode = mode)
        }
        BackHandler { events += "back" }
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
            Box(Modifier.size(if (home) 1290.dp else 506.dp, height).testTag("screen")
                .twoFingerSwipe { events += "swipe" }) {
                if (home) {
                    HomeWideContent(state, actions, saved, info, 0, {}, {}, quick = quick,
                        boardContent = if (saved.boardEnabled) player else null)
                } else {
                    BoardPanelContent(state, actions, tab, { tab = it }, apps = {
                        BoardAppsGrid(listOf(AppListEntry("app", "Main", "app")), emptyList(),
                            rememberLazyGridState(), { null }) { events += "app" }
                    }, quick = quick, board = player)
                }
            }
        }
    }

    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }
    private fun back() = update { controller.get().onBackPressedDispatcher.onBackPressed() }
    private fun toggle() = node("dock_status").performTouchInput { click() }
    private fun choose(label: String) = rule.onNodeWithText(label).performTouchInput { click() }
    private fun tap(point: Offset) = node("screen").performTouchInput { click(point) }

    private fun screenPixels() = node("screen").drawPanelPixels(rule,
        controller.get().findViewById<View>(android.R.id.content))

    private fun PixelMap.brightPixels(area: Rect): Set<Int> {
        val rect = area.translate(-bounds("screen").topLeft)
        return buildSet {
            for (y in rect.top.roundToInt() until rect.bottom.roundToInt()) {
                for (x in rect.left.roundToInt() until rect.right.roundToInt()) {
                    if (this@brightPixels[x, y].red > .6f) add(y * width + x)
                }
            }
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun splitMenuHidesArtistBelowItsEdgeAndRestoresTheSamePixelsOnDismiss() {
        height = 641.dp
        playback.value = binding(music.copy(nowPlaying = song.copy(artist = "Haru")))
        screen(PanelPlacement.Right, needsPermission = false)
        node("music_board").assertWidthIsEqualTo(405.dp)
        val artist = bounds("board_subtitle")
        val seek = bounds("board_seek")
        val before = screenPixels()
        toggle()
        val edge = bounds(menu).bottom
        assertTrue("artist=$artist edge=$edge seek=$seek", artist.top < edge && edge < artist.bottom)
        val strip = Rect(artist.left, edge, artist.right, seek.top)
        val original = before.brightPixels(strip)
        assertTrue(original.isNotEmpty())
        assertTrue(screenPixels().brightPixels(strip).isEmpty())
        tap(seek.center)
        node(menu).assertDoesNotExist()
        assertEquals(artist, bounds("board_subtitle"))
        assertEquals(seek, bounds("board_seek"))
        assertEquals(original, screenPixels().brightPixels(strip))
        assertTrue(events.isEmpty())
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun splitSetsMenuCoversTheWhiteBorderAndKeepsTheNextRowInPlace() {
        val state = PanelState(null, null, panelApps = emptyList(), dockApps = listOf(info("dock")),
            dockStatus = DockStatus(true, null), showCar = false, needsPermission = false,
            placement = PanelPlacement.Right, sets = saved.screenSets, currentSetIndex = 1, setAppInfo = info)
        val quick = BoardQuickSource({ saved }, playback, mode, phase, opening, save = {})
        host {
            Box(Modifier.size(506.dp, height).testTag("screen")) {
                BoardPanelContent(state, actions, BoardTab.Sets, {}, apps = {}, quick = quick, board = {})
            }
        }
        val origin = bounds("screen").topLeft
        val first = bounds("panel_set_set1").translate(-origin)
        val second = bounds("panel_set_set2").translate(-origin)
        val before = screenPixels()
        val top = bounds("panel_sets").translate(-origin).top.roundToInt()
        val columns = first.left.roundToInt() until first.right.roundToInt()
        assertEquals(Color.White, before[first.center.x.roundToInt(), top + 1])
        assertTrue(before.brightPixels(bounds("panel_set_set2")).isNotEmpty())

        toggle()
        val popup = bounds(menu).translate(-origin)
        assertTrue(top + 1 < popup.top && popup.bottom <= second.top)
        val open = screenPixels()
        for (x in columns) {
            for (y in top until popup.top.roundToInt()) assertEquals(BoardBackground, open[x, y])
            for (y in popup.bottom.roundToInt() until second.bottom.roundToInt()) assertEquals(before[x, y], open[x, y])
        }

        tap(second.center)
        node(menu).assertDoesNotExist()
        assertEquals(first, bounds("panel_set_set1").translate(-origin))
        assertEquals(second, bounds("panel_set_set2").translate(-origin))
        val closed = screenPixels()
        for (x in columns) {
            for (y in top until first.bottom.roundToInt()) assertEquals(before[x, y], closed[x, y])
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun homeMenuKeepsTheTitleVisibleBelowIt() {
        height = 641.dp
        screen()
        val title = bounds("board_title")
        val original = screenPixels().brightPixels(title)
        assertTrue(original.isNotEmpty())
        toggle()
        assertTrue(bounds(menu).bottom <= title.top)
        assertEquals(original, screenPixels().brightPixels(title))
    }

    @Test fun wideHomeKeepsLeftColumnAndRoutesOnlyTheChosenAction() {
        screen()
        node("dock_cell_row").assertDoesNotExist()
        val app = bounds("home_app_app")
        val player = node("home_player").getUnclippedBoundsInRoot()
        val header = bounds("board_app")
        val seek = bounds("board_seek")
        toggle()
        node(menu).checkInside(player)
        assertTrue(header.bottom <= bounds(menu).top && bounds(menu).bottom <= seek.top)
        node("home_app_app").assertDoesNotExist()
        tap(app.center)
        node(menu).assertDoesNotExist()
        assertEquals(app, bounds("home_app_app"))
        toggle()
        choose("歌詞")
        node("player_lyrics_toggle").assertIsOn()
        toggle()
        choose("曲の色")
        toggle()
        rule.onNodeWithText("曲の色").assertIsSelected()
        choose("設定")
        node(menu).assertDoesNotExist()
        node("dock_settings").performClick()
        node("dock_applist").performClick().performTouchInput { longClick() }
        rule.runOnIdle {
            assertEquals(2, writes)
            assertEquals(listOf("settings", "device", "list", "settings"), events)
        }
        update { saved = saved.copy(boardEnabled = false) }
        node("dock_status").assertHasNoClickAction()
        toggle()
        node(menu).assertDoesNotExist()
    }

    @Test fun leftSplitLyricsExpandsWithoutWritingThenBackClosesBeforeCollapse() {
        saved = saved.copy(lyricsEnabled = true)
        screen(PanelPlacement.Left)
        val body = node("music_board").getUnclippedBoundsInRoot()
        val header = bounds("board_expand")
        val seek = bounds("board_seek")
        toggle()
        node(menu).checkInside(body)
        val menuBounds = bounds(menu)
        assertTrue("body=$body expand=$header menu=$menuBounds seek=$seek",
            header.bottom <= menuBounds.top && menuBounds.bottom <= seek.top)
        val lyrics = rule.onNodeWithText("歌詞").assertIsNotSelected().fetchSemanticsNode().boundsInRoot
        assertTrue(lyrics.right < rule.onNodeWithText("設定").fetchSemanticsNode().boundsInRoot.left)
        choose("歌詞")
        node("player_lyrics_toggle").assertIsOn()
        assertEquals(0, writes)
        toggle()
        back()
        node(menu).assertDoesNotExist()
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        toggle()
        choose("歌詞")
        node("player_lyrics_toggle").assertIsOff()
        back()
        node("board_expand").assertContentDescriptionEquals("音楽を拡大")
        back()
        assertEquals(listOf("back"), events)
    }

    @Test fun rightSplitBlocksTabsDockEditingAndTwoFingerSwipeAndFollowsVisibleTab() {
        screen(PanelPlacement.Right)
        for (tag in listOf("board_tab_apps", "board_edit", "board_play", "dock_app_dock",
            "dock_applist", "permission_banner")) {
            val point = bounds(tag).center
            toggle()
            node(tag).assertDoesNotExist()
            tap(point)
            node(menu).assertDoesNotExist()
        }
        toggle()
        node("screen").performTouchInput {
            down(0, Offset(300f, 400f))
            down(1, Offset(300f, 440f))
            moveTo(0, Offset(100f, 400f))
            moveTo(1, Offset(100f, 440f))
            up(0)
            up(1)
        }
        update { tab = BoardTab.Apps }
        node(menu).assertDoesNotExist()
        val app = bounds("board_app_app/Main")
        toggle()
        rule.onNodeWithText("動きを減らす").assertIsDisplayed()
        rule.onNodeWithText("歌詞").assertDoesNotExist()
        assertTrue(bounds(menu).top >= app.top - 20f)
        toggle()
        node("board_tab_sets").performClick()
        toggle()
        choose("動きを減らす")
        node(menu).assertDoesNotExist()
        assertTrue(saved.boardReduceMotion)
        assertTrue(events.isEmpty())
        toggle()
        choose("設定")
        rule.runOnIdle { assertEquals(listOf("settings"), events) }
    }

    @Test fun changingTrackDuringPressAndFailedWriteNeverCommitASelection() {
        screen(PanelPlacement.Right)
        toggle()
        for (label in listOf("歌詞", "曲の色")) {
            rule.onNodeWithText(label).performTouchInput { down(center) }
            update { playback.value = binding(music.copy(displayItemKey = Any(), key = BoardPlaybackKey(Any(), Any()))) }
            node("screen").performTouchInput { up() }
            rule.runOnIdle { assertEquals(0, writes); assertNull(mode.expandedPackage) }
        }
        fail = true
        choose("曲の色")
        node(menu).assertDoesNotExist()
        assertEquals(1, writes)
        toggle()
        rule.onNodeWithText("曲の色").assertIsNotSelected()
        update { playback.value = binding(music.copy(displayItemKey = null)) }
        rule.onNodeWithText("曲の色").assertDoesNotExist()
        rule.onNodeWithText("歌詞").assertDoesNotExist()
        update { phase.value = BootPhase.Countdown }
        node(menu).assertDoesNotExist()
        toggle()
        node(menu).assertDoesNotExist()
        update { phase.value = BootPhase.Done }
        toggle()
        node(menu).assertExists()
        update { opening.value = Opening("a", "b", 0) }
        node(menu).assertDoesNotExist()
    }

    @Test fun shortScrolledSplitUsesOnlyBodyAndReducedMotionReleasesItImmediately() {
        height = 250.dp
        scale = 1.3f
        saved = saved.copy(boardReduceMotion = true)
        screen(PanelPlacement.Left)
        node("board_play").performScrollTo()
        val body = bounds("music_board")
        toggle()
        assertEquals(body, bounds("board_quick_page"))
        rule.onNodeWithText("設定").performScrollTo().assertIsDisplayed()
        rule.mainClock.autoAdvance = false
        try {
            node("dock_status").performSemanticsAction(SemanticsActions.OnClick)
            rule.runOnIdle { Snapshot.sendApplyNotifications() }
            rule.mainClock.advanceTimeByFrame()
            node(menu).assertDoesNotExist()
            node("board_play").assertIsDisplayed()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun rapidReopenAndExitBlockOldTargetsForIdleAndVideo() {
        playback.value = binding(BoardPlaybackState())
        screen()
        val app = bounds("home_app_app").center
        toggle()
        rule.onNodeWithText("動きを減らす").assertIsDisplayed()
        update { playback.value = binding(music.copy(kind = BoardKind.Video)) }
        rule.onNodeWithText("曲の色").assertDoesNotExist()
        rule.mainClock.autoAdvance = false
        try {
            back()
            rule.mainClock.advanceTimeBy(48)
            node(menu).assertExists()
            rule.onNodeWithText("設定").assertDoesNotExist()
            tap(app)
            toggle()
            rule.mainClock.advanceTimeBy(208)
            rule.onNodeWithText("設定").assertIsDisplayed()
            back()
            rule.mainClock.advanceTimeBy(180)
            node(menu).assertDoesNotExist()
            tap(app)
            rule.runOnIdle { assertEquals(listOf("app"), events) }
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }
}
