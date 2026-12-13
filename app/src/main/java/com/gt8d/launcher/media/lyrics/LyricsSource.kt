package com.gt8d.launcher.media.lyrics

import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyricsRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy

internal data class LyricsKey(val pkg: String, val request: LyricsRequest)

internal fun NowPlaying.lyricsKey() = lyricsRequest?.let { LyricsKey(pkg, it) }

internal data class LyricsResult(val key: LyricsKey?, val value: LyricsState) {
    fun forTrack(now: NowPlaying?): LyricsState =
        if (key != null && key == now?.lyricsKey()) value else LyricsState.Off
}

/** 歌詞だけの選択。通常の再生先は購読者がいる間だけ参照する。 */
internal class LyricsSource(normal: StateFlow<NowPlaying?>) {
    private val preferred = MutableStateFlow<NowPlaying?>(null)
    private var owner: Any? = null

    val selected = combine(normal, preferred) { current, split -> split ?: current }
        .distinctUntilChangedBy { it?.lyricsKey() }

    /** 表示中の分割ボードから Main 上で呼ぶ。古い画面の更新・終了は無視する。 */
    suspend fun whileVisible(playback: Flow<BoardPlaybackState?>) {
        val token = Any()
        owner = token
        try {
            playback.collect { board ->
                if (owner !== token) return@collect
                // 広告などの保留中は表示用の前曲が残るが、操作キーは失効している。
                val song = if (board?.kind == BoardKind.Music && board.key != null) board.nowPlaying else null
                val key = song?.lyricsKey()
                if (key != preferred.value?.lyricsKey()) {
                    preferred.value = if (key != null) song?.copy(artwork = null) else null
                }
            }
        } finally {
            if (owner === token) {
                owner = null
                preferred.value = null
            }
        }
    }
}
