package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.ui.layout.textLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class HomeBoardLayoutTest : BoardComposeTest() {
    private val song = NowPlaying(
        Defaults.PKG_APPLE_MUSIC, "曲名", "歌手", null, 120_000L,
        playing = true, hasFavorite = true, metaTitle = "曲名",
    )
    private var state by mutableStateOf(PanelState(
        now = song, idleApp = null, position = { 30_000L },
        panelApps = emptyList(), dockApps = emptyList(), dockStatus = DockStatus(false, false),
        showCar = false, needsPermission = false,
    ))
    private var app by mutableStateOf(AppInfo(song.pkg, "音楽アプリ", null, true))
    private var video by mutableStateOf(false)
    private var itemKey by mutableStateOf(Any())
    private var controls by mutableStateOf(BoardControls(true, true, true, true, true))
    private var layout by mutableStateOf(BoardLayout())
    private val launches = mutableListOf<String>()
    private val edits = mutableListOf<Boolean>()
    private val media = mutableListOf<MediaAction>()
    private val seeks = mutableListOf<Long>()
    private var actions by mutableStateOf(PanelActions(
        onMediaAction = { media += it }, onSeek = { seeks += it }, onLaunch = { launches += it },
        onAdd = {}, onHome = {}, onCar = {}, onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {},
        onToggleLyrics = { state = state.copy(lyricsEnabled = !state.lyricsEnabled) },
    ))

    private fun board(
        width: Int = 430, height: Int = 614, scale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) = host {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, scale),
            LocalLayoutDirection provides direction,
        ) {
            MusicBoard(
                state, actions, video, controls, itemKey, Modifier.size(width.dp, height.dp),
                layout = layout, onEdit = { edits += it },
                homeAppInfo = { pkg ->
                    check(pkg == app.pkg)
                    app
                },
            )
        }
    }

    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    private fun noClock() {
        node("board_clock").assertDoesNotExist()
        node("clock").assertDoesNotExist()
    }

    private fun touch(tag: String) = node(tag).assertIsDisplayed()
        .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)

    private fun atBottom(tag: String) {
        val board = node("music_board").getUnclippedBoundsInRoot()
        val last = node(tag).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(board.bottom, last.bottom)
    }

    @Test fun musicFitsHomeAndOpensOnlyAnInstalledPlayer() {
        board()
        noClock()
        node("music_board").assertWidthIsEqualTo(430.dp).assertHeightIsEqualTo(614.dp)
        node("board_art").assertDoesNotExist()
        node("board_music").assertHasNoClickAction()
        touch("board_app").assertTextEquals(app.label).performClick()
        assertEquals(listOf(song.pkg), launches)
        touch("board_edit").performClick()
        assertEquals(listOf(false), edits)
        touch("board_favorite").performClick()
        touch("board_play").performClick()
        assertEquals(listOf(MediaAction.Favorite, MediaAction.Pause), media)
        assertTrue(bounds("board_play").bottom < bounds("board_weather").top)
        assertTrue(bounds("board_weather").right < bounds("board_date").left)
        atBottom("board_date")
        update { app = app.copy(installed = false) }
        node("board_app").assertHasNoClickAction()
        node("board_app_name").assertTextEquals(app.label)
    }

    @Test fun narrowLeftDockKeepsLongAppNameAndExpandedLyricsInsideBoard() {
        val icon = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).asImageBitmap()
        app = app.copy(icon = icon, label = "長い音楽アプリの名前".repeat(10))
        state = state.copy(lyrics = LyricsState.Plain("歌詞の一行目"))
        board(width = 360, scale = 1.3f, direction = LayoutDirection.Rtl)
        val name = rule.onNodeWithTag("board_app_name", useUnmergedTree = true).assertTextEquals(app.label)
        val iconBounds = rule.onNodeWithTag("board_app_icon", useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(1, name.textLayout().lineCount)
        assertTrue(iconBounds.right < name.fetchSemanticsNode().boundsInRoot.left)
        assertTrue(name.fetchSemanticsNode().boundsInRoot.right <= bounds("board_edit").left)
        assertTrue(bounds("board_edit").right <= bounds("board_expand").left)
        assertTrue(bounds("board_prev").right < bounds("board_play").left)
        assertTrue(bounds("board_play").right < bounds("board_next").left)
        touch("board_app").performClick()
        assertEquals(listOf(song.pkg), launches)
        touch("board_edit")
        touch("board_play")
        atBottom("board_weather")
        node("player_lyrics_toggle").assertDoesNotExist()
        touch("board_expand").performClick()
        noClock()
        node("board_edit").assertDoesNotExist()
        node("board_date").assertDoesNotExist()
        touch("player_lyrics_toggle").assertIsOff().performClick()
        node("player_lyrics").assertIsDisplayed()
        rule.onNodeWithText("歌詞の一行目").assertIsDisplayed()
        assertEquals(node("music_board").getUnclippedBoundsInRoot(), node("board_music").getUnclippedBoundsInRoot())
        touch("board_play")
        touch("player_lyrics_toggle").assertIsOn().performClick()
        node("player_lyrics").assertDoesNotExist()
        update { controller.get().onBackPressedDispatcher.onBackPressed() }
        touch("board_edit")
        atBottom("board_date")
        node("board_expand").performClick()
        update { itemKey = Any() }
        node("board_date").assertIsDisplayed()
    }

    @Test fun videoReplacesExpandedMusicWithHeadingTilesAndSmallPlayer() {
        board(width = 360, scale = 1.3f)
        node("board_expand").performClick()
        update {
            video = true
            app = AppInfo(Defaults.PKG_YOUTUBE, "YouTube", null, true)
            state = state.copy(now = song.copy(pkg = app.pkg, title = "本編", artist = "配信元", hasFavorite = false))
            controls = controls.copy(previous = false)
        }
        noClock()
        node("board_heading").assertTextEquals("YouTube").assertHasNoClickAction()
        node("board_title").assertTextEquals("本編")
        node("board_subtitle").assertTextEquals("配信元")
        for (tag in listOf("board_music", "board_app", "board_expand", "player_lyrics_toggle",
            "board_prev", "board_favorite", "board_times")) node(tag).assertDoesNotExist()
        touch("board_edit").performClick()
        assertEquals(listOf(false), edits)
        assertTrue(bounds("board_edit").bottom < bounds("board_weather").top)
        assertTrue(bounds("board_weather").bottom < bounds("board_video").top)
        assertTrue(bounds("board_weather").height > bounds("board_video").height)
        atBottom("board_video")
        touch("board_seek")
        touch("board_play").performClick()
        touch("board_next").performClick()
        assertEquals(listOf(MediaAction.Pause, MediaAction.Next), media)
        update { state = state.copy(now = state.now?.copy(artist = app.label, durationMs = null)) }
        node("board_subtitle").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        atBottom("board_video")
        update { video = false }
        touch("board_app").performClick()
        assertEquals(listOf(Defaults.PKG_YOUTUBE), launches)
        node("board_date").assertIsDisplayed()
    }

    @Test fun idleGivesUnusedSpaceToWidgetsAndOpensConfiguredApp() {
        val idle = AppInfo("idle", "設定したアプリ", null, true)
        state = state.copy(now = null, idleApp = idle)
        board()
        noClock()
        node("board_heading").assertTextEquals("ウィジェット")
        node("board_music").assertDoesNotExist()
        node("board_video").assertDoesNotExist()
        touch("board_edit").performClick()
        assertEquals(listOf(false), edits)
        assertTrue(bounds("board_edit").bottom < bounds("board_date").top)
        assertTrue(bounds("board_date").bottom < bounds("board_idle_open").top)
        atBottom("board_idle_open")
        touch("board_idle_open").performClick()
        assertEquals(listOf(idle.pkg), launches)
        update { state = state.copy(idleApp = idle.copy(installed = false)) }
        node("board_idle_open").assertDoesNotExist()
        atBottom("board_date")
        update { state = state.copy(idleApp = null) }
        atBottom("board_weather")
    }

    @Test fun twoSlotsAndWideSlotKeepEditTargetsOnLeftDock() {
        layout = BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Empty)
        board(width = 600, direction = LayoutDirection.Rtl)
        assertTrue(bounds("board_add_left").right < bounds("board_add_right").left)
        touch("board_add_right").performClick()
        touch("board_add_left").performClick()
        update { layout = BoardLayout(wide = true, single = BoardWidget.Calendar) }
        node("board_date").assertWidthIsEqualTo(600.dp)
        node("board_weather").assertDoesNotExist()
        touch("board_edit").performClick()
        update { layout = layout.copy(single = BoardWidget.Empty) }
        node("board_add_right").assertDoesNotExist()
        touch("board_add_left").assertWidthIsEqualTo(600.dp).performClick()
        assertEquals(listOf(true, false, false, false), edits)
    }

    @Test fun shortBoardScrollsWithoutInventingMissingActionsOrMetadata() {
        app = app.copy(label = "", installed = false)
        state = state.copy(now = song.copy(title = "", artist = null, durationMs = null,
            metaTitle = null, hasFavorite = false))
        controls = BoardControls(false, false, false, true, true)
        board(width = 360, height = 116, scale = 1.3f)
        node("board_app_name").assertTextEquals(song.pkg)
        node("board_app_icon").assertDoesNotExist()
        node("board_app").assertHasNoClickAction()
        node("board_title").assertTextEquals("曲名未取得")
        for (tag in listOf("board_subtitle", "board_prev", "board_play", "board_seek", "board_favorite")) {
            node(tag).assertDoesNotExist()
        }
        node("board_next").performScrollTo()
        touch("board_next").performClick()
        assertEquals(listOf(MediaAction.Next), media)
        node("board_date").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(116.dp)
        node("board_expand").performScrollTo().performClick()
        node("player_lyrics_toggle").assertDoesNotExist()
    }

    @Test fun replacingSeekTargetCancelsDragWithoutCollapsingMusic() {
        board()
        node("board_expand").performClick()
        touch("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.onNodeWithText("0:30").assertDoesNotExist()
        val nextSeeks = mutableListOf<Long>()
        update { actions = actions.copy(onSeek = { nextSeeks += it }) }
        node("board_seek").performTouchInput { up() }
        node("board_date").assertDoesNotExist()
        assertTrue(seeks.isEmpty())
        assertTrue(nextSeeks.isEmpty())
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(1f, centerY))
            up()
        }
        rule.runOnIdle { assertEquals(listOf(0L), nextSeeks) }
    }
}
