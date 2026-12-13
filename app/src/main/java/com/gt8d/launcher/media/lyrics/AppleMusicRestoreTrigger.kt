package com.gt8d.launcher.media.lyrics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

internal fun observeAppleMusicRestore(
    scope: CoroutineScope,
    keys: Flow<LyricsKey?>,
    enabled: Flow<Boolean>,
    requestRestore: () -> Unit,
): Job = keys.distinctUntilChanged()
    .combine(enabled.distinctUntilChanged()) { key, on -> key to on }
    .onEach { (key, on) ->
        val id = key?.request?.identity?.appleMusicId
        if (on && key?.pkg == "com.apple.android.music" && !id.isNullOrEmpty() && id.length <= 20 &&
            id.all { it in '0'..'9' } && id.any { it != '0' }
        ) requestRestore()
    }.launchIn(scope)
