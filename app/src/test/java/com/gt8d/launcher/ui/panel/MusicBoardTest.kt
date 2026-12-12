package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricLine
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.ui.home.LocalLyricsDetailSemantics
import com.gt8d.launcher.ui.layout.ClockLayoutObserver
import com.gt8d.launcher.ui.layout.LocalClockLayoutObserver
import com.gt8d.launcher.ui.layout.textLayout
import com.gt8d.launcher.ui.theme.LauncherTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

abstract class BoardComposeTest {
    @get:Rule val rule = createEmptyComposeRule()
    protected lateinit var controller: ActivityController<ComponentActivity>

    protected fun host(content: @Composable () -> Unit) {
        controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        controller.get().setContent { LauncherTheme { content() } }
        controller.visible()
    }

    protected fun node(tag: String) = rule.onNodeWithTag(tag)
    protected fun bounds(tag: String) = node(tag).fetchSemanticsNode().boundsInRoot

    @After fun cleanup() {
        if (::controller.isInitialized) controller.pause().stop().destroy()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp")
class MusicBoardTest : BoardComposeTest() {
    private val song = NowPlaying(
        Defaults.PKG_APPLE_MUSIC, "曲名", "歌手", null, 120_000L, playing = true,
        hasFavorite = true, metaTitle = "曲名",
    )
    private val position = mutableLongStateOf(30_000L)
    private var state by mutableStateOf(PanelState(
        now = song, idleApp = null, position = { position.longValue },
        panelApps = emptyList(), dockApps = emptyList(), dockStatus = DockStatus(false, false),
        showCar = false, needsPermission = false,
    ))
    private var video by mutableStateOf(false)
    private var itemKey by mutableStateOf(Any())
    private var controls by mutableStateOf(BoardControls(
        play = true, pause = true, previous = true, next = true, seek = true,
    ))
    private val media = mutableListOf<MediaAction>()
    private val seeks = mutableListOf<Long>()
    private val launches = mutableListOf<String>()
    private val actions = PanelActions(
        onMediaAction = { media += it }, onSeek = { seeks += it }, onLaunch = { launches += it },
        onAdd = {}, onHome = {}, onCar = {}, onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {},
        onToggleLyrics = { state = state.copy(lyricsEnabled = !state.lyricsEnabled) },
    )
    private var clockMeasures = 0
    private val observer = ClockLayoutObserver { _, _ -> clockMeasures++ }

    private fun board(width: Int = 405, height: Int = 545, direction: LayoutDirection = LayoutDirection.Ltr) {
        host {
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalClockLayoutObserver provides observer,
                LocalLyricsDetailSemantics provides true,
            ) {
                MusicBoard(state, actions, video, controls, itemKey, Modifier.size(width.dp, height.dp))
            }
        }
    }

    private fun touch(tag: String) = node(tag).assertIsDisplayed()
        .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)

    @Test fun musicWithoutArtworkKeepsControlsAndBothTiles() {
        board()
        node("board_music").assertIsDisplayed().assertHasNoClickAction()
        node("board_art").assertDoesNotExist()
        node("board_video").assertDoesNotExist()
        node("board_clock").assertIsDisplayed()
        node("board_title").assertTextEquals("曲名")
        node("board_subtitle").assertTextEquals("歌手")
        node("board_weather").assertIsDisplayed()
        node("board_date").assertIsDisplayed()
        assertTrue(bounds("board_music").bottom < bounds("board_weather").top)
        assertTrue(bounds("board_weather").right < bounds("board_date").left)
        touch("board_expand")
        touch("board_seek")
        touch("board_favorite").performClick()
        touch("board_prev").performClick()
        touch("board_play").assertContentDescriptionEquals("一時停止").performClick()
        touch("board_next").performClick()
        rule.runOnIdle { state = state.copy(now = song.copy(playing = false)) }
        touch("board_play").assertContentDescriptionEquals("再生").performClick()
        assertEquals(listOf(MediaAction.Favorite, MediaAction.Prev, MediaAction.Pause,
            MediaAction.Next, MediaAction.Play), media)
        assertTrue(launches.isEmpty())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
    fun longMetadataAndArtworkStayInsideMusicPlayerOnLeftPanel() {
        val title = "長い曲名".repeat(24)
        val artist = "長いアーティスト名".repeat(12)
        val art = Bitmap.createBitmap(32, 16, Bitmap.Config.ARGB_8888)
        state = state.copy(now = song.copy(title = title, artist = artist, artwork = art))
        board(direction = LayoutDirection.Rtl)
        node("board_art").assertIsDisplayed().assertHasNoClickAction()
        assertEquals(bounds("board_music"), bounds("board_art"))
        for ((tag, value) in listOf("board_title" to title, "board_subtitle" to artist)) {
            assertEquals(1, node(tag).assertTextEquals(value).textLayout().lineCount)
            assertTrue(bounds(tag).right <= bounds("board_favorite").left)
        }
        assertTrue(bounds("board_prev").right < bounds("board_play").left)
        assertTrue(bounds("board_play").right < bounds("board_next").left)
        assertTrue(bounds("board_weather").right < bounds("board_date").left)
    }

    @Test fun videoIgnoresArtworkAndKeepsPlayCenteredWithEitherSideMissing() {
        video = true
        state = state.copy(now = song.copy(pkg = Defaults.PKG_UNEXT, title = "本編",
            hasFavorite = false, artwork = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)))
        controls = controls.copy(next = false)
        board(width = 700)
        node("board_video").assertIsDisplayed()
        node("board_art").assertDoesNotExist()
        node("board_expand").assertDoesNotExist()
        node("board_music").assertDoesNotExist()
        node("board_favorite").assertDoesNotExist()
        node("board_title").assertTextEquals("本編")
        node("board_subtitle").assertTextEquals("U-NEXT")
        assertTrue(bounds("board_clock").bottom < bounds("board_date").top)
        assertTrue(bounds("board_weather").bottom < bounds("board_video").top)
        touch("board_seek")
        touch("board_prev")
        node("board_next").assertDoesNotExist()
        fun assertCentered() {
            touch("board_play")
            assertEquals(bounds("board_video").center.x, bounds("board_play").center.x, 1f)
        }
        assertCentered()
        rule.runOnIdle { controls = controls.copy(previous = false, next = true) }
        node("board_prev").assertDoesNotExist()
        touch("board_next")
        assertCentered()
        rule.runOnIdle { controls = controls.copy(next = false) }
        assertCentered()
        node("board_prev").assertDoesNotExist()
        node("board_next").assertDoesNotExist()
    }

    @Test fun missingVideoTitleAndUnsupportedOperationsDoNotLeaveStaleTargets() {
        board()
        rule.runOnIdle {
            video = true
            state = state.copy(now = song.copy(pkg = "com.netflix.mediaclient", title = "", metaTitle = null,
                artist = null, hasFavorite = false))
            controls = controls.copy(previous = false, pause = false, seek = false)
        }
        node("board_title").assertTextEquals("Netflix")
        node("board_subtitle").assertDoesNotExist()
        node("board_prev").assertDoesNotExist()
        node("board_play").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        node("board_favorite").assertDoesNotExist()
        touch("board_next").performClick()
        assertEquals(listOf(MediaAction.Next), media)
        rule.runOnIdle {
            state = state.copy(now = song.copy(playing = false, durationMs = null))
            controls = controls.copy(play = false, pause = true, seek = true)
        }
        node("board_play").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        rule.runOnIdle { state = state.copy(now = song.copy(durationMs = 0L)) }
        node("board_seek").assertDoesNotExist()
    }

    @Test fun expansionEndsOnRetapBackItemChangeAndVideo() {
        board()
        node("board_expand").performClick()
        node("board_weather").assertDoesNotExist()
        node("board_date").assertDoesNotExist()
        assertEquals(bounds("music_board"), bounds("board_music"))
        node("board_expand").assertContentDescriptionEquals("ボードに戻る").performClick()
        node("board_date").assertIsDisplayed()
        node("board_expand").performClick()
        rule.runOnIdle { controller.get().onBackPressedDispatcher.onBackPressed() }
        node("board_date").assertIsDisplayed()
        node("board_expand").performClick()
        rule.runOnIdle { state = state.copy(now = song.copy(playing = false)) }
        node("board_date").assertDoesNotExist()
        rule.runOnIdle { itemKey = Any() }
        node("board_date").assertIsDisplayed()
        node("board_expand").performClick()
        rule.runOnIdle { video = true }
        node("board_video").assertIsDisplayed()
        node("board_date").assertIsDisplayed()
        rule.runOnIdle { video = false }
        node("board_date").assertIsDisplayed()
    }

    @Test fun seekUpdatesTimesWithoutMeasuringClockAndCommitsOnlyOnRelease() {
        board()
        rule.onNodeWithText("0:30").assertIsDisplayed()
        rule.onNodeWithText("-1:30").assertIsDisplayed()
        val before = rule.runOnIdle { clockMeasures }
        assertTrue(before > 0)
        rule.runOnIdle { position.longValue = 65_900L }
        rule.onNodeWithText("1:05").assertIsDisplayed()
        rule.onNodeWithText("-0:55").assertIsDisplayed()
        rule.runOnIdle { assertEquals(before, clockMeasures) }
        node("board_seek").performTouchInput { click(center) }
        assertTrue(seeks.isEmpty())
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.runOnIdle { assertTrue(seeks.isEmpty()) }
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf(120_000L), seeks) }
    }

    @Test fun switchingSessionsDuringDragDiscardsOldSeekEvenWithIdenticalMetadata() {
        board()
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.onNodeWithText("0:30").assertDoesNotExist()
        rule.runOnIdle { itemKey = Any() }
        rule.onNodeWithText("0:30").assertIsDisplayed()
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertTrue(seeks.isEmpty()) }
        node("board_seek").performTouchInput {
            down(center)
            moveTo(Offset(1f, centerY))
            up()
        }
        rule.runOnIdle { assertEquals(listOf(0L), seeks) }
    }

    @Test fun expandedLyricsFollowTrackAndToggleBackToArtwork() {
        state = state.copy(now = song.copy(playing = false, positionMs = 1500L),
            lyrics = LyricsState.Synced(listOf(LyricLine(0L, "一行目"), LyricLine(1000L, "二行目"))))
        board()
        node("player_lyrics_toggle").assertDoesNotExist()
        node("board_expand").performClick()
        touch("player_lyrics_toggle").assertIsOff().performClick()
        node("player_lyrics").assertIsDisplayed()
        node("player_lyrics_current").assertTextEquals("二行目")
        rule.runOnIdle { state = state.copy(now = song.copy(playing = false, positionMs = 500L)) }
        node("player_lyrics_current").assertTextEquals("一行目")
        node("player_lyrics_toggle").assertIsOn().performClick()
        node("player_lyrics").assertDoesNotExist()
        rule.runOnIdle { state = state.copy(lyrics = LyricsState.Offline, lyricsEnabled = true) }
        node("player_lyrics").assertDoesNotExist()
        node("player_lyrics_toggle").assertContentDescriptionEquals("オフライン。押すと歌詞表示をオフ")
            .performClick()
        node("player_lyrics_toggle").assertIsOff()
        rule.runOnIdle { state = state.copy(now = song.copy(metaTitle = null)) }
        node("player_lyrics_toggle").assertDoesNotExist()
    }

    @Test fun shortBoardScrollsToTilesWithoutShrinkingTheControls() {
        board(height = 300)
        node("board_play").performScrollTo()
        touch("board_play").performClick()
        assertEquals(listOf(MediaAction.Pause), media)
        node("board_date").performScrollTo().assertIsDisplayed()
        node("board_weather").assertIsDisplayed()
        node("board_expand").performScrollTo().performClick()
        node("board_date").assertDoesNotExist()
        node("board_seek").performScrollTo()
        touch("board_seek")
    }

    @Test fun idleRemovesPlaybackAndOnlyInstalledAppCanBeOpened() {
        board()
        val app = AppInfo("music", "音楽アプリ", null, true)
        rule.runOnIdle {
            video = true
            state = state.copy(now = null, idleApp = app)
        }
        for (tag in listOf("board_music", "board_video", "board_play", "board_seek", "board_expand")) {
            node(tag).assertDoesNotExist()
        }
        node("board_clock").assertIsDisplayed()
        node("board_weather").assertIsDisplayed().assertHasNoClickAction()
        node("board_date").assertIsDisplayed().assertHasNoClickAction()
        rule.onNodeWithText(app.label).assertHasNoClickAction()
        touch("board_idle_open").performClick()
        assertEquals(listOf("music"), launches)
        rule.runOnIdle { state = state.copy(idleApp = app.copy(installed = false)) }
        node("board_idle_open").assertDoesNotExist()
        rule.runOnIdle { state = state.copy(idleApp = null) }
        node("board_idle_open").assertDoesNotExist()
        node("board_rain").assertIsDisplayed()
    }
}
