package com.gt8d.launcher.media.lyrics

import android.graphics.Bitmap
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackKey
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyricsRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricsSourceTest {
    @get:Rule val folder = TemporaryFolder()
    private val normal = NowPlaying("com.spotify.music", "A", "歌手", null, 120_000L,
        true, false, metaTitle = "A")
    private val split = normal.copy(pkg = "com.apple.android.music", title = "B", metaTitle = "B",
        lyricsIdentity = LyricsIdentity("123"))
    private fun music(now: NowPlaying) =
        BoardPlaybackState(BoardKind.Music, now, BoardPlaybackKey(Any(), Any()))

    @Test fun lateUpdateAndDisposalCannotReplaceTheNewBoard() = runTest {
        val playing = MutableStateFlow<NowPlaying?>(normal)
        val source = LyricsSource(playing)
        val first = MutableStateFlow(music(split))
        val old = backgroundScope.launch { source.whileVisible(first) }
        runCurrent()
        assertEquals(requireNotNull(split.lyricsKey()), source.selected.first())
        val next = split.copy(lyricsIdentity = LyricsIdentity("456"))
        val second = MutableStateFlow(music(next))
        val current = backgroundScope.launch { source.whileVisible(second) }
        runCurrent()
        first.value = music(normal)
        runCurrent()
        assertEquals(requireNotNull(next.lyricsKey()), source.selected.first())
        old.cancelAndJoin()
        assertEquals(requireNotNull(next.lyricsKey()), source.selected.first())
        assertEquals(normal, playing.value)
        playing.value = normal.copy(title = "C", metaTitle = "C")
        runCurrent()
        assertEquals(requireNotNull(next.lyricsKey()), source.selected.first())
        current.cancelAndJoin()
        assertEquals(requireNotNull(playing.value?.lyricsKey()), source.selected.first())
    }

    @Test fun heldItemVideoMissingMetadataAndEndReleasePriority() = runTest {
        val source = LyricsSource(MutableStateFlow(normal))
        val active = music(split)
        val board = MutableStateFlow(active)
        backgroundScope.launch { source.whileVisible(board) }
        for (invalid in listOf(active.copy(key = null), active.copy(kind = BoardKind.Video),
                music(split.copy(artist = null)), active.copy(nowPlaying = null), BoardPlaybackState())) {
            board.value = active
            runCurrent()
            assertEquals(requireNotNull(split.lyricsKey()), source.selected.first())
            board.value = invalid
            runCurrent()
            assertEquals(requireNotNull(normal.lyricsKey()), source.selected.first())
        }
    }

    @Test fun sameTitleChangesReachRepositoryForNormalAndSplitPlayback() = runTest {
        val playing = MutableStateFlow<NowPlaying?>(normal)
        val source = LyricsSource(playing)
        val board = MutableStateFlow<BoardPlaybackState?>(null)
        backgroundScope.launch { source.whileVisible(board) }
        val clock = { testScheduler.currentTime }
        val repo = LyricsRepository(
            backgroundScope, source.selected, MutableStateFlow(true), LyricsCache(folder.newFolder(), clock),
            fetch = { FetchResult(LyricsState.Missing) }, clock = clock,
            io = StandardTestDispatcher(testScheduler), amllCache = AmllCache(folder.newFolder(), clock),
            fetchAmll = { AmllResult(LyricsState.Missing, AmllReason.NOT_FOUND) },
        )
        fun checkChanges(select: (NowPlaying) -> Unit) {
            for (variant in listOf(
                split.copy(pkg = "other.music"),
                split.copy(lyricsIdentity = LyricsIdentity("456")),
                split.copy(lyricsIdentity = LyricsIdentity("123", "other")),
                split.copy(artist = "別の歌手"),
                split.copy(album = "別盤"),
                split.copy(durationMs = 121_000L),
            )) {
                for (track in listOf(split, variant)) {
                    select(track)
                    runCurrent()
                    assertEquals(LyricsKey(track.pkg, requireNotNull(track.lyricsRequest)), repo.state.key)
                }
            }
        }
        checkChanges { playing.value = it }
        playing.value = normal
        runCurrent()
        checkChanges { board.value = music(it) }
    }

    @Test fun repositoryAndRestoreFollowOneSelectionAndIgnoreNonTrackChangesAndOff() = runTest {
        val playing = MutableStateFlow<NowPlaying?>(normal)
        val source = LyricsSource(playing)
        val board = MutableStateFlow(music(split))
        val enabled = MutableStateFlow(false)
        val owner = backgroundScope.launch { source.whileVisible(board) }
        var restores = 0
        observeAppleMusicRestore(backgroundScope, source.selected, enabled) { restores++ }
        val requests = mutableListOf<LyricsRequest>()
        val clock = { testScheduler.currentTime }
        val repo = LyricsRepository(
            backgroundScope, source.selected, enabled, LyricsCache(folder.newFolder(), clock),
            fetch = { FetchResult(LyricsState.Missing) }, clock = clock,
            io = StandardTestDispatcher(testScheduler), amllCache = AmllCache(folder.newFolder(), clock),
            fetchAmll = {
                requests += it
                AmllResult(LyricsState.Missing, AmllReason.NOT_FOUND)
            },
        )
        advanceTimeBy(1000)
        assertEquals(0, restores)
        assertTrue(requests.isEmpty())
        enabled.value = true
        advanceTimeBy(1000)
        assertEquals(LyricsResult(split.lyricsKey(), LyricsState.Missing), repo.state)
        val art = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        for (update in listOf(split.copy(positionMs = 2000), split.copy(artwork = art), split.copy(playing = false))) {
            board.value = music(update)
            advanceTimeBy(1000)
        }
        assertEquals(1, restores)
        assertEquals(listOf(split.lyricsRequest), requests)
        owner.cancelAndJoin()
        advanceTimeBy(1000)
        assertEquals(LyricsResult(normal.lyricsKey(), LyricsState.Missing), repo.state)
        enabled.value = false
        runCurrent()
        playing.value = split.copy(lyricsIdentity = LyricsIdentity("456"))
        advanceTimeBy(1000)
        assertEquals(LyricsResult(null, LyricsState.Off), repo.state)
        assertEquals(listOf(split.lyricsRequest, normal.lyricsRequest), requests)
        assertEquals(1, restores)
    }
}
