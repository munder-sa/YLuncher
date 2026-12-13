package com.gt8d.launcher.media

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.media.MediaWatcherTest.ControllerShadow
import com.gt8d.launcher.media.MediaWatcherTest.TransportShadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], shadows = [ControllerShadow::class, TransportShadow::class])
class BoardPlaybackTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val sessions = mutableListOf<MediaSession>()
    private val apple = "com.apple.android.music"
    private val netflix = "com.netflix.mediaclient"
    private val tver = "jp.hamitv.hamiand1"
    private val favorite = "com.apple.android.music.playback.action.FAVORITE"

    private fun metadata(id: String = "123", type: Long = 1, duration: Long = 120000) =
        MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, "Title")
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "Artist")
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, id)
            .putLong("com.apple.android.music.playback.metadata.MEDIA_ITEM_TYPE", type)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
            .build()

    private fun playback(
        status: Int = PlaybackState.STATE_PLAYING,
        actions: Long = 7340027,
        queueId: Long = 1L,
        position: Long = 0,
    ) = PlaybackState.Builder()
        .setState(status, position, 1f, 1000)
        .setActiveQueueItemId(queueId)
        .setActions(actions)
        .addCustomAction(favorite, "Favorite", 1)
        .build()

    private fun add(pkg: String, state: PlaybackState = playback()): ControllerShadow {
        val session = MediaSession(app, "session-${sessions.size}")
        sessions += session
        val controller = Shadow.extract<ControllerShadow>(session.controller)
        controller.pkg = pkg
        controller.metadataValue = metadata()
        controller.state = state
        Shadows.shadowOf(app.getSystemService(MediaSessionManager::class.java)).addController(session.controller)
        return controller
    }

    private val ControllerShadow.sent get() = Shadow.extract<TransportShadow>(controls).actions
    private val ControllerShadow.callback get() = callbacks.single()

    @After fun close() {
        MediaWatcher.stop()
        sessions.forEach { it.release() }
    }

    @Test fun homeRestoresCachedPauseOnReturnAndRejectsCancelledSubscription() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val home = MediaWatcher.homeBoardPlayback(scope)
            val playing = home.state.value.key!!
            val displayed = home.state.value.displayItemKey!!
            home.updatePartner(tver)
            song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
            assertSame(displayed, home.state.value.displayItemKey)
            assertFalse(home.send(playing, BoardAction.Pause))
            val paused = home.state.value.key!!
            scope.cancel()
            assertFalse(home.send(paused, BoardAction.Play))
            runCurrent()
            assertEquals(BoardPlaybackState(), home.state.value)

            val returned = MediaWatcher.homeBoardPlayback(backgroundScope)
            assertEquals(BoardKind.Music, returned.state.value.kind)
            assertEquals(MediaWatcher.nowPlaying.value, returned.state.value.nowPlaying)
            assertFalse(returned.state.value.nowPlaying!!.playing)
            assertFalse(returned.send(paused, BoardAction.Play))
            val restored = returned.state.value.key!!
            assertFalse(returned.send(restored, BoardAction.Pause))
            assertTrue(returned.send(restored, BoardAction.Play))
            song.callback.onPlaybackStateChanged(playback())
            assertFalse(returned.send(restored, BoardAction.Play))
            assertEquals(BoardPlaybackState(), home.state.value)
            assertEquals(listOf("play"), song.sent)
            assertEquals(1, song.callbacks.size)
            assertEquals(1, song.metadataReads)
            assertEquals(1, song.stateReads)
        } finally {
            scope.cancel()
        }
    }

    @Test fun homeTracksExactPickEvenWhenSamePackageSnapshotsAreEqual() = runTest {
        val paused = playback(PlaybackState.STATE_PAUSED)
        val first = add(apple, paused)
        val second = add(apple)
        val video = add(netflix, paused)
        MediaWatcher.start(app)
        val home = MediaWatcher.homeBoardPlayback(backgroundScope)
        val original = home.state.value.key!!
        video.callback.onPlaybackStateChanged(playback())
        val split = MediaWatcher.boardPlayback(backgroundScope, netflix)
        assertEquals(netflix, split.state.value.nowPlaying!!.pkg)
        assertEquals(apple, home.state.value.nowPlaying!!.pkg)
        assertSame(original, home.state.value.key)
        assertTrue(home.send(original, BoardAction.Pause))

        // 同じ曲・同じ状態でも pickSession は先頭の再生中セッションに切り替わる。
        first.callback.onPlaybackStateChanged(playback())
        val switched = home.state.value.key!!
        assertNotSame(original.session, switched.session)
        assertFalse(home.send(original, BoardAction.Seek, 100))
        assertTrue(home.send(switched, BoardAction.Seek, 200))
        first.callback.onPlaybackStateChanged(paused)
        assertFalse(home.send(original, BoardAction.Pause))
        assertFalse(home.send(switched, BoardAction.Pause))
        second.callback.onPlaybackStateChanged(paused)
        assertEquals(netflix, home.state.value.nowPlaying!!.pkg)
        val movie = home.state.value.key!!
        video.callback.onSessionDestroyed()
        assertEquals(apple, MediaWatcher.nowPlaying.value!!.pkg)
        assertEquals(BoardPlaybackState(), home.state.value)
        assertFalse(home.send(movie, BoardAction.Pause))
        assertEquals(listOf("seek:200"), first.sent)
        assertEquals(listOf("pause"), second.sent)
        assertTrue(video.sent.isEmpty())
    }

    @Test fun homeSwitchesToAppleVideoAndNeverRevivesAnotherPausedItem() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val home = MediaWatcher.homeBoardPlayback(backgroundScope)
        val music = home.state.value.key!!
        assertEquals(BoardKind.Music, home.state.value.kind)
        song.callback.onMetadataChanged(metadata(type = 2))
        assertEquals(BoardKind.Video, home.state.value.kind)
        assertFalse(home.send(music, BoardAction.Seek, 100))
        song.callback.onPlaybackStateChanged(playback(actions = PlaybackState.ACTION_SEEK_TO))
        val pv = home.state.value.key!!
        assertFalse(home.send(pv, BoardAction.Next))
        assertTrue(home.send(pv, BoardAction.Seek, 42000))
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        val paused = home.state.value.key!!
        song.callback.onMetadataChanged(metadata("456"))
        assertEquals(BoardPlaybackState(), home.state.value)
        song.callback.onMetadataChanged(metadata(type = 2))
        assertEquals(BoardPlaybackState(), home.state.value)
        assertFalse(home.send(paused, BoardAction.Play))
        assertEquals(listOf("seek:42000"), song.sent)
    }

    @Test fun homeDisablesHeldCommandsAndExpiresMissingDataAt500ms() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val home = MediaWatcher.homeBoardPlayback(backgroundScope)
        val original = home.state.value.key!!
        val displayed = home.state.value.displayItemKey!!
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_BUFFERING))
        advanceTimeBy(600)
        assertSame(displayed, home.state.value.displayItemKey)
        assertNull(home.state.value.key)
        song.callback.onMetadataChanged(MediaMetadata.Builder(metadata())
            .putLong("android.media.metadata.ADVERTISEMENT", 1).build())
        song.callback.onPlaybackStateChanged(playback())
        assertSame(displayed, home.state.value.displayItemKey)
        assertTrue(home.state.value.actions.isEmpty())
        assertFalse(home.send(original, BoardAction.Pause))
        song.callback.onMetadataChanged(metadata())
        val recovered = home.state.value.key!!
        assertFalse(home.send(original, BoardAction.Seek, 100))
        song.callback.onMetadataChanged(null)
        advanceTimeBy(499)
        song.callback.onPlaybackStateChanged(playback(position = 123))
        assertSame(displayed, home.state.value.displayItemKey)
        assertNull(home.state.value.key)
        assertFalse(home.send(recovered, BoardAction.Seek, 100))
        advanceTimeBy(1)
        runCurrent()
        assertEquals(BoardPlaybackState(), home.state.value)
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED))
        song.callback.onMetadataChanged(metadata())
        assertEquals(BoardPlaybackState(), home.state.value)
        for (status in listOf(PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR)) {
            song.callback.onPlaybackStateChanged(playback())
            val active = home.state.value.key!!
            song.callback.onPlaybackStateChanged(playback(status))
            assertEquals(BoardPlaybackState(), home.state.value)
            assertFalse(home.send(active, BoardAction.Next))
        }
        song.callback.onPlaybackStateChanged(playback())
        val latest = home.state.value.key!!
        MediaWatcher.stop()
        assertEquals(BoardPlaybackState(), home.state.value)
        assertFalse(home.send(latest, BoardAction.Pause))
        assertTrue(song.sent.isEmpty())
    }

    @Test fun distinctHomeAndBoardTargetsAndCachedFlagsControlEverySend() = runTest {
        val song = add(apple)
        val video = add(netflix, playback(actions = 875))
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, netflix)
        val key = board.state.value.key!!
        assertEquals(apple, MediaWatcher.nowPlaying.value!!.pkg)
        assertEquals(netflix, board.state.value.nowPlaying!!.pkg)
        assertFalse(board.send(key, BoardAction.Previous))
        assertFalse(board.send(key, BoardAction.Play))
        assertFalse(board.send(key, BoardAction.Seek))
        assertFalse(board.send(key, BoardAction.Seek, -1))
        assertFalse(board.send(key, BoardAction.Seek, 120001))
        assertTrue(board.send(key, BoardAction.Pause))
        assertTrue(board.send(key, BoardAction.Next))
        assertTrue(board.send(key, BoardAction.Seek, 42000))
        assertTrue(board.send(key, BoardAction.Stop))
        assertEquals(listOf("pause", "next", "seek:42000", "stop"), video.sent)
        assertTrue(song.sent.isEmpty())
        board.updatePartner(apple)
        assertFalse(board.send(key, BoardAction.Pause))
        val music = board.state.value.key!!
        assertTrue(board.send(music, BoardAction.Previous))
        assertTrue(board.send(music, BoardAction.Favorite))
        song.callback.onPlaybackStateChanged(PlaybackState.Builder()
            .setState(PlaybackState.STATE_PLAYING, 0, 1f).setActions(PlaybackState.ACTION_PLAY_PAUSE).build())
        assertFalse(board.send(music, BoardAction.Favorite))
        assertFalse(board.send(board.state.value.key!!, BoardAction.Favorite))
        assertTrue(board.send(board.state.value.key!!, BoardAction.PlayPause))
        assertEquals(listOf("previous", favorite, "pause"), song.sent)
        assertEquals(listOf(1, 1), listOf(song, video).map { it.metadataReads })
        assertEquals(listOf(1, 1), listOf(song, video).map { it.stateReads })
        assertEquals(listOf(1, 1), listOf(song, video).map { it.callbacks.size })
    }

    @Test fun sameTitleIdsQueueChangesAndRoundTripsInvalidateGesturesButNotArtOrPosition() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val start = board.state.value.key!!
        val displayed = board.state.value.displayItemKey!!
        val art = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        song.callback.onMetadataChanged(MediaMetadata.Builder(metadata())
            .putBitmap(MediaMetadata.METADATA_KEY_ART, art).build())
        repeat(100) { song.callback.onPlaybackStateChanged(playback(position = it.toLong())) }
        assertSame(art, board.state.value.nowPlaying!!.artwork)
        assertEquals(99L, board.state.value.nowPlaying!!.positionMs)
        assertSame(start, board.state.value.key)
        assertSame(displayed, board.state.value.displayItemKey)
        song.callback.onMetadataChanged(metadata("456"))
        val second = board.state.value.key!!
        val secondDisplayed = board.state.value.displayItemKey!!
        assertNotSame(displayed, secondDisplayed)
        assertSame(start.session, second.session)
        assertNotSame(start.item, second.item)
        assertFalse(board.send(start, BoardAction.Seek, 100))
        song.callback.onMetadataChanged(metadata("456", 2))
        val pv = board.state.value.key!!
        assertEquals(BoardKind.Video, board.state.value.kind)
        assertNotSame(secondDisplayed, board.state.value.displayItemKey)
        assertEquals("456", board.state.value.nowPlaying!!.lyricsRequest!!.identity.appleMusicId)
        assertFalse(board.send(second, BoardAction.Next))
        song.callback.onMetadataChanged(metadata())
        assertEquals(BoardKind.Music, board.state.value.kind)
        assertNotSame(displayed, board.state.value.displayItemKey)
        assertFalse(board.send(pv, BoardAction.Pause))
        assertFalse(board.send(start, BoardAction.Seek, 100))
        val beforeQueue = board.state.value.key!!
        val beforeQueueDisplay = board.state.value.displayItemKey!!
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertNotSame(beforeQueueDisplay, board.state.value.displayItemKey)
        assertFalse(board.send(beforeQueue, BoardAction.Seek, 100))
        val beforeFlags = board.state.value.key!!
        song.callback.onPlaybackStateChanged(playback(actions = 0, queueId = 2))
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertFalse(board.send(beforeFlags, BoardAction.Seek, 100))
        val beforeDuration = board.state.value.key!!
        song.callback.onMetadataChanged(metadata(duration = 0))
        assertFalse(board.send(beforeDuration, BoardAction.Seek, 100))
        assertFalse(board.send(board.state.value.key!!, BoardAction.Seek, 0))
        assertTrue(song.sent.isEmpty())
        assertEquals(1, song.stateReads)
        assertEquals(1, song.metadataReads)
    }

    @Test fun samePackageSessionsAndOldCallbacksCannotReceiveEachOthersCommands() = runTest {
        val first = add(apple)
        val second = add(apple, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val old = board.state.value.key!!
        val displayed = board.state.value.displayItemKey!!
        val stale = first.callback
        second.callback.onPlaybackStateChanged(playback())
        assertSame(old, board.state.value.key)
        stale.onSessionDestroyed()
        val fresh = board.state.value.key!!
        assertNotSame(old.session, fresh.session)
        assertNotSame(displayed, board.state.value.displayItemKey!!)
        stale.onMetadataChanged(null)
        assertFalse(board.send(old, BoardAction.Seek, 100))
        assertFalse(board.send(old, BoardAction.Pause))
        assertTrue(board.send(fresh, BoardAction.Seek, 100))
        second.callback.onSessionDestroyed()
        assertEquals(BoardKind.None, board.state.value.kind)
        assertNull(board.state.value.displayItemKey)
        assertFalse(board.send(fresh, BoardAction.Next))
        assertTrue(first.sent.isEmpty())
        assertEquals(listOf("seek:100"), second.sent)
    }

    @Test fun graceIsBoundedAndCancelledOnRecoveryReplacementStopAndDisconnect() = runTest {
        val song = add(apple)
        val video = add(netflix, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val start = board.state.value.key!!
        val displayed = board.state.value.displayItemKey!!
        song.callback.onMetadataChanged(null)
        assertSame(displayed, board.state.value.displayItemKey)
        assertNull(board.state.value.key)
        assertTrue(board.state.value.actions.isEmpty())
        assertFalse(board.send(start, BoardAction.Pause))
        advanceTimeBy(499)
        song.callback.onPlaybackStateChanged(playback(position = 123))
        assertEquals(BoardKind.Music, board.state.value.kind)
        assertSame(displayed, board.state.value.displayItemKey)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(BoardPlaybackState(), board.state.value)
        song.callback.onMetadataChanged(metadata())
        val restarted = board.state.value.displayItemKey!!
        assertNotSame(displayed, restarted)
        val beforeMissing = board.state.value.key!!
        song.callback.onPlaybackStateChanged(null)
        assertSame(restarted, board.state.value.displayItemKey)
        assertNull(board.state.value.key)
        assertTrue(board.state.value.actions.isEmpty())
        assertFalse(board.send(beforeMissing, BoardAction.Seek, 100))
        advanceTimeBy(400)
        song.callback.onPlaybackStateChanged(playback())
        val recovered = board.state.value.key!!
        assertSame(restarted, board.state.value.displayItemKey)
        assertNotSame(beforeMissing, recovered)
        assertFalse(board.send(beforeMissing, BoardAction.Seek, 100))
        assertFalse(board.send(start, BoardAction.Seek, 100))
        advanceTimeBy(200)
        assertSame(recovered, board.state.value.key)
        song.callback.onMetadataChanged(null)
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_STOPPED))
        assertEquals(BoardKind.None, board.state.value.kind)
        assertNull(board.state.value.displayItemKey)
        song.callback.onMetadataChanged(metadata())
        song.callback.onPlaybackStateChanged(playback())
        val afterStop = board.state.value.displayItemKey!!
        assertNotSame(restarted, afterStop)
        song.callback.onMetadataChanged(null)
        video.callback.onPlaybackStateChanged(playback())
        assertEquals(BoardKind.Video, board.state.value.kind)
        assertNotSame(afterStop, board.state.value.displayItemKey!!)
        song.callback.onPlaybackStateChanged(playback(position = 200))
        assertEquals(BoardKind.Video, board.state.value.kind)
        advanceTimeBy(501)
        assertEquals(netflix, board.state.value.nowPlaying!!.pkg)
        val old = board.state.value.key!!
        video.callback.onMetadataChanged(null)
        MediaWatcher.stop()
        assertEquals(BoardPlaybackState(), board.state.value)
        assertFalse(board.send(old, BoardAction.Pause))
        assertTrue(video.sent.isEmpty())
        assertTrue(song.sent.isEmpty())
    }

    @Test fun musicSkipsKeepDisplayUntilNewTrackPlaysAndCancelExpiry() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        for ((status, id) in listOf(
            PlaybackState.STATE_SKIPPING_TO_NEXT to "456",
            PlaybackState.STATE_SKIPPING_TO_PREVIOUS to "123",
            PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM to "789",
        )) {
            val before = board.state.value
            val old = before.key!!
            val held = before.copy(key = null, actions = emptySet())
            song.callback.onPlaybackStateChanged(playback(status))
            assertEquals(held, board.state.value)
            assertFalse(board.send(old, BoardAction.Seek, 100))
            advanceTimeBy(400)
            song.callback.onMetadataChanged(metadata(id))
            assertEquals(held, board.state.value)
            assertFalse(board.send(old, BoardAction.Next))

            song.callback.onPlaybackStateChanged(playback())
            val recovered = board.state.value
            val fresh = recovered.key!!
            assertEquals(BoardKind.Music, recovered.kind)
            assertEquals(id, recovered.nowPlaying!!.lyricsRequest!!.identity.appleMusicId)
            assertNotSame(before.displayItemKey!!, recovered.displayItemKey!!)
            assertNotSame(old, fresh)
            assertFalse(board.send(old, BoardAction.Seek, 100))
            advanceTimeBy(101)
            assertSame(fresh, board.state.value.key)
            assertTrue(board.send(fresh, BoardAction.Seek, 200))
        }
        assertEquals(listOf("seek:200", "seek:200", "seek:200"), song.sent)
    }

    @Test fun repeatedMusicSkipNotificationsDoNotExtendThe500msDeadline() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val before = board.state.value
        val skipping = PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM
        song.callback.onPlaybackStateChanged(playback(skipping))
        advanceTimeBy(499)
        song.callback.onPlaybackStateChanged(playback(skipping, position = 123))
        assertEquals(before.copy(key = null, actions = emptySet()), board.state.value)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(BoardPlaybackState(), board.state.value)
        assertFalse(board.send(before.key!!, BoardAction.Next))
        assertTrue(song.sent.isEmpty())
    }

    @Test fun skipsRequirePriorMusicAndEndOnVideoStopOrError() = runTest {
        val skipping = playback(PlaybackState.STATE_SKIPPING_TO_NEXT)
        val song = add(apple, skipping)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        assertEquals(BoardPlaybackState(), board.state.value)

        song.callback.onMetadataChanged(metadata(type = 2))
        song.callback.onPlaybackStateChanged(playback())
        assertEquals(BoardKind.Video, board.state.value.kind)
        song.callback.onPlaybackStateChanged(skipping)
        assertEquals(BoardPlaybackState(), board.state.value)

        song.callback.onMetadataChanged(metadata())
        song.callback.onPlaybackStateChanged(playback())
        song.callback.onPlaybackStateChanged(skipping)
        assertEquals(BoardKind.Music, board.state.value.kind)
        song.callback.onMetadataChanged(metadata(type = 2))
        assertEquals(BoardPlaybackState(), board.state.value)

        song.callback.onMetadataChanged(metadata())
        for (status in listOf(PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR)) {
            song.callback.onPlaybackStateChanged(playback())
            song.callback.onPlaybackStateChanged(skipping)
            assertEquals(BoardKind.Music, board.state.value.kind)
            song.callback.onPlaybackStateChanged(playback(status))
            assertEquals(BoardPlaybackState(), board.state.value)
        }
    }

    @Test fun bufferingAndAdvertisementKeepLayoutButNeverAcceptGestures() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val before = board.state.value.key!!
        val displayed = board.state.value.displayItemKey!!
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_BUFFERING))
        advanceTimeBy(600)
        assertEquals(BoardKind.Music, board.state.value.kind)
        assertSame(displayed, board.state.value.displayItemKey)
        assertNull(board.state.value.key)
        assertTrue(board.state.value.actions.isEmpty())
        assertFalse(board.send(before, BoardAction.Seek, 0))
        song.callback.onMetadataChanged(MediaMetadata.Builder(metadata(type = 2))
            .putLong("android.media.metadata.ADVERTISEMENT", 1).build())
        song.callback.onPlaybackStateChanged(playback())
        assertEquals(BoardKind.Music, board.state.value.kind)
        assertSame(displayed, board.state.value.displayItemKey)
        assertNull(board.state.value.key)
        assertTrue(board.state.value.actions.isEmpty())
        assertFalse(board.send(before, BoardAction.Next))
        song.callback.onMetadataChanged(metadata())
        assertNotNull(board.state.value.key)
        assertSame(displayed, board.state.value.displayItemKey)
        assertNotSame(before, board.state.value.key)
        assertFalse(board.send(before, BoardAction.Seek, 0))
        assertFalse(board.send(before, BoardAction.Next))
        assertTrue(song.sent.isEmpty())
        assertTrue(board.send(board.state.value.key!!, BoardAction.Seek, 42000))
        assertEquals(listOf("seek:42000"), song.sent)
    }

    @Test fun firstConfirmationOfPlayingPartnerKeepsPauseButExpiryPreventsResurrection() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, null)
        board.updatePartner(apple)
        val displayed = board.state.value.displayItemKey!!
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED))
        val paused = board.state.value.key!!
        assertEquals(BoardKind.Music, board.state.value.kind)
        assertSame(displayed, board.state.value.displayItemKey)
        board.updatePartner(null)
        assertEquals(BoardKind.None, board.state.value.kind)
        assertNull(board.state.value.displayItemKey)
        board.updatePartner(apple)
        assertEquals(BoardKind.None, board.state.value.kind)
        assertFalse(board.send(paused, BoardAction.Play))
        assertTrue(song.sent.isEmpty())
    }

    @Test fun latePartnerCanRestoreOnceAndScopeCancellationDropsAllAuthority() = runTest {
        val song = add(apple, playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY_PAUSE))
        val video = add(netflix, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        val scope = CoroutineScope(coroutineContext + Job())
        val board = MediaWatcher.boardPlayback(scope, null)
        try {
            assertEquals(BoardKind.None, board.state.value.kind)
            board.updatePartner(apple)
            val paused = board.state.value.key!!
            assertTrue(board.send(paused, BoardAction.PlayPause))
            song.callback.onPlaybackStateChanged(playback())
            board.updatePartner(tver)
            assertEquals(BoardKind.Music, board.state.value.kind)
            song.callback.onPlaybackStateChanged(playback(position = 100))
            song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED))
            assertEquals(BoardKind.None, board.state.value.kind)
            board.updatePartner(netflix)
            assertEquals(BoardKind.None, board.state.value.kind)
            video.callback.onPlaybackStateChanged(playback())
            val key = board.state.value.key!!
            scope.cancel()
            assertFalse(board.send(key, BoardAction.Next))
            runCurrent()
            assertEquals(BoardPlaybackState(), board.state.value)
            val fresh = MediaWatcher.boardPlayback(backgroundScope, netflix)
            assertFalse(fresh.send(key, BoardAction.Pause))
            video.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, 7339997))
            assertTrue(fresh.send(fresh.state.value.key!!, BoardAction.Play))
            assertEquals(BoardPlaybackState(), board.state.value)
            assertEquals(listOf("play"), video.sent)
            assertEquals(listOf("play"), song.sent)
        } finally {
            scope.cancel()
        }
    }
}
