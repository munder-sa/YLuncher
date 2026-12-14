package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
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
    private var backs = 0
    private val media = mutableListOf<MediaAction>()
    private val seeks = mutableListOf<Long>()
    private var actions by mutableStateOf(PanelActions(
        onMediaAction = { media += it }, onSeek = { seeks += it }, onLaunch = { launches += it },
        onAdd = {}, onHome = {}, onCar = {}, onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {},
        onToggleLyrics = { state = state.copy(lyricsEnabled = !state.lyricsEnabled) },
    ))

    private fun board(
        width: Int = 430, height: Int = 614, scale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr, home: Boolean = true,
    ) = host {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, scale),
            LocalLayoutDirection provides direction,
        ) {
            BackHandler { backs++ }
            MusicBoard(
                state, actions, video, controls, itemKey, Modifier.size(width.dp, height.dp),
                layout = layout, onEdit = { edits += it },
                homeAppInfo = if (!home) null else { pkg ->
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

    private fun playerOnly() {
        for (tag in listOf("board_clock", "clock", "board_edit", "board_expand", "board_editor",
            "board_add_left", "board_add_right", "board_weather", "board_date", "board_rain_tile")) {
            node(tag).assertDoesNotExist()
        }
        rule.onNodeWithText("ウィジェット").assertDoesNotExist()
        assertTrue(edits.isEmpty())
    }

    private fun touch(tag: String) = node(tag).assertIsDisplayed()
        .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)

    private fun fillsBoard(tag: String) {
        val board = node("music_board").getUnclippedBoundsInRoot()
        assertEquals(board, node(tag).assertIsDisplayed().getUnclippedBoundsInRoot())
    }

    @Test fun homeStaysFullHeightThroughoutTrackArtworkAndLyricsChanges() {
        board()
        val play = bounds("board_play")
        val seek = bounds("board_seek")
        rule.mainClock.autoAdvance = false
        try {
            update {
                itemKey = Any()
                state = state.copy(now = song.copy(title = "次の曲", metaTitle = "次の曲",
                    artwork = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)),
                    lyrics = LyricsState.Plain("歌詞"))
            }
            for (time in listOf(16L, 64L, 96L)) {
                rule.mainClock.advanceTimeBy(time)
                fillsBoard("board_music")
                fillsBoard("board_art")
                assertEquals(play, bounds("board_play"))
                assertEquals(seek, bounds("board_seek"))
                node("board_expand").assertDoesNotExist()
                if (time == 16L) node("player_lyrics_toggle").performClick()
            }
            node("player_lyrics").assertIsDisplayed()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun homeMusicAcceptsBothEndsOfTheWideButtonWithoutMovingOtherControls() {
        board(width = 430)
        playerOnly()
        checkTransport(148.dp, 92.dp, 92.5.dp, "一時停止")
        val play = bounds("board_play")
        val next = bounds("board_next")
        node("board_play").performTouchInput { click(Offset(2f, centerY)) }
        update {
            state = state.copy(now = song.copy(playing = false))
            controls = controls.copy(previous = false)
        }
        checkTransport(148.dp, 92.dp, 92.5.dp, "再生", previous = false)
        assertEquals(play, bounds("board_play"))
        assertEquals(next, bounds("board_next"))
        val origin = bounds("board_music").topLeft
        node("board_music").performTouchInput { click(Offset(play.right - 2f, play.center.y) - origin) }
        assertEquals(listOf(MediaAction.Pause, MediaAction.Play), media)
    }

    @Test @Config(qualifiers = "w900dp-h1000dp-238dpi")
    fun narrowHomeSizesMusicAndVideoFromActualWidthWithMissingNeighbors() {
        board(width = 360, scale = 1.3f, direction = LayoutDirection.Rtl)
        checkTransport(122.dp, 92.dp, 75.dp, "一時停止")
        val previous = bounds("board_prev")
        val next = bounds("board_next")
        val origin = bounds("board_music").topLeft
        update { controls = controls.copy(next = false) }
        checkTransport(122.dp, 92.dp, 75.dp, "一時停止", next = false)
        assertEquals(previous, bounds("board_prev"))
        node("board_music").performTouchInput { click(next.center - origin) }
        assertTrue(media.isEmpty())
        update {
            video = true
            controls = controls.copy(previous = false, next = true)
            state = state.copy(now = song.copy(playing = false))
        }
        playerOnly()
        fillsBoard("board_video")
        checkTransport(112.dp, 72.dp, 80.dp, "再生", previous = false)
        node("board_play").performTouchInput { click(Offset(width - 2f, centerY)) }
        assertEquals(listOf(MediaAction.Play), media)
    }

    @Test fun musicFitsHomeAndOpensOnlyAnInstalledPlayer() {
        board()
        playerOnly()
        fillsBoard("board_music")
        node("music_board").assertWidthIsEqualTo(430.dp).assertHeightIsEqualTo(614.dp)
        node("board_art").assertDoesNotExist()
        node("board_music").assertHasNoClickAction()
        touch("board_app").assertTextEquals(app.label).performClick()
        assertEquals(listOf(song.pkg), launches)
        touch("player_lyrics_toggle").assertIsOff()
        touch("board_seek")
        node("board_times").assertIsDisplayed()
        touch("board_favorite").performClick()
        touch("board_play").performClick()
        assertEquals(listOf(MediaAction.Favorite, MediaAction.Pause), media)
        assertTrue(bounds("board_app").bottom < bounds("board_title").top)
        assertTrue(bounds("board_play").top > bounds("board_music").center.y)
        node("board_play").assertHeightIsEqualTo(92.dp)
        update { app = app.copy(installed = false) }
        node("board_app").assertHasNoClickAction()
        node("board_app_name").assertTextEquals(app.label)
    }

    @Test fun narrowLeftDockKeepsLongAppNameAndExpandedLyricsInsideBoard() {
        val artwork = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        app = app.copy(icon = artwork.asImageBitmap(), label = "長い音楽アプリの名前".repeat(10))
        state = state.copy(now = song.copy(artwork = artwork), lyrics = LyricsState.Plain("歌詞の一行目"))
        board(width = 360, scale = 1.3f, direction = LayoutDirection.Rtl)
        playerOnly()
        fillsBoard("board_art")
        val name = rule.onNodeWithTag("board_app_name", useUnmergedTree = true).assertTextEquals(app.label)
        val iconBounds = rule.onNodeWithTag("board_app_icon", useUnmergedTree = true)
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(1, name.textLayout().lineCount)
        assertTrue(iconBounds.right < name.fetchSemanticsNode().boundsInRoot.left)
        assertTrue(name.fetchSemanticsNode().boundsInRoot.right <= bounds("player_lyrics_toggle").left)
        assertTrue(bounds("player_lyrics_toggle").right <= bounds("board_music").right)
        assertTrue(bounds("board_prev").right < bounds("board_play").left)
        assertTrue(bounds("board_play").right < bounds("board_next").left)
        touch("board_app").performClick()
        assertEquals(listOf(song.pkg), launches)
        touch("board_play")
        touch("player_lyrics_toggle").assertIsOff().performClick()
        playerOnly()
        node("player_lyrics").assertIsDisplayed()
        rule.onNodeWithText("歌詞の一行目").assertIsDisplayed()
        assertEquals(node("music_board").getUnclippedBoundsInRoot(), node("board_music").getUnclippedBoundsInRoot())
        touch("board_play")
        touch("player_lyrics_toggle").assertIsOn().performClick()
        node("player_lyrics").assertDoesNotExist()
        fillsBoard("board_art")
        update { controller.get().onBackPressedDispatcher.onBackPressed() }
        assertEquals(1, backs)
        fillsBoard("board_music")
        update { itemKey = Any() }
        playerOnly()
        fillsBoard("board_music")
        touch("player_lyrics_toggle").assertIsOff()
    }

    @Test fun videoReplacesLyricsWithAppNameAndCenteredControls() {
        state = state.copy(lyrics = LyricsState.Plain("歌詞の一行目"))
        board(width = 360, scale = 1.3f)
        touch("player_lyrics_toggle").performClick()
        node("player_lyrics").assertIsDisplayed()
        update {
            video = true
            app = AppInfo(Defaults.PKG_YOUTUBE, "YouTube", null, true)
            state = state.copy(now = song.copy(pkg = app.pkg, title = "本編", artist = "配信元",
                artwork = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888), hasFavorite = false))
            controls = controls.copy(previous = false)
        }
        playerOnly()
        fillsBoard("board_video")
        node("board_heading").assertTextEquals("YouTube").assertHasNoClickAction()
        node("board_title").assertTextEquals("本編")
        node("board_subtitle").assertTextEquals("配信元")
        for (tag in listOf("board_music", "board_app", "board_expand", "player_lyrics_toggle",
            "board_prev", "board_favorite", "board_times", "board_art", "player_lyrics")) node(tag).assertDoesNotExist()
        assertTrue(bounds("board_heading").bottom < bounds("board_title").top)
        assertTrue(bounds("board_title").bottom <= bounds("board_subtitle").top)
        assertTrue(bounds("board_subtitle").bottom <= bounds("board_seek").top)
        assertTrue(bounds("board_seek").bottom <= bounds("board_play").top)
        val frame = bounds("board_video")
        assertEquals(bounds("board_heading").top - frame.top, frame.bottom - bounds("board_play").bottom, 1f)
        touch("board_seek")
        touch("board_play").performClick()
        touch("board_next").performClick()
        assertEquals(listOf(MediaAction.Pause, MediaAction.Next), media)
        update { state = state.copy(now = state.now?.copy(artist = app.label, durationMs = null)) }
        node("board_subtitle").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        fillsBoard("board_video")
        playerOnly()
        update { video = false }
        touch("board_app").performClick()
        assertEquals(listOf(Defaults.PKG_YOUTUBE), launches)
        fillsBoard("board_music")
        playerOnly()
    }

    @Test fun idleCentersConfiguredAppAndHasNoActionWhenMissing() {
        val idle = AppInfo("idle", "設定したアプリ", null, true)
        state = state.copy(now = null, idleApp = idle)
        board()
        playerOnly()
        node("board_heading").assertDoesNotExist()
        node("board_music").assertDoesNotExist()
        node("board_video").assertDoesNotExist()
        rule.onNodeWithText(idle.label).assertIsDisplayed()
        assertEquals(bounds("music_board").center.y, bounds("board_idle_open").center.y, 0f)
        touch("board_idle_open").assertContentDescriptionEquals("設定したアプリを開く").performClick()
        assertEquals(listOf(idle.pkg), launches)
        fun emptyPlayer() {
            playerOnly()
            node("board_idle_open").assertDoesNotExist()
            rule.onAllNodes(hasClickAction()).assertCountEquals(0)
            val message = rule.onNodeWithText("再生中のメディアはありません").assertIsDisplayed()
            assertEquals(bounds("music_board").center.y, message.fetchSemanticsNode().boundsInRoot.center.y, .5f)
        }
        update { state = state.copy(idleApp = idle.copy(installed = false)) }
        emptyPlayer()
        update { state = state.copy(idleApp = null) }
        emptyPlayer()
        assertEquals(listOf(idle.pkg), launches)
    }

    @Test fun homeIgnoresEmptyAndWideSlotsAcrossPlaybackStates() {
        layout = BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Empty)
        board(width = 600, direction = LayoutDirection.Rtl)
        playerOnly()
        fillsBoard("board_music")
        update { video = true }
        playerOnly()
        fillsBoard("board_video")
        update { layout = BoardLayout(wide = true, single = BoardWidget.Rain) }
        playerOnly()
        update { state = state.copy(now = null) }
        playerOnly()
        update { layout = layout.copy(single = BoardWidget.Empty) }
        playerOnly()
        rule.onNodeWithText("再生中のメディアはありません").assertIsDisplayed()
    }

    @Test fun twoSlotsAndWideSlotKeepEditTargetsOnLeftDock() {
        layout = BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Empty)
        board(width = 600, direction = LayoutDirection.Rtl, home = false)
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
        playerOnly()
        node("board_music").assertHeightIsAtLeast(116.dp)
        node("board_app").performScrollTo().assertIsDisplayed()
        node("player_lyrics_toggle").assertDoesNotExist()
    }

    @Test fun shortestVideoScrollsFromAppNameToActions() {
        video = true
        board(width = 320, height = 116, scale = 1.3f)
        playerOnly()
        node("board_heading").assertIsDisplayed().assertTextEquals(app.label)
        node("board_seek").performScrollTo()
        touch("board_seek")
        node("board_play").performScrollTo()
        touch("board_play").performClick()
        assertEquals(listOf(MediaAction.Pause), media)
        node("board_heading").performScrollTo().assertIsDisplayed()
    }

    @Test fun replacingSeekTargetCancelsDragWithoutCollapsingMusic() {
        board()
        fillsBoard("board_music")
        playerOnly()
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
