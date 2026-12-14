package com.gt8d.launcher.ui.panel

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.AppCatalogSource
import com.gt8d.launcher.apps.AppCatalogState
import com.gt8d.launcher.apps.HiddenApps
import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.config.PanelView
import com.gt8d.launcher.media.*
import com.gt8d.launcher.media.MediaWatcherTest.ControllerShadow
import com.gt8d.launcher.media.MediaWatcherTest.TransportShadow
import com.gt8d.launcher.media.lyrics.LyricsIdentity
import com.gt8d.launcher.media.lyrics.LyricsResult
import com.gt8d.launcher.media.lyrics.LyricsState
import com.gt8d.launcher.media.lyrics.lyricsKey
import com.gt8d.launcher.ui.apps.AppListEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1280dp-h1000dp", shadows = [ControllerShadow::class, TransportShadow::class])
class BoardPanelBindingTest : BoardComposeTest() {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val config = Defaults.build(emptySet()).copy(
        appListPkgs = emptyList(), boardEnabled = true, panelView = PanelView.Sets,
    )
    private var session: MediaSession? = null
    private var observer: ObserverHandle? = null

    private fun prepare() {
        // PanelActivityTest と同じく、Robolectric での状態変更をメインスレッドに通知する。
        val handler = Handler(Looper.getMainLooper())
        observer = Snapshot.registerGlobalWriteObserver {
            handler.post { Snapshot.sendApplyNotifications() }
        }
        AppGraph.init(app)
        AppGraph.appCatalogStateForTest = AppCatalogState(app, AppGraph.catalog, UnconfinedTestDispatcher())
    }

    private fun useEntries(entries: List<AppListEntry>, load: suspend (String) -> ImageBitmap? = { null }) {
        AppGraph.appCatalogStateForTest?.close()
        val source = object : AppCatalogSource {
            override suspend fun entries() = entries
            override suspend fun settings(entries: List<AppListEntry>): ComponentName? = null
            override suspend fun info(pkg: String, installed: Set<String>) =
                AppInfo(pkg, pkg, load(pkg), pkg in installed)
        }
        AppGraph.appCatalogStateForTest = AppCatalogState(source, UnconfinedTestDispatcher())
    }

    @After fun close() {
        observer?.dispose()
        MediaWatcher.stop()
        session?.release()
        AppGraph.appCatalogStateForTest?.close()
        AppGraph.appCatalogStateForTest = null
    }

    @Test fun savesInTapOrderIgnoresDuplicatesAndRecoversLastSuccessAfterFailure() = runTest {
        val gate = CompletableDeferred<Unit>()
        val writes = mutableListOf<BoardTab>()
        var fail = true
        val tabs = BoardTabSelection(BoardTab.Board, this) {
            writes += it
            if (it == BoardTab.Apps) gate.await()
            if (it == BoardTab.Sets && fail) throw IOException()
        }
        tabs.select(BoardTab.Board)
        assertTrue(writes.isEmpty())
        tabs.select(BoardTab.Apps)
        tabs.select(BoardTab.Sets)
        tabs.select(BoardTab.Sets)
        tabs.restore(BoardTab.Apps)
        assertEquals(BoardTab.Sets, tabs.selected)
        assertEquals(listOf(BoardTab.Apps), writes)
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf(BoardTab.Apps, BoardTab.Sets), writes)
        assertEquals(BoardTab.Apps, tabs.selected)
        fail = false
        tabs.select(BoardTab.Sets)
        assertEquals(BoardTab.Sets, tabs.selected)
        assertEquals(listOf(BoardTab.Apps, BoardTab.Sets, BoardTab.Sets), writes)
        tabs.restore(BoardTab.Apps)
        assertEquals(BoardTab.Sets, tabs.selected)
        tabs.restore(BoardTab.Sets)
        tabs.restore(BoardTab.Board)
        assertEquals(BoardTab.Board, tabs.selected)
        assertEquals(3, writes.size)
    }

    @Test fun onlySplitPanelWithSwitchEnabledUsesBoard() {
        prepare()
        var panel by mutableStateOf(false)
        var split by mutableStateOf(false)
        var wide by mutableStateOf(true)
        var enabled by mutableStateOf(true)
        host {
            PanelScreen(split, homeWide = wide, homeConfig = config.copy(boardEnabled = enabled),
                fromPanelActivity = panel, onLaunchApp = {})
        }
        node("home_player").assertIsDisplayed()
        node("board_tabs").assertDoesNotExist()
        fun change(update: () -> Unit) = rule.runOnIdle {
            update()
            Snapshot.sendApplyNotifications()
        }
        change { wide = false }
        fun legacy() {
            node("panel_view_sets").assertIsSelected()
            node("board_tabs").assertDoesNotExist()
            assertObservers(0)
        }
        legacy()
        change { split = true }
        legacy()
        change { panel = true; enabled = false }
        legacy()
        change { enabled = true }
        node("board_tab_board").assertIsSelected()
        node("panel_view_segment").assertDoesNotExist()
        assertObservers(1)
        change { split = false }
        legacy()
    }

    @Test fun savesOnlyBoardTabAndRestoresItOnReentry() {
        prepare()
        useEntries(listOf(AppListEntry("extra", "Main", "未登録")))
        val original = runBlocking { AppGraph.config.config.first() }
        var shown by mutableStateOf(true)
        try {
            runBlocking { AppGraph.config.update { config } }
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == config }
            host {
                if (shown) PanelScreen(true, fromPanelActivity = true, onLaunchApp = {})
            }
            node("board_tab_apps").performClick()
            val saved = config.copy(boardTab = BoardTab.Apps)
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == saved }
            rule.runOnIdle { shown = false }
            node("board_tabs").assertDoesNotExist()
            rule.runOnIdle { shown = true }
            node("board_tab_apps").assertIsSelected()
            node("board_app_extra/Main").assertIsDisplayed().assertHasClickAction()
            node("icon_add").assertDoesNotExist()
            assertEquals(saved, runBlocking { AppGraph.config.config.first() })
        } finally {
            rule.runOnIdle { shown = false }
            rule.waitForIdle()
            runBlocking { AppGraph.config.update { original } }
        }
    }

    @Test fun firstAppsFrameLaunchesExactComponentsWhileIconsArePendingAndSkipsExcludedEntries() {
        prepare()
        val blocked = CompletableDeferred<Unit>()
        val requested = mutableListOf<String>()
        val excluded = HiddenApps.packages + setOf(app.packageName, OwnPackages.PANEL_HOST)
        val main = AppListEntry("extra", "Main", "A")
        val other = main.copy(cls = "Other", label = "B")
        val pinned = AppListEntry("pinned", "Start", "Z")
        // このクラスの Robolectric 設定では ImageBitmap(8, 8) の生成が失敗する。
        val icon = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).asImageBitmap()
        useEntries(listOf(other, main, main, pinned) + excluded.map { AppListEntry(it, "Hidden", "X") }) { pkg ->
            requested += pkg
            blocked.await()
            icon
        }
        val launches = mutableListOf<ComponentName>()
        val initial = config.copy(boardTab = BoardTab.Apps, panelApps = listOf("pinned"))
        host {
            PanelScreen(true, fromPanelActivity = true, homeConfig = initial,
                onLaunchComponent = { launches += it }, onLaunchApp = { fail("package launch: $it") })
        }
        node("board_tab_apps").assertIsSelected()
        node("board_app_pinned/Start").assertIsDisplayed().performClick()
        node("board_app_extra/Main").assertIsDisplayed().performClick()
        node("board_app_extra/Other").assertIsDisplayed().performClick()
        assertTrue(bounds("board_app_pinned/Start").right <= bounds("board_app_extra/Main").left)
        assertTrue(bounds("board_app_extra/Main").right <= bounds("board_app_extra/Other").left)
        assertEquals(listOf(ComponentName("pinned", "Start"), ComponentName("extra", "Main"),
            ComponentName("extra", "Other")), launches)
        excluded.forEach { node("board_app_$it/Hidden").assertDoesNotExist() }
        assertTrue(requested.none { it in excluded })
        assertEquals(1, requested.count { it == "extra" })
        assertEquals(1, requested.count { it == "pinned" })
        fun image() = rule.onNodeWithTag("board_icon_extra/Other", useUnmergedTree = true)
        image().assertDoesNotExist()
        rule.runOnIdle { blocked.complete(Unit) }
        rule.waitUntil(5000L) { AppGraph.appCatalogState.snapshot.value.info(other.pkg).icon === icon }
        Snapshot.sendApplyNotifications()
        rule.waitUntil(5000L) { image().isDisplayed() }
        image().assertIsDisplayed().assertWidthIsEqualTo(58.dp).assertHeightIsEqualTo(58.dp)
        node("board_app_extra/Other").assertTextEquals("B")
    }

    @Test fun otherTabsDoNotRequestAllIconsAndDockListHasIndependentScroll() {
        prepare()
        val entries = (1..100).map { AppListEntry("extra$it", "Main", "App ${1000 + it}") }
        val requested = mutableSetOf<String>()
        useEntries(entries) { requested += it; null }
        var tab by mutableStateOf(BoardTab.Board)
        host {
            Box(Modifier.size(491.dp, 641.dp)) {
                PanelScreen(true, fromPanelActivity = true, homeConfig = config.copy(boardTab = tab),
                    onLaunchApp = {})
            }
        }
        node("board_tab_board").assertIsSelected()
        assertTrue(entries.none { it.pkg in requested })
        rule.runOnIdle { tab = BoardTab.Sets }
        node("board_tab_sets").assertIsSelected()
        assertTrue(entries.none { it.pkg in requested })
        rule.runOnIdle { tab = BoardTab.Apps }
        node("board_app_extra1/Main").assertIsDisplayed()
        assertTrue(entries.all { it.pkg in requested })
        node("board_apps_grid").performScrollToIndex(99)
        node("board_app_extra100/Main").assertIsDisplayed()
        node("dock_applist").performScrollTo().performClick()
        node("board_apps_grid").assertDoesNotExist()
        node("applist_all").assertIsDisplayed().performClick()
        node("applist_extra1").assertIsDisplayed()
        node("applist_close").performClick()
        node("board_tab_apps").assertIsSelected()
        node("board_app_extra100/Main").assertIsDisplayed()
        node("board_app_extra1/Main").assertDoesNotExist()
    }

    private fun assertObservers(expected: Int) {
        rule.runOnIdle {
            val cache = MediaWatcher::class.java.getDeclaredField("cache").apply { isAccessible = true }
                .get(MediaWatcher)
            val observers = cache.javaClass.getDeclaredField("boardObservers").apply { isAccessible = true }
                .get(cache) as Set<*>
            assertEquals(expected, observers.size)
        }
    }

    private fun playback(status: Int, position: Long = 0L) = PlaybackState.Builder()
        .setState(status, position, 1f, 1000L)
        .setActions(PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_SKIP_TO_NEXT)
        .build()

    private fun metadata(id: String, type: Long = 1) = MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, "曲名")
        .putString(MediaMetadata.METADATA_KEY_ARTIST, "歌手")
        .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, id)
        .putLong("com.apple.android.music.playback.metadata.MEDIA_ITEM_TYPE", type)
        .putLong(MediaMetadata.METADATA_KEY_DURATION, 120000L)
        .build()

    private fun startSong(): ControllerShadow {
        val song = MediaSession(app, "song")
        session = song
        val remote = Shadow.extract<ControllerShadow>(song.controller)
        remote.pkg = Defaults.PKG_APPLE_MUSIC
        remote.metadataValue = metadata("123")
        remote.state = playback(PlaybackState.STATE_PLAYING)
        Shadows.shadowOf(app.getSystemService(MediaSessionManager::class.java)).addController(song.controller)
        MediaWatcher.start(app)
        return remote
    }

    @Test fun lifecycleListAndTabsReleasePlaybackAndStopPositionUpdates() {
        prepare()
        val remote = startSong()
        val owner = PanelTestLifecycle().apply { resume() }
        var reads = 0
        var settings = 0
        host {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                PanelScreen(true, homeConfig = config, fromPanelActivity = true,
                    elapsedRealtime = { reads++; 2000L }, onOpenSettings = { settings++ }, onLaunchApp = {})
            }
        }
        fun hidden() {
            assertObservers(0)
            val before = reads
            rule.mainClock.advanceTimeBy(1500L)
            rule.runOnIdle { assertEquals(before, reads) }
        }
        node("board_music").assertIsDisplayed()
        assertObservers(1)
        val initial = reads
        rule.mainClock.advanceTimeBy(1000L)
        rule.runOnIdle { assertTrue(reads > initial); owner.stop() }
        hidden()
        rule.runOnIdle { owner.resume() }
        node("board_music").assertIsDisplayed()
        assertObservers(1)
        node("dock_applist").performScrollTo().performClick()
        node("applist_close").assertIsDisplayed()
        hidden()
        node("applist_close").performClick()
        assertObservers(1)
        node("dock_applist").performScrollTo().performTouchInput { longClick() }
        assertEquals(1, settings)
        node("board_tab_apps").performClick()
        hidden()
        rule.runOnIdle { remote.callbacks.single().onMetadataChanged(metadata("456", 2)) }
        node("board_tab_apps").assertIsSelected()
        node("music_board").assertDoesNotExist()
        node("board_tab_sets").performClick()
        hidden()
        node("board_tab_board").performClick()
        node("board_video").assertIsDisplayed()
        assertObservers(1)
    }

    @Test fun bindingWaitKeepsExpansionUntilVideoIsActuallyDisplayed() {
        prepare()
        val remote = startSong()
        val owner = PanelTestLifecycle().apply { resume() }
        host {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                PanelScreen(true, homeConfig = config, fromPanelActivity = true, onLaunchApp = {})
            }
        }
        node("board_expand").performClick()
        rule.runOnIdle { owner.stop() }
        assertObservers(0)
        node("music_board").assertDoesNotExist()
        rule.runOnIdle { owner.resume() }
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("dock_applist").performScrollTo().performClick()
        assertObservers(0)
        rule.runOnIdle { remote.callbacks.single().onMetadataChanged(metadata("456", 2)) }
        node("applist_close").performClick()
        node("board_video").assertIsDisplayed()
        node("board_expand").assertDoesNotExist()
        rule.runOnIdle { remote.callbacks.single().onMetadataChanged(metadata("123")) }
        node("board_expand").assertContentDescriptionEquals("音楽を拡大")
        node("board_date").assertIsDisplayed()
        assertObservers(1)
    }

    private fun dragToEnd() = node("board_seek").performTouchInput {
        down(center)
        moveTo(Offset(width - 1f, centerY))
    }

    @Test fun positionAndLateArtworkEachKeepTheActiveSeekGesture() {
        prepare()
        val remote = startSong()
        val sent = Shadow.extract<TransportShadow>(remote.controls).actions
        host {
            PanelScreen(true, homeConfig = config, fromPanelActivity = true,
                elapsedRealtime = { 1000L }, onLaunchApp = {})
        }
        node("board_expand").performClick()
        dragToEnd()
        rule.runOnIdle {
            remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PLAYING, 30000L))
        }
        rule.runOnIdle { assertTrue(sent.isEmpty()) }
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf("seek:120000"), sent) }
        rule.onNodeWithText("0:30").assertIsDisplayed()

        dragToEnd()
        rule.runOnIdle {
            remote.callbacks.single().onMetadataChanged(MediaMetadata.Builder(metadata("123"))
                .putBitmap(MediaMetadata.METADATA_KEY_ART, Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)).build())
        }
        node("board_art").assertIsDisplayed()
        node("board_date").assertDoesNotExist()
        assertEquals(listOf("seek:120000"), sent)
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf("seek:120000", "seek:120000"), sent) }
    }

    @Test fun bufferingCancelsDragAndKeepsExpansionOnSameOrDifferentSongRecovery() {
        prepare()
        val remote = startSong()
        val sent = Shadow.extract<TransportShadow>(remote.controls).actions
        host { PanelScreen(true, homeConfig = config, fromPanelActivity = true, onLaunchApp = {}) }
        node("board_expand").performClick()
        dragToEnd()
        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_BUFFERING)) }
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_seek").assertDoesNotExist()
        node("board_next").assertDoesNotExist()
        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PLAYING)) }
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_seek").performTouchInput { up() }
        rule.runOnIdle { assertTrue(sent.isEmpty()) }
        node("board_next").performClick()
        assertEquals(listOf("next"), sent)

        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_BUFFERING)) }
        node("board_seek").assertDoesNotExist()
        rule.runOnIdle {
            remote.callbacks.single().onMetadataChanged(metadata("456"))
            remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PLAYING))
        }
        node("board_date").assertDoesNotExist()
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_seek").assertIsDisplayed()
    }

    @Test fun expansionSurvivesSameTitleItemChangeButGesturesRequireOriginalSendKey() {
        prepare()
        val remote = startSong()
        val sent = Shadow.extract<TransportShadow>(remote.controls).actions
        host { PanelScreen(true, homeConfig = config, fromPanelActivity = true, onLaunchApp = {}) }
        node("board_prev").assertDoesNotExist()
        node("board_favorite").assertDoesNotExist()
        node("board_next").performClick()
        node("board_play").assertContentDescriptionEquals("一時停止").performClick()
        node("board_next").performTouchInput { down(center) }
        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED)) }
        node("board_play").assertContentDescriptionEquals("再生")
        node("board_next").performTouchInput { up() }
        assertEquals(listOf("next", "pause"), sent)
        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PLAYING)) }
        node("board_expand").performClick()
        rule.runOnIdle {
            remote.callbacks.single().onMetadataChanged(MediaMetadata.Builder(metadata("123"))
                .putBitmap(MediaMetadata.METADATA_KEY_ART, Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)).build())
        }
        node("board_art").assertIsDisplayed()
        node("board_date").assertDoesNotExist()
        dragToEnd()
        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PAUSED)) }
        node("board_date").assertDoesNotExist()
        node("board_seek").performTouchInput { up() }
        node("board_play").assertContentDescriptionEquals("再生").performClick()
        assertEquals(listOf("next", "pause", "play"), sent)
        rule.runOnIdle { remote.callbacks.single().onPlaybackStateChanged(playback(PlaybackState.STATE_PLAYING)) }
        dragToEnd()
        rule.runOnIdle { remote.callbacks.single().onMetadataChanged(metadata("456")) }
        node("board_date").assertDoesNotExist()
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_art").assertDoesNotExist()
        node("board_seek").performTouchInput { up() }
        assertEquals(listOf("next", "pause", "play"), sent)
        dragToEnd()
        node("board_seek").performTouchInput { up() }
        assertEquals(listOf("next", "pause", "play", "seek:120000"), sent)

        node("board_next").performTouchInput { down(center) }
        rule.runOnIdle { remote.callbacks.single().onMetadataChanged(metadata("789")) }
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_next").performTouchInput { up() }
        assertEquals(listOf("next", "pause", "play", "seek:120000"), sent)
        node("board_next").performTouchInput { click(center) }
        assertEquals(listOf("next", "pause", "play", "seek:120000", "next"), sent)
    }

    @Test fun unsupportedActionsHoldAndReRegistrationNeverUseAnotherKey() {
        val key = BoardPlaybackKey(Any(), Any())
        val song = NowPlaying("app", "曲", "歌手", null, 120000, true, true)
        val state = BoardPlaybackState(BoardKind.Music, song, key,
            setOf(BoardAction.Pause, BoardAction.Previous, BoardAction.Favorite, BoardAction.Seek))
        val sent = mutableListOf<Triple<BoardPlaybackKey, BoardAction, Long?>>()
        fun bind(value: BoardPlaybackState) = BoardPanelBinding(value) { token, action, ms ->
            sent += Triple(token, action, ms)
            false
        }
        val hold = bind(state.copy(key = null))
        assertFalse(hold.now!!.hasFavorite)
        assertEquals(BoardControls(false, false, false, false, false), hold.controls)
        MediaAction.entries.forEach(hold::onAction)
        hold.seek(key, 20L)
        val unsupported = bind(state.copy(actions = emptySet()))
        assertFalse(unsupported.now!!.hasFavorite)
        MediaAction.entries.forEach(unsupported::onAction)
        unsupported.seek(key, 20L)
        val active = bind(state)
        active.onAction(MediaAction.Play)
        active.onAction(MediaAction.Next)
        bind(state.copy(key = BoardPlaybackKey(key.session, key.item))).seek(key, 20L)
        assertTrue(sent.isEmpty())
        active.onAction(MediaAction.Prev)
        active.onAction(MediaAction.Favorite)
        active.seek(key, 500L)
        assertEquals(listOf(Triple(key, BoardAction.Previous, null), Triple(key, BoardAction.Favorite, null),
            Triple(key, BoardAction.Seek, 500L)), sent)
    }

    @Test fun lyricsMatchTheSourceRequestIncludingPackageAndTrackIdentity() {
        val song = NowPlaying("app", "曲", "歌手", null, 120000, true, true,
            metaTitle = "曲", lyricsIdentity = LyricsIdentity("123"))
        assertEquals(song.lyricsKey(), song.copy(playing = false, positionMs = 1000L).lyricsKey())
        assertNotEquals(song.lyricsKey(), song.copy(pkg = "other").lyricsKey())
        assertNotEquals(song.lyricsKey(), song.copy(lyricsIdentity = LyricsIdentity("456")).lyricsKey())
        assertNotEquals(song.lyricsKey(), song.copy(artist = "別の歌手").lyricsKey())
        assertNull(song.copy(metaTitle = null).lyricsKey())

        var source by mutableStateOf(song)
        var displayed by mutableStateOf(song)
        var fetched by mutableStateOf(LyricsResult(song.lyricsKey(), LyricsState.Plain("元の歌詞")))
        val lyrics by derivedStateOf { fetched.value }
        var result: LyricsState? = null
        host {
            val current = boardLyrics(displayed, source.lyricsKey(), fetched)
            SideEffect { result = current }
        }
        rule.runOnIdle {
            assertEquals(lyrics, result)
            displayed = song.copy(lyricsIdentity = LyricsIdentity("456"))
            Snapshot.sendApplyNotifications()
        }
        rule.runOnIdle {
            assertEquals(LyricsState.Off, result)
            source = displayed
            Snapshot.sendApplyNotifications()
        }
        rule.runOnIdle {
            assertEquals(LyricsState.Off, result)
            fetched = LyricsResult(source.lyricsKey(), LyricsState.Plain("次の歌詞"))
            Snapshot.sendApplyNotifications()
        }
        rule.runOnIdle { assertEquals(lyrics, result) }
    }
}
