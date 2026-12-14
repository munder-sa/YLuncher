package com.gt8d.launcher.media

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.media.MediaWatcherTest.ControllerShadow
import com.gt8d.launcher.media.MediaWatcherTest.TransportShadow
import com.gt8d.launcher.media.lyrics.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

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

    private val spotify = "com.spotify.music"

    private fun untypedTrack() = MediaMetadata.Builder(trackWithoutId("Title", "Artist"))
        .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "123").build()

    private fun advertisement(track: MediaMetadata) = MediaMetadata.Builder(track)
        .putLong("android.media.metadata.ADVERTISEMENT", 1).build()

    private fun songKey(pkg: String) = LyricsKey(pkg, LyricsRequest(
        LyricsQuery("Title", "Artist", null, 120L),
        LyricsIdentity(if (pkg == apple) "123" else null),
    ))

    private fun assertNormalPlayback(pkg: String, key: LyricsKey?, playing: Boolean = true, position: Long = 0) {
        val now = requireNotNull(MediaWatcher.nowPlaying.value)
        assertEquals(pkg, now.pkg)
        assertEquals("Title", now.title)
        assertEquals("Title", now.metaTitle)
        assertEquals("Artist", now.artist)
        assertEquals(120000L, now.durationMs)
        assertEquals(playing, now.playing)
        assertEquals(position, now.positionMs)
        assertEquals(pkg, key?.request?.query, now.lyricsQuery)
        assertEquals(pkg, key?.request, now.lyricsRequest)
    }

    private fun TestScope.selectedHistory(source: LyricsSource): List<LyricsKey?> {
        val history = mutableListOf<LyricsKey?>()
        backgroundScope.launch { source.selected.collect { history += it } }
        runCurrent()
        return history
    }

    @Test fun appleAdInterruptsLyricsUntilTheSameSongReturns() =
        checkLyricsRoundTrip(apple, metadata(), advertisement(metadata()))

    @Test fun appleVideoInterruptsLyricsUntilTheSameSongReturns() =
        checkLyricsRoundTrip(apple, metadata(), metadata(type = 2))

    @Test fun spotifyAdInterruptsLyricsUntilTheSameSongReturns() =
        checkLyricsRoundTrip(spotify, untypedTrack(), advertisement(untypedTrack()))

    private fun checkLyricsRoundTrip(pkg: String, track: MediaMetadata, interruption: MediaMetadata) = runTest {
        val song = add(pkg).also { it.metadataValue = track }
        MediaWatcher.start(app)
        val history = selectedHistory(LyricsSource(MediaWatcher.nowPlaying))
        val key = songKey(pkg)
        assertNormalPlayback(pkg, key)
        song.callback.onMetadataChanged(MediaMetadata.Builder(track).build())
        runCurrent()
        assertNormalPlayback(pkg, key)
        assertEquals(listOf(key), history)

        song.callback.onMetadataChanged(interruption)
        runCurrent()
        assertNormalPlayback(pkg, null)
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, position = 500))
        runCurrent()
        assertNormalPlayback(pkg, null, playing = false, position = 500)
        song.callback.onPlaybackStateChanged(playback(position = 600))
        runCurrent()
        assertNormalPlayback(pkg, null, position = 600)
        assertEquals(listOf(key, null), history)

        song.callback.onMetadataChanged(track)
        runCurrent()
        assertNormalPlayback(pkg, key, position = 600)
        assertEquals(listOf(key, null, key), history)
        assertEquals(1, song.metadataReads)
        assertEquals(1, song.stateReads)
    }

    @Test fun videoAppsNeverSelectLyricsForSongMetadata() = checkAppLyrics(
        listOf(netflix, "jp.unext.mediaplayer", tver, "com.google.android.youtube", "app.morphe.android.youtube"),
        eligible = false,
    )

    @Test fun musicAppsKeepLyricsWithoutAppleItemType() = checkAppLyrics(
        listOf(spotify, "com.google.android.apps.youtube.music", "app.morphe.android.apps.youtube.music", apple),
        eligible = true,
    )

    private fun checkAppLyrics(packages: List<String>, eligible: Boolean) = runTest {
        // 監視を止めてから同じ shadow を使い直し、アクティブなセッションを常に一つにする。
        val controller = add(packages.first()).also { it.metadataValue = untypedTrack() }
        val source = LyricsSource(MediaWatcher.nowPlaying)
        for (pkg in packages) {
            controller.pkg = pkg
            MediaWatcher.start(app)
            val key = if (eligible) songKey(pkg) else null
            assertNormalPlayback(pkg, key)
            assertEquals(pkg, key, source.selected.first())
            controller.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, position = 500))
            assertNormalPlayback(pkg, key, playing = false, position = 500)
            assertEquals(pkg, key, source.selected.first())
            controller.callback.onPlaybackStateChanged(playback(position = 600))
            assertNormalPlayback(pkg, key, position = 600)
            assertEquals(pkg, key, source.selected.first())
            MediaWatcher.stop()
        }
    }

    @Test fun closingSplitMusicDoesNotSelectTheNormalAdOrVideo() = runTest {
        val normal = add(apple)
        val music = add(spotify, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        music.callback.onPlaybackStateChanged(playback())
        val board = MediaWatcher.boardPlayback(backgroundScope, spotify)
        val source = LyricsSource(MediaWatcher.nowPlaying)
        val history = selectedHistory(source)
        for (interruption in listOf(advertisement(metadata()), metadata(type = 2))) {
            val owner = backgroundScope.launch { source.whileVisible(board.state) }
            runCurrent()
            assertEquals(songKey(spotify), history.last())
            normal.callback.onMetadataChanged(interruption)
            runCurrent()
            assertEquals(apple, MediaWatcher.nowPlaying.value!!.pkg)
            assertEquals(songKey(spotify), history.last())
            owner.cancelAndJoin()
            runCurrent()
            assertNull(history.last())
            normal.callback.onMetadataChanged(metadata())
            runCurrent()
            assertEquals(songKey(apple), history.last())
        }
    }

    private inner class AppleLyricsPlayback(scope: TestScope, folder: TemporaryFolder, initial: MediaMetadata) {
        val song = add(apple).also { it.metadataValue = initial }
        val enabled = MutableSharedFlow<Boolean>(replay = 1)
        val calls = mutableListOf<String>()
        val fetched = LyricsState.Plain("Synthetic lyrics")
        val source = LyricsSource(MediaWatcher.nowPlaying)
        private val clock = { scope.testScheduler.currentTime }

        init {
            MediaWatcher.start(app)
            assertTrue(enabled.tryEmit(true))
            observeAppleMusicRestore(scope.backgroundScope, source.selected, enabled) { calls += "restore" }
        }

        val repo = LyricsRepository(
            scope.backgroundScope, source.selected, enabled, LyricsCache(folder.newFolder(), clock),
            fetch = {
                calls += "LRCLIB"
                assertEquals(songKey(apple).request.query, it)
                // キャンセル後にも古い応答が返る取得先を再現する。
                withContext(NonCancellable) { delay(1000) }
                FetchResult(fetched, cacheable = false)
            },
            clock = clock, io = StandardTestDispatcher(scope.testScheduler),
            amllCache = AmllCache(folder.newFolder(), clock),
            fetchAmll = {
                calls += "AMLL"
                assertEquals(songKey(apple).request, it)
                AmllResult(LyricsState.Missing, AmllReason.NOT_FOUND)
            },
            appleConnection = MutableStateFlow(AppleMusicConnection(AppleMusicStatus.CONNECTED, 1, "jp")),
            fetchApple = { request, _ ->
                calls += "Apple"
                assertEquals(songKey(apple).request, request)
                AppleLyricsResult(LyricsState.Missing, AppleLyricsReason.NOT_FOUND)
            },
        )
    }

    private fun runAppleLyricsTest(initial: MediaMetadata, verify: suspend TestScope.(AppleLyricsPlayback) -> Unit) {
        val folder = TemporaryFolder()
        folder.create()
        try {
            runTest { verify(AppleLyricsPlayback(this, folder, initial)) }
        } finally {
            folder.delete()
        }
    }

    @Test fun initialAppleAdSkipsFetchAndRestoreUntilMusic() = checkInitialExclusion(advertisement(metadata()))

    @Test fun initialAppleVideoSkipsFetchAndRestoreUntilMusic() = checkInitialExclusion(metadata(type = 2))

    private fun checkInitialExclusion(initial: MediaMetadata) = runAppleLyricsTest(initial) { f ->
        val off = LyricsResult(null, LyricsState.Off)
        val history = selectedHistory(f.source)
        advanceTimeBy(2000)
        assertEquals(emptyList<String>(), f.calls)
        assertEquals(listOf(null), history)
        assertEquals(off, f.repo.state)
        assertNormalPlayback(apple, null)

        val stale = f.song.callback
        MediaWatcher.start(app)
        runCurrent()
        assertNotSame(stale, f.song.callback)
        stale.onMetadataChanged(metadata())
        runCurrent()
        f.enabled.emit(false)
        runCurrent()
        f.enabled.emit(true)
        f.song.callback.onPlaybackStateChanged(playback(position = 500))
        advanceTimeBy(2000)
        assertNormalPlayback(apple, null, position = 500)
        assertEquals(listOf(null), history)
        assertEquals(emptyList<String>(), f.calls)
        assertEquals(off, f.repo.state)

        f.song.callback.onMetadataChanged(metadata())
        advanceTimeBy(2000)
        val expected = LyricsResult(songKey(apple), f.fetched)
        assertEquals(expected, f.repo.state)
        f.enabled.emit(true)
        runCurrent()
        f.song.callback.onPlaybackStateChanged(playback(position = 2000))
        advanceTimeBy(2000)
        assertEquals(listOf(null, songKey(apple)), history)
        assertEquals(listOf("restore", "Apple", "AMLL", "LRCLIB"), f.calls)
        assertEquals(expected, f.repo.state)
    }

    @Test fun adClearsInFlightLyricsAndRejectsTheLateResult() = runAppleLyricsTest(metadata()) { f ->
        advanceTimeBy(700)
        val once = listOf("restore", "Apple", "AMLL", "LRCLIB")
        assertEquals(once, f.calls)
        val loading = LyricsResult(songKey(apple), LyricsState.Loading)
        assertEquals(loading, f.repo.state)
        val results = mutableListOf<LyricsResult>()
        backgroundScope.launch { f.repo.results.collect { results += it } }
        runCurrent()
        f.song.callback.onMetadataChanged(advertisement(metadata()))
        runCurrent()
        val off = LyricsResult(null, LyricsState.Off)
        val duringAd = f.repo.state
        advanceTimeBy(2000)
        assertEquals(off, duringAd)
        assertEquals(off, f.repo.state)
        assertEquals(listOf(loading, off), results)
        assertEquals(once, f.calls)
    }

    @Test fun additionalVideoAppsNeverSelectLyricsForSongMetadata() = checkAppLyrics(
        listOf(
            Defaults.PKG_PRIME_VIDEO, Defaults.PKG_ABEMA, Defaults.PKG_VIDEO,
            "com.apple.atve.androidtv.appletv", Defaults.PKG_NEWPIPE,
        ),
        eligible = false,
    )

    @Test fun unclassifiedPlayersKeepNormalLyrics() = checkAppLyrics(
        listOf("unknown.player", Defaults.PKG_VLC),
        eligible = true,
    )

    @Test fun unknownAppleItemTypeKeepsLyricsExceptDuringAds() {
        val track = metadata(type = 99)
        checkLyricsRoundTrip(apple, track, advertisement(track))
    }

    @Test fun sameAppleSessionOnSplitAndNormalStopsLyricsForSameIdVideoAndResumes() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val source = LyricsSource(MediaWatcher.nowPlaying)
        val owner = backgroundScope.launch { source.whileVisible(board.state) }
        val history = selectedHistory(source)
        val key = songKey(apple)

        fun assertSplitItem(kind: BoardKind) {
            val shown = board.state.value
            assertTrue(owner.isActive)
            assertEquals(kind, shown.kind)
            assertNotNull(shown.key)
            val now = requireNotNull(shown.nowPlaying)
            assertEquals("123", now.lyricsIdentity.appleMusicId)
            assertEquals(key.request, now.lyricsRequest)
        }

        assertSplitItem(BoardKind.Music)
        assertNormalPlayback(apple, key)
        assertEquals(listOf(key), history)

        song.callback.onMetadataChanged(metadata(type = 2))
        runCurrent()
        assertSplitItem(BoardKind.Video)
        assertNormalPlayback(apple, null)
        val video = requireNotNull(MediaWatcher.nowPlaying.value)
        assertEquals(key.request.identity, video.lyricsIdentity)
        assertNull(video.copy(positionMs = 500).lyricsKey())
        assertEquals(listOf(key, null), history)

        song.callback.onPlaybackStateChanged(playback(position = 500))
        runCurrent()
        assertNormalPlayback(apple, null, position = 500)
        assertEquals(listOf(key, null), history)

        song.callback.onMetadataChanged(metadata())
        runCurrent()
        assertSplitItem(BoardKind.Music)
        assertNormalPlayback(apple, key, position = 500)
        assertEquals(listOf(key, null, key), history)
        assertEquals(1, song.metadataReads)
        assertEquals(1, song.stateReads)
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

    private fun TestScope.visitBoard(
        memory: BoardPlaybackMemory,
        partner: String?,
        check: (BoardPlayback) -> Unit,
    ) {
        val scope = CoroutineScope(coroutineContext + Job())
        val board = MediaWatcher.boardPlayback(scope, partner, memory)
        try {
            check(board)
        } finally {
            scope.cancel()
            runCurrent()
        }
        assertEquals(BoardPlaybackState(), board.state.value)
    }

    @Test fun splitRestoresOnlyTheSameSongPausedWhileHiddenAndIssuesFreshKeys() = runTest {
        val song = add(apple)
        val other = add(apple, playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        MediaWatcher.start(app)
        val panel = BoardPlaybackMemory()
        visitBoard(panel, apple) { assertTrue(it.state.value.nowPlaying!!.playing) }
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        lateinit var old: BoardPlaybackKey
        visitBoard(panel, apple) {
            assertFalse(it.state.value.nowPlaying!!.playing)
            old = it.state.value.key!!
        }
        visitBoard(panel, apple) {
            val fresh = it.state.value.key!!
            assertNotSame(old, fresh)
            assertFalse(it.send(old, BoardAction.Play))
            assertTrue(it.send(fresh, BoardAction.Play))
        }
        song.callback.onMetadataChanged(metadata("456"))
        visitBoard(panel, apple) { assertEquals(BoardPlaybackState(), it.state.value) }
        assertEquals(listOf("play"), song.sent)
        assertTrue(other.sent.isEmpty())
    }

    @Test fun pausedSongCanGainAlbumAndDurationWhileHiddenButNeedsANewKey() = runTest {
        val song = add(apple, playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        song.metadataValue = metadata(duration = 0)
        MediaWatcher.start(app)
        val panel = BoardPlaybackMemory()
        lateinit var old: BoardPlaybackKey
        visitBoard(panel, apple) {
            val now = it.state.value.nowPlaying!!
            assertNull(now.album)
            assertNull(now.durationMs)
            old = it.state.value.key!!
        }
        song.callback.onMetadataChanged(MediaMetadata.Builder(metadata())
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "Album").build())
        visitBoard(panel, apple) {
            val now = it.state.value.nowPlaying!!
            assertFalse(now.playing)
            assertEquals("Album", now.album)
            assertEquals(120000L, now.durationMs)
            val fresh = it.state.value.key!!
            assertNotSame(old, fresh)
            assertFalse(it.send(old, BoardAction.Play))
            assertTrue(it.send(fresh, BoardAction.Play))
        }
        song.callback.onMetadataChanged(metadata())
        visitBoard(panel, apple) { assertEquals(BoardPlaybackState(), it.state.value) }
        assertEquals(listOf("play"), song.sent)
    }

    @Test fun identicalPausedControllerRegisteredAgainCannotRestoreInTheSamePanel() = runTest {
        val song = add(apple, playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        MediaWatcher.start(app)
        val panel = BoardPlaybackMemory()
        visitBoard(panel, apple) { assertNotNull(it.state.value.key) }
        val stale = song.callback
        MediaWatcher.start(app)
        assertNotSame(stale, song.callback)
        visitBoard(panel, apple) {
            stale.onPlaybackStateChanged(playback())
            assertEquals(BoardPlaybackState(), it.state.value)
        }
        visitBoard(BoardPlaybackMemory(), apple) { assertNotNull(it.state.value.key) }
        visitBoard(panel, apple) {
            assertEquals(BoardPlaybackState(), it.state.value)
            song.callback.onPlaybackStateChanged(playback())
            assertTrue(it.state.value.nowPlaying!!.playing)
        }
        assertTrue(song.sent.isEmpty())
    }

    @Test fun firstPartnerCanArriveAfterAnEmptyVisitButCannotReplaceAnExpiredPause() = runTest {
        add(apple, playback(PlaybackState.STATE_PAUSED))
        val video = add(netflix, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        val panel = BoardPlaybackMemory()
        visitBoard(panel, null) { assertEquals(BoardPlaybackState(), it.state.value) }
        visitBoard(panel, null) {
            it.updatePartner(apple)
            assertEquals(apple, it.state.value.nowPlaying!!.pkg)
        }
        visitBoard(panel, netflix) { assertEquals(BoardPlaybackState(), it.state.value) }
        visitBoard(panel, null) {
            it.updatePartner(apple)
            assertEquals(BoardPlaybackState(), it.state.value)
            video.callback.onPlaybackStateChanged(playback())
            assertEquals(netflix, it.state.value.nowPlaying!!.pkg)
        }
    }

    @Test fun replacingOrLosingAnUnshownPartnerEndsInitialRestoreAcrossVisits() = runTest {
        add(netflix, playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        MediaWatcher.start(app)
        for (replacement in listOf(netflix, null)) {
            val panel = BoardPlaybackMemory()
            visitBoard(panel, apple) {
                assertEquals(BoardPlaybackState(), it.state.value)
                it.updatePartner(replacement)
                assertEquals(BoardPlaybackState(), it.state.value)
            }
            visitBoard(panel, netflix) { assertEquals(BoardPlaybackState(), it.state.value) }
        }
        val panel = BoardPlaybackMemory()
        visitBoard(panel, apple) { assertEquals(BoardPlaybackState(), it.state.value) }
        visitBoard(panel, netflix) { assertEquals(BoardPlaybackState(), it.state.value) }
    }

    @Test fun ambiguousPlayingSessionsCannotBecomeAnInitialPauseWhileHidden() = runTest {
        val first = add(apple)
        val second = add(apple)
        MediaWatcher.start(app)
        val panel = BoardPlaybackMemory()
        visitBoard(panel, apple) { assertEquals(BoardPlaybackState(), it.state.value) }
        first.callback.onSessionDestroyed()
        second.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        visitBoard(panel, apple) {
            assertEquals(BoardPlaybackState(), it.state.value)
            second.callback.onPlaybackStateChanged(playback())
            assertTrue(it.state.value.nowPlaying!!.playing)
        }
    }

    @Test fun lateCancellationCannotUndoPartnerChangeInNewSubscription() = runTest {
        val song = add(apple)
        add(netflix, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        val panel = BoardPlaybackMemory()
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            val old = MediaWatcher.boardPlayback(scope, apple, panel)
            val key = old.state.value.key!!
            visitBoard(panel, apple) {
                it.updatePartner(netflix)
                it.updatePartner(apple)
                assertTrue(it.state.value.nowPlaying!!.playing)
                assertFalse(old.send(key, BoardAction.Pause))
            }
            // 新しい購読が終了した後に、旧購読だけに通知とキャンセルが届く。
            song.callback.onPlaybackStateChanged(playback(position = 100))
            scope.cancel()
            runCurrent()
            assertEquals(BoardPlaybackState(), old.state.value)
            visitBoard(panel, apple) {
                assertTrue(it.state.value.nowPlaying!!.playing)
                song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED))
                assertEquals(BoardPlaybackState(), it.state.value)
            }
            visitBoard(panel, netflix) { assertEquals(BoardPlaybackState(), it.state.value) }
            assertTrue(song.sent.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test fun pausedDetailsArriveInStagesOnSplitAndHomeWithoutRevivingOldKeys() = runTest {
        val song = add(apple, playback(PlaybackState.STATE_PAUSED, PlaybackState.ACTION_PLAY))
        song.metadataValue = MediaMetadata.Builder(metadata(duration = -1))
            .putString(MediaMetadata.METADATA_KEY_ARTIST, " ").build()
        MediaWatcher.start(app)
        val boards = listOf(
            MediaWatcher.boardPlayback(backgroundScope, apple), MediaWatcher.homeBoardPlayback(backgroundScope),
        )
        val initial = boards.map { it.state.value }
        val artist = metadata(duration = -1)
        val album = MediaMetadata.Builder(artist).putString(MediaMetadata.METADATA_KEY_ALBUM, "Album").build()
        val full = MediaMetadata.Builder(album).putLong(MediaMetadata.METADATA_KEY_DURATION, 120000).build()
        for (details in listOf(artist, album, full)) {
            val old = boards.map { it.state.value.key!! }
            song.callback.onMetadataChanged(details)
            boards.forEachIndexed { i, board ->
                val updated = board.state.value
                val now = updated.nowPlaying!!
                assertSame(initial[i].displayItemKey!!, updated.displayItemKey)
                assertEquals("Artist", now.artist)
                assertEquals(details.getString(MediaMetadata.METADATA_KEY_ALBUM), now.album)
                assertEquals(if (details === full) 120000L else null, now.durationMs)
                assertFalse(now.playing)
                assertFalse(board.send(old[i], BoardAction.Play))
                assertTrue(BoardAction.Play in updated.actions)
                assertTrue(board.send(updated.key!!, BoardAction.Play))
            }
        }
        val paused = boards.map { it.state.value.key!! }
        song.callback.onMetadataChanged(MediaMetadata.Builder(full)
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "456").build())
        boards.forEachIndexed { i, board ->
            assertEquals(BoardPlaybackState(), board.state.value)
            assertFalse(board.send(paused[i], BoardAction.Play))
        }
        assertEquals(List(6) { "play" }, song.sent)
    }

    @Test fun musicWithoutSeekOrFavoriteIsConfirmedOnlyAfterMetadataMatchesOnHomeAndSplit() = runTest {
        fun state(status: Int, queueId: Long) = PlaybackState.Builder()
            .setState(status, 0L, 1f, 1000L)
            .setActiveQueueItemId(queueId)
            .setActions(PlaybackState.ACTION_PLAY_PAUSE)
            .build()

        val song = add(apple, state(PlaybackState.STATE_PLAYING, 1))
        MediaWatcher.start(app)
        val boards = listOf(
            MediaWatcher.homeBoardPlayback(backgroundScope), MediaWatcher.boardPlayback(backgroundScope, apple),
        )
        fun assertMusic(playing: Boolean, awaiting: Boolean) {
            for (board in boards) {
                val shown = board.state.value
                assertEquals(BoardKind.Music, shown.kind)
                assertEquals(playing, shown.nowPlaying!!.playing)
                assertNotNull(shown.key)
                assertFalse(BoardAction.Seek in shown.actions)
                assertFalse(BoardAction.Favorite in shown.actions)
                assertEquals(awaiting, shown.awaitingMetadata)
                assertEquals(!awaiting, shown.confirmedMusic)
            }
        }

        assertMusic(playing = true, awaiting = false)
        song.callback.onPlaybackStateChanged(state(PlaybackState.STATE_PLAYING, 2))
        assertMusic(playing = true, awaiting = true)
        song.callback.onMetadataChanged(metadata("456"))
        assertMusic(playing = true, awaiting = false)
        song.callback.onPlaybackStateChanged(state(PlaybackState.STATE_PAUSED, 2))
        assertMusic(playing = false, awaiting = false)
        song.callback.onPlaybackStateChanged(state(PlaybackState.STATE_STOPPED, 2))
        for (board in boards) {
            val stopped = board.state.value
            assertEquals(BoardPlaybackState(), stopped)
            assertFalse(stopped.awaitingMetadata)
            assertFalse(stopped.confirmedMusic)
        }
    }

    @Test fun missingMetadataAndVideoAreNotConfirmedMusicOnHomeAndSplit() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val boards = listOf(
            MediaWatcher.homeBoardPlayback(backgroundScope), MediaWatcher.boardPlayback(backgroundScope, apple),
        )
        for (board in boards) {
            val music = board.state.value
            assertTrue(music.confirmedMusic)
            assertFalse(music.copy(nowPlaying = null).confirmedMusic)
        }
        song.callback.onMetadataChanged(null)
        for (board in boards) {
            val held = board.state.value
            assertEquals(BoardKind.Music, held.kind)
            assertNotNull(held.nowPlaying)
            assertNull(held.key)
            assertFalse(held.awaitingMetadata)
            assertFalse(held.confirmedMusic)
        }
        song.callback.onMetadataChanged(metadata(type = 2))
        for (board in boards) {
            val video = board.state.value
            assertEquals(BoardKind.Video, video.kind)
            assertNotNull(video.nowPlaying)
            assertNotNull(video.key)
            assertFalse(video.awaitingMetadata)
            assertFalse(video.confirmedMusic)
        }
    }

    @Test fun bufferingConnectingAndAdsFreezeTheInterpolatedPositionUntilPlaybackResumes() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val boards = listOf(
            MediaWatcher.boardPlayback(backgroundScope, apple), MediaWatcher.homeBoardPlayback(backgroundScope),
        )
        val ad = MediaMetadata.Builder(metadata("456")).putLong("android.media.metadata.ADVERTISEMENT", 1).build()
        fun playing(position: Long, speed: Float, time: Long) = PlaybackState.Builder()
            .setState(PlaybackState.STATE_PLAYING, position, speed, time)
            .setActiveQueueItemId(1L).setActions(PlaybackState.ACTION_SEEK_TO).build()
        for (status in listOf(PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING, null)) {
            val start = SystemClock.elapsedRealtime()
            song.callback.onPlaybackStateChanged(playing(10000L, 1.5f, start))
            val before = boards.map { it.state.value }
            ShadowSystemClock.advanceBy(Duration.ofMillis(2000))
            val heldAt = SystemClock.elapsedRealtime()
            assertEquals(13000L, before.first().nowPlaying!!.positionAt(heldAt))
            fun hold() {
                if (status == null) song.callback.onMetadataChanged(ad)
                else song.callback.onPlaybackStateChanged(playback(status, position = 99999))
            }
            hold()
            repeat(2) {
                ShadowSystemClock.advanceBy(Duration.ofMillis(3000))
                boards.forEachIndexed { i, board ->
                    val held = board.state.value
                    val now = held.nowPlaying!!
                    assertFalse(now.playing)
                    assertEquals(0f, now.speed, 0f)
                    assertEquals(13000L, now.positionAt(SystemClock.elapsedRealtime()))
                    assertEquals(before[i].nowPlaying!!.lyricsIdentity, now.lyricsIdentity)
                    assertSame(before[i].displayItemKey!!, held.displayItemKey)
                    assertNull(held.key)
                    assertFalse(held.confirmedMusic)
                    assertTrue(held.actions.isEmpty())
                    assertFalse(board.send(before[i].key!!, BoardAction.Seek, 100))
                }
                hold()
            }
            val resumedAt = SystemClock.elapsedRealtime()
            song.callback.onPlaybackStateChanged(playing(42000L, 1f, resumedAt))
            if (status == null) song.callback.onMetadataChanged(metadata())
            boards.forEachIndexed { i, board ->
                val resumed = board.state.value
                assertSame(before[i].displayItemKey, resumed.displayItemKey)
                assertTrue(resumed.confirmedMusic)
                assertTrue(resumed.nowPlaying!!.playing)
                assertEquals(1f, resumed.nowPlaying!!.speed, 0f)
                assertEquals(43000L, resumed.nowPlaying!!.positionAt(resumedAt + 1000))
                assertFalse(board.send(before[i].key!!, BoardAction.Seek, 100))
                assertTrue(board.send(resumed.key!!, BoardAction.Seek, 200))
            }
        }
        assertEquals(List(6) { "seek:200" }, song.sent)
    }

    private fun assertItemActionsBlocked(board: BoardPlayback, key: BoardPlaybackKey) {
        assertFalse(board.send(key, BoardAction.Seek, 100))
        assertFalse(board.send(key, BoardAction.Favorite))
    }

    @Test fun queueFirstBlocksSeekAndFavoriteThroughTicksArtworkAndOtherSessions() = runTest {
        val song = add(apple)
        val other = add(apple, playback(PlaybackState.STATE_PAUSED))
        MediaWatcher.start(app)
        val split = MediaWatcher.boardPlayback(backgroundScope, apple)
        val old = split.state.value.key!!
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        val middle = split.state.value.key!!
        assertItemActionsBlocked(split, old)
        assertItemActionsBlocked(split, middle)
        assertTrue(split.send(middle, BoardAction.Pause))
        val home = MediaWatcher.homeBoardPlayback(backgroundScope)
        for (board in listOf(split, home)) {
            val pending = board.state.value
            assertEquals("123", pending.nowPlaying!!.lyricsIdentity.appleMusicId)
            assertFalse(BoardAction.Seek in pending.actions)
            assertFalse(BoardAction.Favorite in pending.actions)
            assertItemActionsBlocked(board, pending.key!!)
        }
        repeat(3) {
            song.callback.onPlaybackStateChanged(playback(queueId = 2, position = it.toLong()))
            other.callback.onMetadataChanged(metadata("789"))
            song.callback.onMetadataChanged(MediaMetadata.Builder(metadata())
                .putBitmap(MediaMetadata.METADATA_KEY_ART, Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)).build())
            assertSame(middle, split.state.value.key)
            assertItemActionsBlocked(split, middle)
        }
        song.callback.onMetadataChanged(metadata("456"))
        val fresh = split.state.value.key!!
        assertItemActionsBlocked(split, old)
        assertItemActionsBlocked(split, middle)
        assertFalse(split.send(middle, BoardAction.Pause))
        song.callback.onPlaybackStateChanged(playback(queueId = 2, position = 123))
        assertSame(fresh, split.state.value.key)
        assertTrue(split.send(fresh, BoardAction.Seek, 200))
        assertTrue(split.send(fresh, BoardAction.Favorite))
        assertTrue(home.send(home.state.value.key!!, BoardAction.Favorite))
        assertEquals(listOf("pause", "seek:200", favorite, favorite), song.sent)
        assertTrue(other.sent.isEmpty())
        assertEquals(1, song.metadataReads)
        assertEquals(1, song.stateReads)
    }

    @Test fun skipThenPlayingWithoutQueueIdsWaitsForTheNewTrack() = runTest {
        val song = add(apple, playback(queueId = -1))
        MediaWatcher.start(app)
        val board = MediaWatcher.homeBoardPlayback(backgroundScope)
        val old = board.state.value.key!!
        song.callback.onPlaybackStateChanged(playback(queueId = -1, position = 300))
        assertSame(old, board.state.value.key)
        assertTrue(board.send(old, BoardAction.Seek, 300))
        assertTrue(board.send(old, BoardAction.Favorite))
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_NEXT, queueId = -1))
        assertNull(board.state.value.key)
        song.callback.onPlaybackStateChanged(playback(queueId = -1))
        val middle = board.state.value.key!!
        assertItemActionsBlocked(board, old)
        assertItemActionsBlocked(board, middle)
        assertFalse(BoardAction.Seek in board.state.value.actions)
        assertFalse(BoardAction.Favorite in board.state.value.actions)
        assertTrue(board.send(middle, BoardAction.Pause))
        advanceTimeBy(600)
        song.callback.onPlaybackStateChanged(playback(queueId = -1, position = 400))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onMetadataChanged(metadata("456"))
        val fresh = board.state.value.key!!
        assertItemActionsBlocked(board, middle)
        assertTrue(board.send(fresh, BoardAction.Seek, 500))
        assertTrue(board.send(fresh, BoardAction.Favorite))
        assertEquals(listOf("seek:300", favorite, "pause", "seek:500", favorite), song.sent)
    }

    @Test fun metadataBeforeQueueEnablesTheNewTrackOnlyForThatTransition() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val old = board.state.value.key!!
        song.callback.onMetadataChanged(metadata("456"))
        val early = board.state.value.key!!
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        val fresh = board.state.value.key!!
        assertItemActionsBlocked(board, old)
        assertItemActionsBlocked(board, early)
        assertTrue(board.send(fresh, BoardAction.Seek, 200))
        assertTrue(board.send(fresh, BoardAction.Favorite))
        song.callback.onPlaybackStateChanged(playback(queueId = 3))
        assertItemActionsBlocked(board, board.state.value.key!!)
        assertEquals(listOf("seek:200", favorite), song.sent)
    }

    @Test fun missingIdDuringQueueChangeCannotEraseTheLastKnownTrackAfterRestart() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_STOPPED))
        song.callback.onPlaybackStateChanged(playback())
        assertTrue(board.send(board.state.value.key!!, BoardAction.Favorite))
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onMetadataChanged(metadata(""))
        val partial = board.state.value.key!!
        assertItemActionsBlocked(board, partial)
        song.callback.onMetadataChanged(metadata("456"))
        assertItemActionsBlocked(board, partial)
        assertTrue(board.send(board.state.value.key!!, BoardAction.Seek, 400))
        assertEquals(listOf(favorite, "seek:400"), song.sent)
    }

    @Test fun skipWithMetadataBeforeNewQueueAndNoMediaIdRecoversByTitle() = runTest {
        fun track(title: String) = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, 60000L).build()
        val song = add(apple)
        song.metadataValue = track("First")
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        val old = board.state.value.key!!
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM))
        song.callback.onMetadataChanged(track("Second"))
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        val fresh = board.state.value.key!!
        assertItemActionsBlocked(board, old)
        assertTrue(board.send(fresh, BoardAction.Favorite))
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_NEXT, queueId = 3))
        song.callback.onPlaybackStateChanged(playback(queueId = 3))
        val middle = board.state.value.key!!
        assertItemActionsBlocked(board, middle)
        val actions = PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SEEK_TO
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, actions, queueId = 3))
        val paused = board.state.value.key!!
        assertItemActionsBlocked(board, paused)
        assertTrue(board.send(paused, BoardAction.Play))
        song.callback.onPlaybackStateChanged(playback(queueId = 3))
        song.callback.onMetadataChanged(track("Third"))
        assertItemActionsBlocked(board, middle)
        assertTrue(board.send(board.state.value.key!!, BoardAction.Seek, 400))
        assertEquals(listOf(favorite, "play", "seek:400"), song.sent)
    }

    @Test fun queueChangedDuringAdStillNeedsNewSongMetadataOnReturn() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        song.callback.onMetadataChanged(MediaMetadata.Builder(metadata("789"))
            .putLong("android.media.metadata.ADVERTISEMENT", 1).build())
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertNull(board.state.value.key)
        song.callback.onMetadataChanged(metadata())
        val middle = board.state.value.key!!
        assertItemActionsBlocked(board, middle)
        song.callback.onMetadataChanged(metadata("456"))
        assertItemActionsBlocked(board, middle)
        assertTrue(board.send(board.state.value.key!!, BoardAction.Favorite))
        assertEquals(listOf(favorite), song.sent)
    }

    @Test fun sameQueuePositionConfirmsEarlyMetadataOnlyForTheCurrentTrack() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val boards = listOf(
            MediaWatcher.boardPlayback(backgroundScope, apple), MediaWatcher.homeBoardPlayback(backgroundScope),
        )
        song.callback.onMetadataChanged(metadata("456"))
        val confirmed = boards.map { it.state.value.key!! }
        song.callback.onPlaybackStateChanged(playback(queueId = 1, position = 1))
        song.callback.onMetadataChanged(metadata("456"))
        boards.forEachIndexed { i, board ->
            assertSame(confirmed[i], board.state.value.key)
            assertTrue(board.send(confirmed[i], BoardAction.Seek, 200))
            assertTrue(board.send(confirmed[i], BoardAction.Favorite))
        }

        song.callback.onPlaybackStateChanged(playback(queueId = 2, position = 2))
        val pending = boards.map { it.state.value.key!! }
        boards.forEachIndexed { i, board ->
            val shown = board.state.value
            assertEquals("456", shown.nowPlaying!!.lyricsIdentity.appleMusicId)
            assertFalse(BoardAction.Seek in shown.actions)
            assertFalse(BoardAction.Favorite in shown.actions)
            assertItemActionsBlocked(board, confirmed[i])
            assertItemActionsBlocked(board, pending[i])
            assertTrue(board.send(pending[i], BoardAction.Pause))
        }
        song.callback.onPlaybackStateChanged(playback(queueId = 2, position = 3))
        song.callback.onMetadataChanged(metadata("456"))
        boards.forEachIndexed { i, board ->
            assertSame(pending[i], board.state.value.key)
            assertItemActionsBlocked(board, pending[i])
        }
        song.callback.onMetadataChanged(metadata("789"))
        boards.forEachIndexed { i, board ->
            assertItemActionsBlocked(board, pending[i])
            val fresh = board.state.value.key!!
            assertTrue(board.send(fresh, BoardAction.Seek, 400))
            assertTrue(board.send(fresh, BoardAction.Favorite))
        }
        assertEquals(listOf("seek:200", favorite, "seek:200", favorite, "pause", "pause",
            "seek:400", favorite, "seek:400", favorite), song.sent)
        assertEquals(1, song.metadataReads)
        assertEquals(1, song.stateReads)
    }

    @Test fun detailCorrectionsCannotAnnounceOrCompleteAQueueChange() = runTest {
        fun details(album: String, duration: Long) = MediaMetadata.Builder(metadata(duration = duration))
            .putString(MediaMetadata.METADATA_KEY_ALBUM, album).build()
        val song = add(apple)
        song.metadataValue = details("Original", 120000)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        song.callback.onMetadataChanged(details("Corrected", 120000))
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertItemActionsBlocked(board, board.state.value.key!!)
        for (update in listOf(details("Corrected", 120001), details("Other", 120001), metadata(""), metadata())) {
            song.callback.onMetadataChanged(update)
            assertItemActionsBlocked(board, board.state.value.key!!)
        }
        song.callback.onMetadataChanged(metadata("456"))
        assertTrue(board.send(board.state.value.key!!, BoardAction.Favorite))
        assertEquals(listOf(favorite), song.sent)
    }

    @Test fun adCannotCarryEarlyMetadataOverToAnotherQueue() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.homeBoardPlayback(backgroundScope)
        song.callback.onMetadataChanged(metadata("456"))
        song.callback.onMetadataChanged(MediaMetadata.Builder(metadata("789"))
            .putLong("android.media.metadata.ADVERTISEMENT", 1).build())
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertNull(board.state.value.key)
        song.callback.onMetadataChanged(metadata("456"))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onMetadataChanged(metadata("789"))
        assertTrue(board.send(board.state.value.key!!, BoardAction.Seek, 500))
        assertEquals(listOf("seek:500"), song.sent)
    }

    @Test fun anotherSkipAfterEarlyMetadataRequiresItsOwnTrackEvenWithoutQueueIds() = runTest {
        val song = add(apple, playback(queueId = -1))
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_NEXT, queueId = -1))
        song.callback.onMetadataChanged(metadata("456"))
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_PREVIOUS, queueId = -1))
        song.callback.onPlaybackStateChanged(playback(queueId = -1))
        val pending = board.state.value.key!!
        assertItemActionsBlocked(board, pending)
        song.callback.onMetadataChanged(metadata("456"))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onMetadataChanged(metadata())
        assertItemActionsBlocked(board, pending)
        assertTrue(board.send(board.state.value.key!!, BoardAction.Favorite))
        assertEquals(listOf(favorite), song.sent)
    }

    @Test fun missingIdsCannotMatchAQueueOrEraseThePreviousTrack() = runTest {
        val song = add(apple)
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        song.callback.onMetadataChanged(metadata("456"))
        song.callback.onPlaybackStateChanged(playback(queueId = -1))
        song.callback.onMetadataChanged(metadata(""))
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onPlaybackStateChanged(playback(queueId = -1))
        song.callback.onMetadataChanged(metadata("456"))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onPlaybackStateChanged(playback(queueId = 2))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onMetadataChanged(metadata("789"))
        assertTrue(board.send(board.state.value.key!!, BoardAction.Seek, 600))

        song.callback.onMetadataChanged(metadata("123"))
        song.callback.onMetadataChanged(metadata(" "))
        song.callback.onPlaybackStateChanged(playback(queueId = 3))
        assertItemActionsBlocked(board, board.state.value.key!!)
        song.callback.onMetadataChanged(metadata("456"))
        assertTrue(board.send(board.state.value.key!!, BoardAction.Favorite))
        assertEquals(listOf("seek:600", favorite), song.sent)
    }

    // 両画面で、途中の表示から取得できたキーも復帰後まで追跡する。
    private inner class MusicBoards(
        scope: CoroutineScope,
        initialState: PlaybackState,
        initialTrack: MediaMetadata = metadata(),
    ) {
        private val song = add(apple, initialState).also { it.metadataValue = initialTrack }
        val callback get() = song.callback

        init {
            MediaWatcher.start(app)
        }

        private val boards = listOf(MediaWatcher.homeBoardPlayback(scope), MediaWatcher.boardPlayback(scope, apple))
        private val keys = boards.associateWith { board ->
            val initial = board.state.value
            assertTrack(initial, initialTrack)
            assertFalse(initial.awaitingMetadata)
            assertTrue(initial.confirmedMusic)
            assertTrue(BoardAction.Seek in initial.actions)
            assertTrue(BoardAction.Favorite in initial.actions)
            mutableSetOf(initial.key!!)
        }

        private fun assertTrack(shown: BoardPlaybackState, track: MediaMetadata) {
            val now = shown.nowPlaying!!
            assertEquals(track.getString(MediaMetadata.METADATA_KEY_TITLE), now.title)
            assertEquals(track.getString(MediaMetadata.METADATA_KEY_MEDIA_ID), now.lyricsIdentity.appleMusicId)
            assertEquals(track.getString(MediaMetadata.METADATA_KEY_ARTIST), now.artist)
            assertEquals(track.getString(MediaMetadata.METADATA_KEY_ALBUM), now.album)
        }

        fun assertSkipping() {
            for ((board, old) in keys) {
                assertNull(board.state.value.key)
                assertFalse(board.state.value.confirmedMusic)
                assertTrue(board.state.value.actions.isEmpty())
                old.forEach { assertItemActionsBlocked(board, it) }
            }
            assertTrue(song.sent.isEmpty())
        }

        fun assertPending(track: MediaMetadata) {
            for ((board, seen) in keys) {
                val shown = board.state.value
                assertTrack(shown, track)
                assertTrue(shown.awaitingMetadata)
                assertFalse(shown.confirmedMusic)
                assertFalse(BoardAction.Seek in shown.actions)
                assertFalse(BoardAction.Favorite in shown.actions)
                seen += shown.key!!
                seen.forEach { assertItemActionsBlocked(board, it) }
            }
            assertTrue(song.sent.isEmpty())
        }

        fun assertRecovered(track: MediaMetadata) {
            for ((board, old) in keys) {
                val shown = board.state.value
                assertTrack(shown, track)
                assertFalse(shown.awaitingMetadata)
                assertTrue(shown.confirmedMusic)
                assertTrue(BoardAction.Seek in shown.actions)
                assertTrue(BoardAction.Favorite in shown.actions)
                old.forEach { assertItemActionsBlocked(board, it) }
                val fresh = shown.key!!
                assertTrue(board.send(fresh, BoardAction.Seek, 200))
                assertTrue(board.send(fresh, BoardAction.Favorite))
            }
            assertEquals(listOf("seek:200", favorite, "seek:200", favorite), song.sent)
            assertEquals(1, song.metadataReads)
            assertEquals(1, song.stateReads)
        }
    }

    @Test fun twoQueueChangesBlockIntermediateTrackThroughDuplicatesProgressAndAlbumCorrection() = runTest {
        val boards = MusicBoards(backgroundScope, playback(queueId = 41))
        val callback = boards.callback
        callback.onPlaybackStateChanged(playback(queueId = 7))
        boards.assertPending(metadata())
        callback.onPlaybackStateChanged(playback(queueId = 26))
        boards.assertPending(metadata())

        val trackB = MediaMetadata.Builder(metadata("456"))
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "Original").build()
        callback.onMetadataChanged(trackB)
        boards.assertPending(trackB)
        callback.onPlaybackStateChanged(playback(queueId = 26))
        boards.assertPending(trackB)
        callback.onPlaybackStateChanged(playback(queueId = 26, position = 350))
        boards.assertPending(trackB)
        callback.onMetadataChanged(MediaMetadata.Builder(trackB).build())
        boards.assertPending(trackB)
        val corrected = MediaMetadata.Builder(trackB)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "Corrected").build()
        callback.onMetadataChanged(corrected)
        boards.assertPending(corrected)
        callback.onMetadataChanged(metadata("789"))
        boards.assertRecovered(metadata("789"))
    }

    @Test fun threeQueueChangesRequireThreeDistinctTrackNotifications() = runTest {
        val boards = MusicBoards(backgroundScope, playback(queueId = 41))
        for (queue in listOf(7L, 26L, 12L)) {
            boards.callback.onPlaybackStateChanged(playback(queueId = queue))
            boards.assertPending(metadata())
        }
        for (id in listOf("456", "789")) {
            boards.callback.onMetadataChanged(metadata(id))
            boards.assertPending(metadata(id))
        }
        boards.callback.onMetadataChanged(metadata("321"))
        boards.assertRecovered(metadata("321"))
    }

    @Test fun skippingAndItsQueueChangeCountAsOneTransitionInABurst() = runTest {
        val boards = MusicBoards(backgroundScope, playback(queueId = 41))
        val callback = boards.callback
        callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_NEXT, queueId = 41))
        boards.assertSkipping()
        callback.onPlaybackStateChanged(playback(queueId = 7))
        boards.assertPending(metadata())
        callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_NEXT, queueId = 26))
        boards.assertSkipping()
        callback.onPlaybackStateChanged(playback(queueId = 26))
        boards.assertPending(metadata())
        callback.onMetadataChanged(metadata("456"))
        boards.assertPending(metadata("456"))
        callback.onMetadataChanged(metadata("789"))
        boards.assertRecovered(metadata("789"))
    }

    @Test fun previousAtMidSongNeedsBothReturnToStartAndSameIdMetadata() = runTest {
        val boards = MusicBoards(backgroundScope, playback(position = 30000))
        boards.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_PREVIOUS, position = 30000))
        boards.assertSkipping()
        boards.callback.onPlaybackStateChanged(playback(position = 0))
        boards.assertPending(metadata())
        boards.callback.onMetadataChanged(metadata())
        boards.assertRecovered(metadata())
    }

    @Test fun sameIdMetadataDuringPreviousWaitsForPlayingAtStart() = runTest {
        val boards = MusicBoards(backgroundScope, playback(position = 30000))
        boards.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_PREVIOUS, position = 30000))
        boards.assertSkipping()
        boards.callback.onMetadataChanged(metadata())
        boards.assertSkipping()
        boards.callback.onPlaybackStateChanged(playback(position = 0))
        boards.assertRecovered(metadata())
    }

    @Test fun previousWithoutMetadataStaysBlockedThroughReturnToStartTimeAndProgress() = runTest {
        val boards = MusicBoards(backgroundScope, playback(position = 30000))
        boards.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_PREVIOUS, position = 30000))
        boards.assertSkipping()
        boards.callback.onPlaybackStateChanged(playback(position = 0))
        boards.assertPending(metadata())
        ShadowSystemClock.advanceBy(Duration.ofMillis(2000))
        advanceTimeBy(2000)
        runCurrent()
        boards.assertPending(metadata())
        boards.callback.onPlaybackStateChanged(playback(position = 2000))
        boards.assertPending(metadata())
        boards.callback.onMetadataChanged(metadata("456"))
        boards.assertRecovered(metadata("456"))
    }

    @Test fun previousWithOnlyProgressAndSameIdDoesNotConfirmRestart() =
        checkUnconfirmedPrevious(position = 31000)

    @Test fun previousReturningToStartOnAnotherQueueRejectsOldMetadata() =
        checkUnconfirmedPrevious(nextQueue = 17)

    @Test fun previousReturningToStartWithoutKnownQueueCannotConfirmRestart() =
        checkUnconfirmedPrevious(queue = -1)

    @Test fun previousReturningToStartWithoutMediaIdCannotConfirmRestart() =
        checkUnconfirmedPrevious(track = trackWithoutId("Title", "Artist"))

    private fun checkUnconfirmedPrevious(
        queue: Long = 1,
        nextQueue: Long = queue,
        position: Long = 0,
        track: MediaMetadata = metadata(),
    ) = runTest {
        val boards = MusicBoards(backgroundScope, playback(queueId = queue, position = 30000), track)
        boards.callback.onPlaybackStateChanged(
            playback(PlaybackState.STATE_SKIPPING_TO_PREVIOUS, queueId = queue, position = 30000),
        )
        boards.assertSkipping()
        boards.callback.onPlaybackStateChanged(playback(queueId = nextQueue, position = position))
        boards.assertPending(track)
        boards.callback.onMetadataChanged(MediaMetadata.Builder(track).build())
        boards.assertPending(track)
        val next = MediaMetadata.Builder(metadata("456")).putString(MediaMetadata.METADATA_KEY_TITLE, "Next").build()
        boards.callback.onMetadataChanged(next)
        boards.assertRecovered(next)
    }

    private fun trackWithoutId(title: String, artist: String? = null) = MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, title)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
        .putLong(MediaMetadata.METADATA_KEY_DURATION, 120000L)
        .build()

    @Test fun sameTitleWithoutIdOrArtistWaitsForAnIdentifiableNewTrack() = runTest {
        val first = trackWithoutId("Title")
        val boards = MusicBoards(backgroundScope, playback(queueId = 41), first)
        boards.callback.onPlaybackStateChanged(playback(queueId = 7))
        boards.assertPending(first)
        boards.callback.onMetadataChanged(trackWithoutId("Title"))
        boards.assertPending(first)
        ShadowSystemClock.advanceBy(Duration.ofMillis(2000))
        advanceTimeBy(2000)
        runCurrent()
        boards.assertPending(first)
        boards.callback.onPlaybackStateChanged(playback(queueId = 7, position = 2000))
        boards.assertPending(first)
        val next = trackWithoutId("Next")
        boards.callback.onMetadataChanged(next)
        boards.assertRecovered(next)
    }

    @Test fun differentKnownArtistsDistinguishSameTitleTracksWithoutIds() = runTest {
        val first = trackWithoutId("Title", "First Artist")
        val boards = MusicBoards(backgroundScope, playback(queueId = 41), first)
        boards.callback.onPlaybackStateChanged(playback(queueId = 7))
        boards.assertPending(first)
        val next = trackWithoutId("Title", "Second Artist")
        boards.callback.onMetadataChanged(next)
        boards.assertRecovered(next)
    }

    @Test fun pausedPreviousOnSplitNeedsBothReturnToStartAndSameIdMetadata() = runTest {
        val actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO
        val song = add(apple, playback(PlaybackState.STATE_PAUSED, actions, position = 30000))
        MediaWatcher.start(app)
        val board = MediaWatcher.boardPlayback(backgroundScope, apple)
        fun assertPausedAt(position: Long): BoardPlaybackKey {
            val shown = board.state.value
            val now = shown.nowPlaying!!
            assertFalse(now.playing)
            assertEquals(position, now.positionMs)
            assertEquals("123", now.lyricsIdentity.appleMusicId)
            assertTrue(BoardAction.Play in shown.actions)
            return shown.key!!
        }

        val initial = assertPausedAt(30000)
        val ready = setOf(BoardAction.Play, BoardAction.Previous, BoardAction.Seek, BoardAction.Favorite)
        assertEquals(ready, board.state.value.actions)
        assertTrue(board.send(initial, BoardAction.Previous))
        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_SKIPPING_TO_PREVIOUS, actions, position = 30000))
        assertNull(board.state.value.key)
        assertTrue(board.state.value.actions.isEmpty())
        assertItemActionsBlocked(board, initial)

        song.callback.onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED, actions, position = 0))
        val pending = assertPausedAt(0)
        assertEquals(setOf(BoardAction.Play, BoardAction.Previous), board.state.value.actions)
        assertItemActionsBlocked(board, pending)
        assertEquals(listOf("previous"), song.sent)

        song.callback.onMetadataChanged(metadata())
        val fresh = assertPausedAt(0)
        assertEquals(ready, board.state.value.actions)
        assertItemActionsBlocked(board, initial)
        assertItemActionsBlocked(board, pending)
        assertTrue(board.send(fresh, BoardAction.Seek, 200))
        assertTrue(board.send(fresh, BoardAction.Favorite))
        assertEquals(listOf("previous", "seek:200", favorite), song.sent)
    }

    private fun TestScope.boardsAfterMissingArtist(): MusicBoards {
        val first = trackWithoutId("Title", "First Artist")
        val boards = MusicBoards(backgroundScope, playback(), first)
        boards.callback.onPlaybackStateChanged(playback(queueId = 2))
        boards.assertPending(first)
        val missing = trackWithoutId("Title")
        boards.callback.onMetadataChanged(missing)
        boards.assertPending(missing)
        return boards
    }

    @Test fun differentArtistAfterMissingArtistConfirmsSameTitleWithoutIds() = runTest {
        val boards = boardsAfterMissingArtist()
        val next = trackWithoutId("Title", "Second Artist")
        boards.callback.onMetadataChanged(next)
        boards.assertRecovered(next)
    }

    @Test fun returningArtistAfterMissingArtistCannotConfirmSameTitleWithoutIds() = runTest {
        val boards = boardsAfterMissingArtist()
        val first = trackWithoutId("Title", "First Artist")
        boards.callback.onMetadataChanged(first)
        boards.assertPending(first)
    }

    @Test fun artistCorrectionWithSameKnownIdCannotConfirmQueueChange() = runTest {
        val boards = MusicBoards(backgroundScope, playback())
        boards.callback.onPlaybackStateChanged(playback(queueId = 2))
        boards.assertPending(metadata())
        val corrected = MediaMetadata.Builder(metadata())
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "Corrected Artist").build()
        boards.callback.onMetadataChanged(corrected)
        boards.assertPending(corrected)
    }
}
