package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Color as Pixel
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BoardArtworkColorTest : BoardComposeTest() {
    private val red = Color(255, 189, 189)
    private val blue = Color(189, 189, 255)

    private fun bitmap(color: Int = Pixel.RED, width: Int = 1, height: Int = 1) =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    @Test fun strongestHueUsesWeightedChannelsAndNormalizesBeforeMixingWithWhite() {
        // 赤の両側の2画素の重みは合計300。青は3画素でも270。
        val pixels = intArrayOf(
            Pixel.rgb(200, 20, 0), Pixel.rgb(100, 0, 10),
            Pixel.rgb(0, 0, 90), Pixel.rgb(0, 0, 90), Pixel.rgb(0, 0, 90),
        )
        val art = Bitmap.createBitmap(pixels, pixels.size, 1, Bitmap.Config.ARGB_8888)
        assertEquals(Color(255, 194, 190), sampleBoardArtworkColor(art))
        assertFalse(art.isRecycled)
        assertEquals(pixels.first(), art.getPixel(0, 0))
    }

    @Test fun adjacentHuesStaySeparateAndLowestBinWinsTies() {
        val pixels = intArrayOf(Pixel.BLUE, Pixel.rgb(200, 0, 100), Pixel.RED)
        val art = Bitmap.createBitmap(pixels, pixels.size, 1, Bitmap.Config.ARGB_8888)
        assertEquals(red, sampleBoardArtworkColor(art))
    }

    @Test fun darkNeutralAndTransparentPixelsAreExcludedAtExactCutoffs() {
        for (color in listOf(Pixel.GRAY, Pixel.rgb(54, 0, 0), Pixel.rgb(255, 226, 226),
                Pixel.argb(127, 255, 0, 0), Pixel.TRANSPARENT)) {
            assertEquals(Color.White, sampleBoardArtworkColor(bitmap(color)))
        }
        assertEquals(Color(255, 219, 219), sampleBoardArtworkColor(bitmap(Pixel.rgb(55, 25, 25))))
        assertEquals(red, sampleBoardArtworkColor(bitmap(Pixel.argb(128, 255, 0, 0))))
    }

    @Test fun tallAndSmallImagesRemainOwnedByCallerAndRecycledInputIsWhite() {
        for (art in listOf(bitmap(Pixel.BLUE, 1, 1024), bitmap(Pixel.BLUE, 3, 2))) {
            val generation = art.generationId
            repeat(2) {
                assertEquals(blue, sampleBoardArtworkColor(art))
                assertFalse(art.isRecycled)
                assertEquals(generation, art.generationId)
                assertEquals(Pixel.BLUE, art.getPixel(0, art.height - 1))
            }
            art.recycle()
            assertEquals(Color.White, sampleBoardArtworkColor(art))
        }
    }

    private val scheduler = TestCoroutineScheduler()
    private val worker = StandardTestDispatcher(scheduler)
    private var shown by mutableStateOf(true)
    private var enabled by mutableStateOf(true)
    private var key by mutableStateOf<Any?>(1)
    private var art by mutableStateOf<Bitmap?>(null)
    private var position by mutableStateOf(0)
    private val frames = mutableListOf<Pair<Int, Color>>()
    private var calls = 0

    private fun show(extract: suspend (Bitmap) -> Color = { sampleBoardArtworkColor(it) }) {
        host {
            if (shown) {
                val tick = position
                val color = rememberBoardArtworkColor(enabled, key, art, worker) {
                    calls++
                    extract(it)
                }
                SideEffect { frames += tick to color }
            }
        }
        rule.waitForIdle()
        assertEquals(listOf(Color.White), frames.map { it.second }.distinct())
    }

    private fun update(change: () -> Unit) {
        rule.runOnIdle {
            change()
            Snapshot.sendApplyNotifications()
        }
        rule.waitForIdle()
    }

    // 抽出を進める前に、切替の最初の描画から白かを調べる。
    private fun expectWhiteOnChange(change: () -> Unit) {
        val start = frames.size
        update(change)
        assertEquals(listOf(Color.White), frames.drop(start).map { it.second }.distinct())
    }

    private fun runWorker(expectedCalls: Int, expectedColor: Color) {
        update { scheduler.runCurrent() }
        assertEquals(expectedCalls, calls)
        assertEquals(expectedColor, frames.last().second)
    }

    @Test fun positionChangesReuseWorkButTrackBitmapAndGenerationEachResetImmediately() {
        val first = bitmap()
        art = first
        show()
        update { position++ }
        runWorker(1, red)
        repeat(3) {
            update { position++ }
            runWorker(1, red)
            assertEquals(position to red, frames.last())
        }
        expectWhiteOnChange { key = 2 }
        runWorker(2, red)
        val second = bitmap(Pixel.BLUE)
        expectWhiteOnChange { art = second }
        runWorker(3, blue)
        val before = second.generationId
        expectWhiteOnChange {
            second.eraseColor(Pixel.RED)
            position++
        }
        assertNotEquals(before, second.generationId)
        runWorker(4, red)
        expectWhiteOnChange {
            second.recycle()
            position++
        }
        runWorker(4, Color.White)
    }

    @Test fun disabledMissingOrInvalidInputDropsColorAndDoesNotExtract() {
        val original = bitmap()
        art = original
        show()
        runWorker(1, red)
        expectWhiteOnChange { enabled = false }
        runWorker(1, Color.White)
        update { enabled = true }
        runWorker(2, red)
        expectWhiteOnChange { key = null }
        runWorker(2, Color.White)
        update { key = 1 }
        runWorker(3, red)
        expectWhiteOnChange { art = null }
        runWorker(3, Color.White)
        update { art = original }
        runWorker(4, red)
        expectWhiteOnChange { art = bitmap().apply { recycle() } }
        runWorker(4, Color.White)
    }

    @Test fun oldResultsCannotWinAfterReturningToTheSameKeyOrLeavingTheScreen() {
        val pending = mutableListOf<CompletableDeferred<Color>>()
        val cancelled = mutableListOf<Int>()
        art = bitmap()
        show {
            val index = pending.size
            val result = CompletableDeferred<Color>()
            pending += result
            try {
                withContext(NonCancellable) { result.await() }
            } finally {
                if (!currentCoroutineContext().isActive) cancelled += index
            }
        }
        runWorker(1, Color.White)
        expectWhiteOnChange { key = 2 }
        runWorker(2, Color.White)
        expectWhiteOnChange { key = 1 }
        runWorker(3, Color.White)
        pending[2].complete(blue)
        runWorker(3, blue)
        pending[1].complete(red)
        pending[0].complete(red)
        runWorker(3, blue)
        assertEquals(listOf(0, 1), cancelled.sorted())

        expectWhiteOnChange { key = 3 }
        runWorker(4, Color.White)
        update { shown = false }
        expectWhiteOnChange { shown = true }
        runWorker(5, Color.White)
        pending[3].complete(red)
        runWorker(5, Color.White)
        expectWhiteOnChange { enabled = false }
        pending[4].complete(red)
        runWorker(5, Color.White)
        assertEquals(listOf(0, 1, 3, 4), cancelled.sorted())
    }

    @Test fun mutationDuringExtractionDiscardsResultBeforeNextPositionUpdate() {
        val original = bitmap()
        art = original
        val pending = CompletableDeferred<Color>()
        show { if (calls == 1) pending.await() else sampleBoardArtworkColor(it) }
        runWorker(1, Color.White)
        original.eraseColor(Pixel.BLUE)
        pending.complete(red)
        runWorker(1, Color.White)
        assertTrue(frames.all { it.second == Color.White })
        expectWhiteOnChange { position++ }
        runWorker(2, blue)
    }

    @Test fun failureStaysWhiteWithoutRetryingEveryTick() {
        art = bitmap()
        show { if (calls == 1) red else error("unreadable") }
        runWorker(1, red)
        expectWhiteOnChange { key = 2 }
        runWorker(2, Color.White)
        update { position++ }
        runWorker(2, Color.White)
    }

    @Test fun homeAndSplitKeepIndependentColors() {
        val home = bitmap()
        val split = bitmap(Pixel.BLUE)
        var colors: Pair<Color, Color>? = null
        host {
            val left = rememberBoardArtworkColor(enabled, 1, home, worker)
            val right = rememberBoardArtworkColor(true, 1, split, worker)
            SideEffect { colors = left to right }
        }
        update { scheduler.runCurrent() }
        assertEquals(red to blue, colors)
        update { enabled = false }
        assertEquals(Color.White to blue, colors)
    }
}
