package com.gt8d.launcher.ui.panel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackKey
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.LyricsIdentity
import com.gt8d.launcher.media.lyrics.LyricsKey
import com.gt8d.launcher.media.lyrics.LyricsResult
import com.gt8d.launcher.media.lyrics.LyricsSource
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.media.lyrics.lyricsKey
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BoardLyricsTest : BoardComposeTest() {
    private val a = NowPlaying("app", "曲", "歌手", null, 120_000L, true, false,
        metaTitle = "曲", lyricsIdentity = LyricsIdentity("123"))
    private val b = a.copy(lyricsIdentity = LyricsIdentity("456"))

    @Test fun oldResultCannotBeAdoptedOnEntryOrByAnotherPlayer() {
        val old = LyricsResult(a.lyricsKey(), LyricsState.Plain("元の歌詞"))
        for (next in listOf(b, a.copy(pkg = "other"), a.copy(album = "別盤"),
                a.copy(durationMs = 121_000L), a.copy(lyricsIdentity = LyricsIdentity("123", "other")))) {
            assertEquals(LyricsState.Off, boardLyrics(next, next.lyricsKey(), old))
            assertEquals(LyricsState.Off, boardLyrics(a, next.lyricsKey(), old))
            assertEquals(LyricsState.Off, boardLyrics(next, a.lyricsKey(), old))
            assertEquals(LyricsState.Off, old.forTrack(next))
            val result = LyricsResult(next.lyricsKey(), LyricsState.Plain("元の歌詞"))
            assertEquals(old.value, boardLyrics(next, next.lyricsKey(), result))
            assertEquals(LyricsState.Off, boardLyrics(a, a.lyricsKey(), result))
            assertEquals(LyricsState.Off, result.forTrack(a))
            assertEquals(old.value, boardLyrics(a, a.lyricsKey(), old))
        }
    }

    @Test fun consecutiveMissesReachThePlayerOnlyAfterMatching() {
        val first = LyricsResult(a.lyricsKey(), LyricsState.Missing)
        assertEquals(LyricsState.Missing, boardLyrics(a, a.lyricsKey(), first))
        assertEquals(LyricsState.Off, boardLyrics(b, b.lyricsKey(), first))
        val second = LyricsResult(b.lyricsKey(), LyricsState.Missing)
        assertEquals(LyricsState.Missing, boardLyrics(b, b.lyricsKey(), second))
        assertEquals(LyricsState.Off, boardLyrics(a, a.lyricsKey(), second))
    }

    @Test fun stopOffAndLeavingTheBoardReleasePriorityAndRestartReadsTheLatestTrack() {
        val owner = PanelTestLifecycle().apply { resume() }
        val normal = MutableStateFlow(a)
        val source = LyricsSource(normal)
        fun binding(now: NowPlaying) = BoardPanelBinding(
            BoardPlaybackState(BoardKind.Music, now, BoardPlaybackKey(Any(), Any())),
        ) { _, _, _ -> false }
        val playback = mutableStateOf<BoardPanelBinding?>(binding(b))
        var shown by mutableStateOf(true)
        var enabled by mutableStateOf(true)
        var selected: LyricsKey? = null
        host {
            // ホームは分割と同じ取得先を照合するが、自身の曲を優先指定しない。
            val current = rememberBoardLyricsSource(source, enabled = true, splitPlayback = null)
            SideEffect { selected = current }
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                if (shown) rememberBoardLyricsSource(source, enabled, playback)
            }
        }
        fun checkAndChange(expected: NowPlaying, subscriptions: Int, change: () -> Unit) = rule.runOnIdle {
            assertEquals(requireNotNull(expected.lyricsKey()), selected)
            assertEquals(subscriptions, normal.subscriptionCount.value)
            change()
            Snapshot.sendApplyNotifications()
        }
        val c = a.copy(lyricsIdentity = LyricsIdentity("789"))
        checkAndChange(b, 2) { owner.stop() }
        checkAndChange(a, 1) { playback.value = binding(c) }
        checkAndChange(a, 1) { owner.resume() }
        checkAndChange(c, 2) { enabled = false }
        checkAndChange(a, 1) { enabled = true }
        checkAndChange(c, 2) { shown = false }
        checkAndChange(a, 1) { shown = true }
        checkAndChange(c, 2) { playback.value = null }
        rule.runOnIdle { assertEquals(requireNotNull(a.lyricsKey()), selected) }
    }
}
