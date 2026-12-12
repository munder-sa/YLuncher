package com.gt8d.launcher.media

import android.media.session.PlaybackState
import org.junit.Assert.*
import org.junit.Test

class BoardPlaybackPolicyTest {
    private val apple = "com.apple.android.music"
    private val netflix = "com.netflix.mediaclient"
    private val unext = "jp.unext.mediaplayer"
    private val tver = "jp.hamitv.hamiand1"
    private val youtube = "com.google.android.youtube"

    private fun candidate(
        pkg: String,
        state: Int = PlaybackState.STATE_PLAYING,
        type: Long? = null,
        actions: Long = 0L,
        session: Any = Any(),
    ) = BoardCandidate(
        session, Any(),
        SessionSnapshot(
            pkg, pkg, "Title", null, null, 120000, 1000, 1000, 1f,
            playing = state == PlaybackState.STATE_PLAYING,
            hasFavoriteAction = false, paused = state == PlaybackState.STATE_PAUSED,
        ),
        BoardItem(null, null, type, "Title", null, null, 120000),
        -1L, state, false, actions,
    )

    private fun pick(
        vararg candidates: BoardCandidate,
        partner: String? = null,
        previous: BoardSelection? = null,
        changed: Boolean = false,
    ) = selectBoardPlayback(candidates.toList(), partner, previous, changed, allowRestore = previous == null)

    @Test fun exactPackagesAndAppleLongDetermineLayout() {
        for (type in listOf(1L, null, 99L)) assertEquals(BoardKind.Music, candidate(apple, type = type).kind())
        assertEquals(BoardKind.Video, candidate(apple, type = 2L).kind())
        for (pkg in listOf("com.spotify.music", "com.google.android.apps.youtube.music",
            "app.morphe.android.apps.youtube.music")) {
            assertEquals(BoardKind.Music, candidate(pkg, type = 2L).kind())
        }
        for (pkg in listOf(netflix, unext, youtube, "app.morphe.android.youtube", "unknown.player")) {
            assertEquals(BoardKind.Video, candidate(pkg).kind())
        }
    }

    @Test fun measuredFlagsAndDurationsArePerItem() {
        val song = candidate(apple, type = 1L, actions = 7340027)
        val pv = candidate(apple, type = 2L, actions = 7339995)
        val movie = candidate(netflix, actions = 875)
        val episode = candidate(unext, actions = 7339995)
        assertTrue(BoardAction.Next in song.supported())
        assertTrue(BoardAction.Previous in song.supported())
        assertFalse(BoardAction.Next in pv.supported())
        assertTrue(BoardAction.Previous in pv.supported())
        assertFalse(BoardAction.Previous in movie.supported())
        assertTrue(BoardAction.Next in movie.supported())
        assertFalse(BoardAction.Next in episode.supported())
        assertTrue(BoardAction.Seek in episode.supported())
        assertTrue(BoardAction.Pause in episode.supported())
        assertTrue(BoardAction.Play in candidate(unext, PlaybackState.STATE_PAUSED, actions = 7339997).supported())
        assertFalse(BoardAction.Seek in episode.copy(item = episode.item.copy(durationMs = 0)).supported())
        assertFalse(BoardAction.Favorite in song.supported())
        assertTrue(BoardAction.Favorite in song.copy(snapshot = song.snapshot.copy(hasFavoriteAction = true)).supported())
    }

    @Test fun toggleAloneAllowsOnlyTheCurrentDirectionAndStopIsSeparate() {
        val toggle = PlaybackState.ACTION_PLAY_PAUSE
        assertEquals(setOf(BoardAction.PlayPause, BoardAction.Pause), candidate(apple, actions = toggle).supported())
        assertEquals(setOf(BoardAction.PlayPause, BoardAction.Play),
            candidate(apple, PlaybackState.STATE_PAUSED, actions = toggle).supported())
        assertEquals(setOf(BoardAction.Stop), candidate(apple, actions = PlaybackState.ACTION_STOP).supported())
        assertTrue(candidate(apple).supported().isEmpty())
    }

    @Test fun playingWinsThenPartnerThenExactSessionOrNone() {
        val music = candidate(apple)
        val first = candidate(youtube)
        val second = candidate(youtube)
        val prior = pick(music)
        assertSame(music, pick(music, partner = youtube)!!.target)
        assertNull(pick(first, music))
        assertSame(music, pick(first, music, previous = prior)!!.target)
        assertSame(first, pick(first, music, partner = youtube, previous = prior)!!.target)
        assertNull(pick(first, second, music, partner = youtube, previous = prior))
        assertSame(second, pick(first, second, partner = youtube, previous = pick(second))!!.target)
        assertNull(pick(first, second, partner = youtube))
        assertSame(second, pick(second, previous = pick(first))!!.target)
    }

    @Test fun pausedNeedsExactContinuationOrUnambiguousInitialPartner() {
        val active = candidate(unext)
        val paused = candidate(unext, PlaybackState.STATE_PAUSED, session = active.session)
        val other = candidate(unext, PlaybackState.STATE_PAUSED)
        val background = candidate(netflix, PlaybackState.STATE_PAUSED)
        assertNull(pick(paused))
        assertNull(pick(paused, partner = youtube))
        assertSame(paused, pick(paused, background, partner = unext)!!.target)
        assertNull(pick(paused, other, partner = unext))
        assertSame(paused, pick(paused, other, previous = pick(active))!!.target)
        assertNull(pick(other, partner = unext, previous = pick(active)))
        assertNull(pick(background, previous = pick(active)))
        assertNull(pick(paused.copy(item = paused.item.copy(mediaId = "other")), previous = pick(active)))
        assertNull(pick(paused, previous = pick(active), changed = true))
    }

    @Test fun changedPartnerInvalidatesLaterPauseEvenAfterMorePositionEvents() {
        val music = candidate(apple)
        val paused = candidate(apple, PlaybackState.STATE_PAUSED, session = music.session)
        val before = pick(music, partner = apple)
        val after = pick(music, partner = youtube, previous = before, changed = true)!!
        assertSame(music, after.target)
        val tick = pick(music, partner = youtube, previous = after)
        assertNull(pick(paused, partner = youtube, previous = tick))
        assertNull(pick(paused, candidate(netflix, PlaybackState.STATE_PAUSED), partner = tver))
        val background = pick(music, partner = tver)!!
        assertSame(music, background.target)
        assertNull(pick(paused, partner = tver, previous = background))
    }

    @Test fun onlySameSessionCanHoldAndNewPlaybackWinsImmediately() {
        val music = candidate(apple)
        val prior = pick(music)
        val buffering = candidate(apple, PlaybackState.STATE_BUFFERING, session = music.session)
        val ad = music.copy(advertised = true)
        val video = candidate(netflix)
        for (blocked in listOf(buffering, ad)) {
            assertNull(pick(blocked))
            assertEquals(BoardHold.BufferingOrAd, pick(blocked, previous = prior)!!.hold)
            assertNull(pick(blocked.copy(session = Any()), previous = prior))
            assertSame(video, pick(blocked, video, previous = prior)!!.target)
        }
        for (state in listOf(PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR)) {
            assertNull(pick(candidate(apple, state, session = music.session), previous = prior))
        }
        assertNull(pick(previous = prior))
    }

    @Test fun anotherPlayingAdMustNotLeaveBehindPausedControls() {
        val active = candidate(apple)
        val paused = candidate(apple, PlaybackState.STATE_PAUSED, session = active.session)
        val ad = candidate(youtube).copy(advertised = true)
        assertNull(pick(paused, ad, partner = apple))
        assertNull(pick(paused, ad, previous = pick(active)))
    }
}
