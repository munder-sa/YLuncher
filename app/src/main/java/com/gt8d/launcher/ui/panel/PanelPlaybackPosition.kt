package com.gt8d.launcher.ui.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.positionAt
import com.gt8d.launcher.ui.lifecycle.VisibleUiEffect
import kotlinx.coroutines.delay

@Composable
internal fun rememberPanelPlaybackPosition(
    now: NowPlaying?,
    elapsedRealtime: () -> Long,
): LongState {
    val position = remember(now, elapsedRealtime) {
        mutableLongStateOf(now?.positionAt(elapsedRealtime()) ?: 0L)
    }
    VisibleUiEffect(now, elapsedRealtime) {
        if (now == null) return@VisibleUiEffect
        position.longValue = now.positionAt(elapsedRealtime())
        while (now.playing) {
            delay(500L)
            position.longValue = now.positionAt(elapsedRealtime())
        }
    }
    return position
}
