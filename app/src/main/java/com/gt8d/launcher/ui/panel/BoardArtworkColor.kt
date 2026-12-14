package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Color as Pixel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val SAMPLE_EDGE = 16

private inline fun <T> readArtworkOr(fallback: T, read: () -> T): T = try {
    read()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    fallback
} catch (_: OutOfMemoryError) {
    fallback
}

// HARDWARE を縮小する際の原寸ソフトウェアコピーを避ける。
private fun Bitmap.readableGeneration(): Int? = readArtworkOr(null) {
    if (isRecycled || config == Bitmap.Config.HARDWARE) null else generationId
}

/** enabled は表示中かつ曲が確定した音楽のみ。itemKey は displayItemKey。 */
@Composable
internal fun rememberBoardArtworkColor(
    enabled: Boolean,
    itemKey: Any?,
    artwork: Bitmap?,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    extract: suspend (Bitmap) -> Color = { sampleBoardArtworkColor(it) },
): Color {
    if (!enabled || itemKey == null || artwork == null) return Color.White
    val generation = artwork.readableGeneration() ?: return Color.White

    // 切替と同じ再構成で白に戻し、同じ曲に戻っても古い処理とは状態を共有しない。
    val color = remember(itemKey, artwork, generation) { mutableStateOf(Color.White) }
    LaunchedEffect(color) {
        val result = readArtworkOr(Color.White) {
            withContext(dispatcher) {
                if (artwork.readableGeneration() == generation) extract(artwork) else Color.White
            }
        }
        ensureActive()
        if (artwork.readableGeneration() == generation) color.value = result
    }
    return color.value
}

internal fun sampleBoardArtworkColor(bitmap: Bitmap): Color = readArtworkOr(Color.White) {
    if (bitmap.readableGeneration() == null) return Color.White
    val width = minOf(bitmap.width, SAMPLE_EDGE)
    val height = minOf(bitmap.height, SAMPLE_EDGE)
    val sample = if (width == bitmap.width && height == bitmap.height) bitmap
        else Bitmap.createScaledBitmap(bitmap, width, height, true)
    val pixels = try {
        IntArray(width * height).also { sample.getPixels(it, 0, width, 0, 0, width, height) }
    } finally {
        if (sample !== bitmap) sample.recycle()
    }
    boardTone(pixels)
}

private class HueBin {
    var weight = 0
    var red = 0
    var green = 0
    var blue = 0
}

private fun boardTone(pixels: IntArray): Color {
    val bins = Array(12) { HueBin() }
    for (pixel in pixels) {
        if (Pixel.alpha(pixel) < 128) continue
        val r = Pixel.red(pixel)
        val g = Pixel.green(pixel)
        val b = Pixel.blue(pixel)
        val high = maxOf(r, g, b)
        val span = high - minOf(r, g, b)
        if (span < 30 || high < 55) continue
        val hue = when (high) {
            r -> (g - b).toDouble() / span
            g -> 2.0 + (b - r).toDouble() / span
            else -> 4.0 + (r - g).toDouble() / span
        }
        val bin = bins[((2 * hue).roundToInt() + bins.size) % bins.size]
        bin.weight += span
        bin.red += r * span
        bin.green += g * span
        bin.blue += b * span
    }
    val best = bins.maxBy { it.weight }
    if (best.weight == 0) return Color.White
    val brightest = maxOf(best.red, best.green, best.blue)
    fun channel(value: Int) = (255 * (0.74 + 0.26 * value / brightest)).roundToInt()
    return Color(channel(best.red), channel(best.green), channel(best.blue))
}
