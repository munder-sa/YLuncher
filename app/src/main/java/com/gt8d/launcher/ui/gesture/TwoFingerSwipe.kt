package com.gt8d.launcher.ui.gesture

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.modifier.modifierLocalProvider
import com.gt8d.launcher.edge.EdgeAction
import kotlin.math.abs

object TwoFingerSwipe {
    const val MIN_DP = 80f
    const val MAX_SLOPE = 0.5f

    fun classify(maxPointers: Int, dxPx: Float, dyPx: Float, density: Float): EdgeAction {
        if (maxPointers != 2) return EdgeAction.None
        val safeDensity = if (density <= 0f) 1f else density
        val absDx = abs(dxPx)
        val absDy = abs(dyPx)
        if (absDx / safeDensity >= MIN_DP && absDy < absDx * MAX_SLOPE) {
            return when {
                dxPx < 0f -> EdgeAction.Next
                dxPx > 0f -> EdgeAction.Prev
                else -> EdgeAction.None
            }
        }
        return EdgeAction.None
    }
}

// 同じ親の下だけで共有する。保存中はホームの編集領域外からの操作も対象。
private class SwipeState {
    val savingEditors = mutableSetOf<BoardSwipeGuard>()
    var blocked = false
}

private val LocalSwipeState = modifierLocalOf<SwipeState?> { null }

internal class BoardSwipeGuard {
    private var parent: SwipeState? = null
    private var saving = false

    @OptIn(ExperimentalComposeUiApi::class)
    val modifier = Modifier.modifierLocalConsumer {
        parent?.savingEditors?.remove(this@BoardSwipeGuard)
        parent = LocalSwipeState.current
        if (saving) blockForSave()
    }

    fun blockGesture() {
        parent?.blocked = true
    }

    fun blockForSave() {
        saving = true
        parent?.savingEditors?.add(this)
        blockGesture()
    }

    fun endSave() {
        saving = false
        parent?.savingEditors?.remove(this)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.twoFingerSwipe(onAction: (EdgeAction) -> Unit): Modifier = composed {
    val state = remember { SwipeState() }
    Modifier.modifierLocalProvider(LocalSwipeState) { state }
        .pointerInput(state) { detectTwoFingerSwipe(state, onAction) }
}

private suspend fun PointerInputScope.detectTwoFingerSwipe(state: SwipeState, onAction: (EdgeAction) -> Unit) {
    val currentDensity = density
    awaitEachGesture {
        var maxPointers = 0
        val startPositions = LinkedHashMap<PointerId, Offset>()
        val lastPositions = HashMap<PointerId, Offset>()

        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            // 最初の入力でだけ初期化する。途中で保存が終わっても全指が離れるまで抑止する。
            if (startPositions.isEmpty()) state.blocked = state.savingEditors.isNotEmpty()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount > maxPointers) {
                maxPointers = pressedCount
            }
            for (change in event.changes) {
                if (change.id !in startPositions && startPositions.size < 2) {
                    startPositions[change.id] = change.position
                }
                if (change.id in startPositions) {
                    lastPositions[change.id] = change.position
                }
            }
        } while (event.changes.any { it.pressed })

        if (startPositions.size == 2) {
            // 最後の up で子が保存やドラッグを検出する場合も判定に含める。
            awaitPointerEvent(PointerEventPass.Final)
            if (state.blocked) return@awaitEachGesture
            var sumDx = 0f
            var sumDy = 0f
            for ((id, start) in startPositions) {
                val end = lastPositions[id] ?: start
                sumDx += end.x - start.x
                sumDy += end.y - start.y
            }
            val action = TwoFingerSwipe.classify(
                maxPointers = maxPointers,
                dxPx = sumDx / 2f,
                dyPx = sumDy / 2f,
                density = currentDensity,
            )
            if (action != EdgeAction.None) {
                onAction(action)
            }
        }
    }
}
