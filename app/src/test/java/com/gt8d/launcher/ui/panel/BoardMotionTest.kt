package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BoardMotionTest : BoardComposeTest() {
    private fun artwork(color: Int) =
        Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    private val song = NowPlaying(Defaults.PKG_APPLE_MUSIC, "A", "歌手", artwork(Color.RED),
        120_000L, playing = false, hasFavorite = false, metaTitle = "A")
    private var state by mutableStateOf(PanelState(null, null, panelApps = emptyList(), dockApps = emptyList(),
        dockStatus = DockStatus(false, false), showCar = false, needsPermission = false))
    private val actions = PanelActions(onMediaAction = {}, onSeek = {}, onLaunch = {}, onAdd = {},
        onHome = {}, onCar = {}, onAppList = {}, onAppListLongPress = {}, onOpenPermissions = {})
    private val playback = mutableStateOf<BoardPanelBinding?>(null)
    private val mode = BoardDisplayMode()

    private fun bind(now: NowPlaying, item: Any, waiting: Boolean = false, held: Boolean = false) {
        val key = if (held) null else BoardPlaybackKey(Any(), Any())
        playback.value = BoardPanelBinding(BoardPlaybackState(BoardKind.Music, now, key,
            setOf(BoardAction.Seek), displayItemKey = item, awaitingMetadata = waiting)) { _, _, _ -> false }
    }

    private fun board(home: Boolean, idleGrid: Boolean = false) {
        AppGraph.init(ApplicationProvider.getApplicationContext())
        val layout = BoardLayout(left = BoardWidget.Empty,
            lowerLeft = if (idleGrid) BoardWidget.Calendar else BoardWidget.Empty)
        if (idleGrid) {
            playback.value = BoardPanelBinding(BoardPlaybackState()) { _, _, _ -> false }
        } else bind(song, "A")
        host {
            Box(Modifier.size(405.dp, 550.dp)) {
                BoundMusicBoard(state, actions, { 0L }, layout,
                    playback = playback, displayMode = mode,
                    homeAppInfo = if (home) { pkg -> AppInfo(pkg, "音楽", null, true) } else null)
            }
        }
    }

    private fun frame(change: () -> Unit) {
        rule.runOnIdle {
            change()
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeByFrame()
    }

    // 操作や文字のない左余白で、暗幕を含む実際の描画色を比較する。
    private fun pixel(): Int {
        val card = bounds("board_music")
        return rule.runOnIdle {
            val view = controller.get().findViewById<View>(android.R.id.content)
            val sample = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            try {
                view.draw(Canvas(sample).apply { translate(-card.left - 8f, -card.top - card.height * .24f) })
                sample.getPixel(0, 0)
            } finally {
                sample.recycle()
            }
        }
    }

    @Test fun splitOnlyFadesConfirmedArtwork() = checkArtwork(home = false)
    @Test fun homeOnlyFadesConfirmedArtwork() = checkArtwork(home = true)

    @Test fun firstVisibleTrackAfterLowerExitIsAlreadyOpaque() {
        board(home = false, idleGrid = true)
        rule.mainClock.autoAdvance = false
        try {
            frame { bind(song.copy(artwork = artwork(Color.GREEN)), "A") }
            rule.mainClock.advanceTimeBy(96)
            node("board_lower_row").assertExists()
            node("board_music").assertDoesNotExist()
            frame { bind(song, "B") }
            rule.mainClock.advanceTimeBy(80)
            val initial = pixel()
            assertTrue(Color.red(initial) > 100)
            rule.mainClock.advanceTimeBy(160)
            assertEquals(initial, pixel())
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    private fun checkArtwork(home: Boolean) {
        board(home)
        val second = song.copy(title = "B", artwork = artwork(Color.GREEN))
        val third = song.copy(title = "C", artwork = artwork(Color.BLUE))
        rule.mainClock.autoAdvance = false
        try {
            val first = pixel()
            assertTrue(Color.red(first) > 100)
            frame { bind(song, "A", held = true) }
            assertEquals(first, pixel())
            frame { bind(song, "A") }
            assertEquals(first, pixel())
            frame { bind(second, "B", waiting = true) }
            rule.mainClock.advanceTimeBy(160)
            assertTrue(Color.green(pixel()) < 40)
            frame { bind(second, "B") }
            val start = pixel()
            assertTrue(Color.red(start) < 40 && Color.green(start) < 40)
            rule.mainClock.advanceTimeBy(64)
            val middle = pixel()
            assertTrue(Color.green(middle) > Color.green(start))
            assertTrue(Color.red(middle) < 40)
            frame { bind(second.copy(positionMs = 35_000L), "B") }
            rule.onNodeWithText("0:35").assertIsDisplayed()
            assertTrue(Color.green(pixel()) >= Color.green(middle))
            rule.mainClock.advanceTimeBy(80)
            val end = pixel()
            assertTrue(Color.green(end) > Color.green(middle))
            frame { bind(second.copy(artwork = artwork(Color.GREEN)), "B") }
            assertEquals(end, pixel())
            frame { bind(third.copy(artwork = null), "C") }
            node("board_art").assertDoesNotExist()
            rule.mainClock.advanceTimeBy(160)
            frame { bind(third, "C", held = true) }
            assertTrue(Color.blue(pixel()) < 40)
            frame { bind(third, "C") }
            assertTrue(Color.blue(pixel()) < 40)
            rule.mainClock.advanceTimeBy(64)
            assertTrue(Color.blue(pixel()) > 40)
            frame { bind(song, "D") }
            assertTrue(Color.blue(pixel()) < 40 && Color.red(pixel()) < 40)
            rule.mainClock.advanceTimeBy(48)
            frame { state = state.copy(boardReduceMotion = true) }
            assertEquals(first, pixel())
            frame { bind(second, "E") }
            assertEquals(end, pixel())
            frame { state = state.copy(boardReduceMotion = false) }
            assertEquals(end, pixel())
            frame { playback.value = null }
            node("music_board").assertDoesNotExist()
            frame { bind(song, "F") }
            assertEquals(first, pixel())
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }
}
