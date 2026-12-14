package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as Pixel
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.BoardAction
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackKey
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricLine
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.ui.home.LocalLyricsDetailSemantics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt

internal fun SemanticsNodeInteraction.drawPanelPixels(rule: ComposeTestRule, view: View) =
    fetchSemanticsNode().boundsInRoot.let { bounds ->
        val bitmap = Bitmap.createBitmap(bounds.width.roundToInt(), bounds.height.roundToInt(),
            Bitmap.Config.ARGB_8888)
        rule.runOnIdle {
            view.draw(Canvas(bitmap).apply { translate(-bounds.left, -bounds.top) })
        }
        bitmap.asImageBitmap().toPixelMap()
    }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BoardPlaybackColorTest : BoardComposeTest() {
    private val red = Color(255, 189, 189)
    private val blue = Color(189, 189, 255)
    private fun artwork(pixel: Int) =
        Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(pixel) }

    private val song = NowPlaying(Defaults.PKG_APPLE_MUSIC, "A", "歌手", artwork(Pixel.RED),
        120_000L, playing = false, hasFavorite = true, positionMs = 60_000L, metaTitle = "A")
    private var state by mutableStateOf(PanelState(song, null, position = { 60_000L },
        panelApps = emptyList(), dockApps = emptyList(), dockStatus = DockStatus(false, false),
        showCar = false, needsPermission = false))
    private val controls = BoardControls(play = true, pause = true, previous = true, next = true, seek = true)
    private val actions = PanelActions(onMediaAction = {}, onSeek = {}, onLaunch = {}, onAdd = {},
        onHome = {}, onCar = {}, onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {},
        onToggleLyrics = { state = state.copy(lyricsEnabled = !state.lyricsEnabled) })
    private val homeApp = { pkg: String -> AppInfo(pkg, "音楽", null, true) }
    private val view get() = controller.get().findViewById<View>(android.R.id.content)

    private fun update(change: () -> Unit) {
        rule.runOnIdle {
            change()
            Snapshot.sendApplyNotifications()
        }
        rule.waitForIdle()
    }

    private fun checkColors(expected: Color, board: String? = null) {
        fun control(tag: String) = if (board == null) node(tag)
            else rule.onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag(board)))
        fun button() = control("board_play").drawPanelPixels(rule, view).run { get(width / 8, height / 2) }
        // バックグラウンドの抽出だけを待つ。白への復帰には猶予を設けない。
        if (expected != Color.White) rule.waitUntil(5_000L) { button() == expected }
        assertEquals(expected, button())
        val seek = control("board_seek").drawPanelPixels(rule, view)
        assertEquals(expected, seek[seek.width / 4, seek.height / 2])
    }

    @Test fun homeOnlyChangesPlayPauseSurfaceAndElapsedTrackAndResetsOnDisableOrVideo() {
        var video by mutableStateOf(false)
        host {
            MusicBoard(state, actions, video, controls, "A", Modifier.size(405.dp, 640.dp), homeAppInfo = homeApp)
        }
        checkColors(Color.White)
        val original = node("music_board").drawPanelPixels(rule, view)
        update { state = state.copy(boardArtworkColor = true) }
        checkColors(red)
        node("board_play").assertContentDescriptionEquals("再生")
        val colored = node("music_board").drawPanelPixels(rule, view)
        val button = bounds("board_play")
        val seek = bounds("board_seek")
        val origin = bounds("music_board").topLeft
        // 前後・お気に入り・時刻・曲情報・背景と、中央の暗い操作記号を保つ。
        var iconPixels = 0
        for (y in 0 until original.height) for (x in 0 until original.width) {
            val point = origin + Offset(x.toFloat(), y.toFloat())
            if (button.contains(point)) {
                if (original[x, y] != BoardBackground) continue
                iconPixels++
            } else if (seek.contains(point) && point.x < seek.center.x) continue
            assertEquals(original[x, y], colored[x, y])
        }
        assertTrue(iconPixels > 0)
        update { state = state.copy(now = song.copy(playing = true)) }
        node("board_play").assertContentDescriptionEquals("一時停止")
        checkColors(red)
        update { state = state.copy(boardArtworkColor = false) }
        checkColors(Color.White)
        update { state = state.copy(boardArtworkColor = true) }
        checkColors(red)
        update { video = true }
        node("board_video").assertIsDisplayed()
        checkColors(Color.White)
    }

    @Test fun splitKeepsColorAcrossExpansionSyncedLyricsAndCollapse() {
        state = state.copy(boardArtworkColor = true, lyrics = LyricsState.Synced(
            listOf(LyricLine(0L, "一行目"), LyricLine(50_000L, "二行目"))))
        host {
            CompositionLocalProvider(LocalLyricsDetailSemantics provides true) {
                MusicBoard(state, actions, false, controls, "A", Modifier.size(405.dp, 640.dp))
            }
        }
        checkColors(red)
        node("board_expand").performClick()
        checkColors(red)
        node("player_lyrics_toggle").performClick()
        node("player_lyrics_current").assertTextEquals("二行目")
        checkColors(red)
        node("board_expand").performClick()
        node("player_lyrics").assertDoesNotExist()
        checkColors(red)
    }

    @Test fun bindingDropsOldColorWhileWaitingForMetadataOrArtworkAndWhenHeld() {
        AppGraph.init(ApplicationProvider.getApplicationContext())
        val playback = mutableStateOf<BoardPanelBinding?>(null)
        fun bind(now: NowPlaying, item: String?, waiting: Boolean = false, held: Boolean = false) {
            val key = if (held) null else BoardPlaybackKey(Any(), Any())
            playback.value = BoardPanelBinding(BoardPlaybackState(BoardKind.Music, now, key,
                setOf(BoardAction.Play, BoardAction.Seek), item, awaitingMetadata = waiting)) { _, _, _ -> false }
        }
        bind(song, "A")
        host {
            Box(Modifier.size(405.dp, 640.dp)) {
                BoundMusicBoard(state.copy(boardArtworkColor = true), actions, { 0L },
                    BoardLayout(left = BoardWidget.Empty), playback = playback)
            }
        }
        checkColors(red)
        update { bind(song, "A", waiting = true) }
        checkColors(Color.White)
        val next = song.copy(title = "B", artwork = artwork(Pixel.BLUE))
        update { bind(next, "B", waiting = true) }
        checkColors(Color.White)
        update { bind(next.copy(artwork = null), "B") }
        checkColors(Color.White)
        update { bind(next, "B") }
        checkColors(blue)
        update { bind(next, null) }
        checkColors(Color.White)
        update { bind(next, "B") }
        checkColors(blue)
        update { bind(next, "B", held = true) }
        node("board_play").assertDoesNotExist()
        node("board_seek").assertDoesNotExist()
        update { bind(next.copy(artwork = artwork(Pixel.GRAY)), "B") }
        checkColors(Color.White)
    }

    @Test fun homeAndSplitUseTheirOwnDisplayedSong() {
        val other = song.copy(title = "B", artwork = artwork(Pixel.BLUE))
        state = state.copy(boardArtworkColor = true)
        host {
            Row {
                MusicBoard(state, actions, false, controls, "A",
                    Modifier.size(405.dp, 640.dp).testTag("home"), homeAppInfo = homeApp)
                MusicBoard(state.copy(now = other), actions, false, controls, "B",
                    Modifier.size(405.dp, 640.dp).testTag("split"))
            }
        }
        checkColors(red, "home")
        checkColors(blue, "split")
        update { state = state.copy(now = song.copy(artwork = null)) }
        checkColors(Color.White, "home")
        checkColors(blue, "split")
    }
}
