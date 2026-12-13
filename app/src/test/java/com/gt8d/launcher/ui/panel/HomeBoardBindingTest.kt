package com.gt8d.launcher.ui.panel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.AppCatalogState
import com.gt8d.launcher.config.*
import com.gt8d.launcher.media.BoardKind
import com.gt8d.launcher.media.BoardPlaybackKey
import com.gt8d.launcher.media.BoardPlaybackState
import com.gt8d.launcher.media.MediaSessionCache
import com.gt8d.launcher.media.MediaWatcher
import com.gt8d.launcher.media.MediaWatcherTest.ControllerShadow
import com.gt8d.launcher.media.MediaWatcherTest.TransportShadow
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.media.lyrics.*
import com.gt8d.launcher.ui.home.HomeContent
import com.gt8d.launcher.ui.home.LocalLyricsDetailSemantics
import com.gt8d.launcher.ui.theme.LauncherTheme
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1280dp-h1000dp", shadows = [ControllerShadow::class, TransportShadow::class])
class HomeBoardBindingTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val config = Defaults.build(emptySet()).copy(
        appListPkgs = emptyList(), boardEnabled = true, panelView = PanelView.Sets,
    )
    private var session: MediaSession? = null

    private fun registerActivity(component: ComponentName) {
        shadowOf(app.packageManager).addOrUpdateActivity(ActivityInfo().apply {
            name = component.className
            packageName = component.packageName
        })
        shadowOf(app.packageManager).addIntentFilterForActivity(component,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
    }

    @get:Rule(order = 0) val register = object : ExternalResource() {
        private lateinit var observer: ObserverHandle

        override fun before() {
            registerActivity(ComponentName(app, ComponentActivity::class.java))
            val handler = Handler(Looper.getMainLooper())
            observer = Snapshot.registerGlobalWriteObserver { handler.post { Snapshot.sendApplyNotifications() } }
            AppGraph.init(app)
            AppGraph.appCatalogStateForTest = AppCatalogState(app, AppGraph.catalog, UnconfinedTestDispatcher())
        }

        override fun after() {
            observer.dispose()
            MediaWatcher.stop()
            session?.release()
            AppGraph.appCatalogStateForTest?.close()
            AppGraph.appCatalogStateForTest = null
            // 終了処理でキューに入った歌詞通知を次のテストに持ち越さないよう、ここで処理する。
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun node(tag: String) = rule.onNodeWithTag(tag)
    private fun bounds(tag: String) = node(tag).fetchSemanticsNode().boundsInRoot
    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    private fun field(owner: Any, name: String): Any =
        checkNotNull(owner.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(owner))

    private fun observers(expected: Int) = rule.runOnIdle {
        val cache = field(MediaWatcher, "cache")
        assertEquals(expected, (field(cache, "boardObservers") as Set<*>).size)
    }

    private fun homePlayerOnly() {
        node("music_board").assertIsDisplayed()
        assertEquals(bounds("home_player"), bounds("music_board"))
        for (tag in listOf("board_tabs", "board_edit", "board_editor", "board_expand", "board_clock",
            "board_weather", "board_date", "board_rain_tile", "board_add_left", "board_add_right")) {
            node(tag).assertDoesNotExist()
        }
    }

    @Test fun switchReplacesOnlyWideHomePlayerAndKeepsSplitTabsSeparate() {
        var enabled by mutableStateOf(false)
        var width by mutableIntStateOf(1000)
        var split by mutableStateOf(false)
        val legacy = MutableStateFlow<NowPlaying?>(null)
        rule.setContent {
            LauncherTheme {
                Box(Modifier.width(width.dp)) {
                    HomeContent { wide ->
                        PanelScreen(split, homeWide = wide, fromPanelActivity = split,
                            homeConfig = config.copy(boardEnabled = enabled), nowPlaying = legacy,
                            onLaunchApp = {})
                    }
                }
            }
        }
        node("player_idle_app").assertIsDisplayed()
        node("home_player").assertWidthIsEqualTo(360.dp)
        node("music_board").assertDoesNotExist()
        assertEquals(1, legacy.subscriptionCount.value)
        observers(0)
        val regions = listOf("home_sets", "home_apps", "home_player", "dock").associateWith(::bounds)
        update { enabled = true }
        node("player_idle_app").assertDoesNotExist()
        homePlayerOnly()
        node("dock_home").assertDoesNotExist()
        regions.forEach { (tag, region) -> assertEquals(region, bounds(tag)) }
        assertEquals(0, legacy.subscriptionCount.value)
        observers(1)
        update { width = 516 }
        node("home_player").assertDoesNotExist()
        node("music_board").assertDoesNotExist()
        node("panel_view_sets").assertIsSelected()
        observers(0)
        update { split = true }
        node("board_tab_board").assertIsSelected()
        node("music_board").assertIsDisplayed()
        node("board_edit").assertIsDisplayed()
        node("dock_home").assertIsDisplayed()
        observers(1)
        update { enabled = false }
        node("board_tabs").assertDoesNotExist()
        node("panel_view_sets").assertIsSelected()
        observers(0)
    }

    @Test fun homeRestoresPlayerAndLeftSideAfterRecreationAndListWithoutChangingLayout() {
        val remote = startSong()
        val restore = StateRestorationTester(rule)
        val home = config.copy(boardLayout = BoardLayout(right = BoardWidget.Empty))
        var shown by mutableStateOf(true)
        val original = runBlocking { AppGraph.config.config.first() }
        try {
            runBlocking { AppGraph.config.update { home } }
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == home }
            restore.setContent {
                LauncherTheme { if (shown) PanelScreen(false, homeWide = true, onLaunchApp = {}) }
            }
            val regions = listOf("home_date", "home_sets", "home_apps", "home_player", "dock").associateWith(::bounds)
            fun restored(title: String) {
                homePlayerOnly()
                regions.forEach { (tag, region) -> assertEquals(region, bounds(tag)) }
                assertEquals(bounds("home_player"), bounds("board_music"))
                node("board_title").assertTextEquals(title).assertIsDisplayed()
                node("player_lyrics_toggle").assertIsDisplayed()
                observers(1)
                assertEquals(home, runBlocking { AppGraph.config.config.first() })
            }
            restored("曲123")
            restore.emulateSavedInstanceStateRestore()
            restored("曲123")
            node("dock_applist").performScrollTo().performClick()
            node("applist_close").assertIsDisplayed()
            node("music_board").assertDoesNotExist()
            observers(0)
            update { remote.callbacks.single().onMetadataChanged(metadata("456")) }
            node("applist_close").performClick()
            restored("曲456")
        } finally {
            update { shown = false }
            rule.waitForIdle()
            runBlocking { AppGraph.config.update { original } }
        }
    }

    @Test fun splitRightSlotDraftSurvivesRecreationButCancelBackAndSetChangesDiscardIt() {
        val restore = StateRestorationTester(rule)
        var split by mutableStateOf(config.copy(boardLayout = BoardLayout(right = BoardWidget.Empty)))
        lateinit var dispatcher: OnBackPressedDispatcher
        val originalIndex = AppGraph.runner.currentIndex
        val original = runBlocking { AppGraph.config.config.first() }
        try {
            AppGraph.runner.followIndex(1)
            restore.setContent {
                dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
                LauncherTheme { PanelScreen(true, fromPanelActivity = true, homeConfig = split, onLaunchApp = {}) }
            }
            val board = bounds("music_board")
            node("board_add_right").performScrollTo().performClick()
            node("board_slot_right").assertIsSelected().assertTextContains("空き")
            node("board_pick_rain").performClick()
            node("music_board").assertDoesNotExist()
            node("board_tabs").assertDoesNotExist()
            node("dock").assertDoesNotExist()
            val editor = bounds("board_editor")
            assertTrue(editor.width > board.width && editor.height > board.height)
            restore.emulateSavedInstanceStateRestore()
            node("board_slot_right").assertIsSelected().assertTextContains("降雨予報")
            observers(1)
            rule.onNodeWithText("取消").performClick()
            node("board_add_right").assertIsDisplayed()
            node("dock_applist").performScrollTo().performClick()
            node("applist_close").assertIsDisplayed()
            observers(0)
            node("applist_close").performClick()
            node("board_add_right").assertIsDisplayed()
            observers(1)
            node("board_edit").performClick()
            node("board_slot_left").assertIsSelected()
            node("board_pick_empty").performClick()
            update { dispatcher.onBackPressed() }
            node("board_weather").assertIsDisplayed()
            node("board_edit").performClick()
            node("board_pick_rain").performClick()
            update { AppGraph.runner.followIndex(2) }
            node("board_editor").assertDoesNotExist()
            node("board_edit").performClick()
            node("board_slot_left").assertTextContains("天気")
            update { split = split.copy(screenSets = split.screenSets.map { it.copy(id = "new-${it.id}") }) }
            node("board_editor").assertDoesNotExist()
            assertEquals(original, runBlocking { AppGraph.config.config.first() })
        } finally {
            AppGraph.runner.followIndex(originalIndex)
        }
    }

    @Test fun doneMergesOnlyLayoutIntoLatestConfigAndSplitUsesItAfterReenabling() {
        registerActivity(ComponentName(Defaults.PKG_MAPS, "${Defaults.PKG_MAPS}.Main"))
        val original = runBlocking { AppGraph.config.config.first() }
        val initial = config.copy(panelView = PanelView.Apps)
        var shown by mutableStateOf(true)
        var split by mutableStateOf(true)
        var snapshot by mutableStateOf<LauncherConfig?>(initial)
        fun awaitConfigAndUi(expected: LauncherConfig, tag: String) {
            rule.waitUntil(5000L) {
                AppGraph.latestConfig.value == expected && rule.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
            }
            node(tag).assertIsDisplayed()
        }
        try {
            runBlocking { AppGraph.config.update { initial } }
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == initial }
            rule.setContent {
                LauncherTheme {
                    if (shown) PanelScreen(split, homeWide = !split, fromPanelActivity = split,
                        homeConfig = snapshot, onLaunchApp = {})
                }
            }
            node("board_edit").performClick()
            node("board_slot_right").performClick()
            node("board_pick_rain").performClick()
            assertEquals(initial, runBlocking { AppGraph.config.config.first() })
            // 分割に渡した設定が古いままでも、編集中に別画面から保存された変更を保持する。
            val latest = config.copy(boardTab = BoardTab.Apps, panelApps = listOf(Defaults.PKG_MAPS))
            runBlocking { AppGraph.config.update { latest } }
            assertEquals(latest, runBlocking { AppGraph.config.config.first() })
            rule.onNodeWithText("完了").performClick()
            val saved = latest.copy(boardLayout = BoardLayout(right = BoardWidget.Rain))
            awaitConfigAndUi(saved, "board_edit")
            node("board_editor").assertDoesNotExist()
            assertEquals(saved, runBlocking { AppGraph.config.config.first() })
            update {
                split = false
                snapshot = null
            }
            homePlayerOnly()
            assertEquals(saved, runBlocking { AppGraph.config.config.first() })
            runBlocking { AppGraph.config.update { it.copy(boardEnabled = false) } }
            awaitConfigAndUi(saved.copy(boardEnabled = false), "player_idle_app")
            node("music_board").assertDoesNotExist()
            observers(0)
            runBlocking { AppGraph.config.update { it.copy(boardEnabled = true) } }
            awaitConfigAndUi(saved, "music_board")
            homePlayerOnly()
            node("player_idle_app").assertDoesNotExist()
            observers(1)
            assertEquals(saved, runBlocking { AppGraph.config.config.first() })
            update { split = true }
            node("board_tab_apps").assertIsSelected()
            observers(0)
            node("board_tab_board").performClick()
            node("board_rain_tile").assertIsDisplayed()
            node("board_edit").assertIsDisplayed()
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == saved.copy(boardTab = BoardTab.Board) }
        } finally {
            update { shown = false }
            rule.waitForIdle()
            runBlocking { AppGraph.config.update { original } }
        }
    }

    private fun metadata(id: String) = MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, id)
        .putString(MediaMetadata.METADATA_KEY_TITLE, "曲$id")
        .putString(MediaMetadata.METADATA_KEY_ARTIST, "歌手")
        .putLong("com.apple.android.music.playback.metadata.MEDIA_ITEM_TYPE", 1L)
        .putLong(MediaMetadata.METADATA_KEY_DURATION, 120000L)
        .build()

    private fun startSong(): ControllerShadow {
        val song = MediaSession(app, "song")
        session = song
        val remote = Shadow.extract<ControllerShadow>(song.controller)
        remote.pkg = Defaults.PKG_APPLE_MUSIC
        remote.metadataValue = metadata("123")
        remote.state = PlaybackState.Builder()
            .setState(PlaybackState.STATE_PLAYING, 0L, 1f, 1000L)
            .setActions(PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SEEK_TO)
            .build()
        shadowOf(app.getSystemService(MediaSessionManager::class.java)).addController(song.controller)
        MediaWatcher.start(app)
        return remote
    }

    @Test fun visibleHomeSharesWeatherAndStopsPositionLyricsAndPlaybackWhenHidden() {
        val remote = startSong()
        val owner = PanelTestLifecycle().apply { resume() }
        val legacy = MutableStateFlow<NowPlaying?>(null)
        val home = config.copy(lyricsEnabled = true)
        var shown by mutableStateOf(true)
        var clocks = 0
        var reads = 0
        var elapsed = 1000L
        val observe: () -> Unit = { clocks++ }
        val time = { reads++; elapsed }
        rule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalClockCompositionObserver provides observe) {
                LauncherTheme {
                    if (shown) PanelScreen(false, homeWide = true, homeConfig = home,
                        nowPlaying = legacy, elapsedRealtime = time, onLaunchApp = {})
                }
            }
        }
        homePlayerOnly()
        node("player_lyrics_toggle").assertIsOn()
        fun count(source: Any, name: String) =
            (field(source, name) as MutableStateFlow<*>).subscriptionCount.value
        // 歌詞リポジトリ自身の購読を除き、表示中の歌詞照合だけが一つ増減する。
        val visibleSources = count(MediaWatcher, "_nowPlaying")
        fun subscriptions(playback: Int, weather: Int, lyrics: Int) {
            observers(playback)
            assertEquals(0, legacy.subscriptionCount.value)
            assertEquals(visibleSources - 1 + lyrics, count(MediaWatcher, "_nowPlaying"))
            assertEquals(weather, count(AppGraph.weather, "latest"))
            assertEquals(lyrics, count(AppGraph.lyrics, "mutableState"))
            assertEquals(0, count(AppGraph.runner, "_panelPartner"))
        }
        fun stopped() {
            val before = reads
            rule.mainClock.advanceTimeBy(1500L)
            rule.runOnIdle { assertEquals(before, reads) }
        }
        subscriptions(1, 1, 1)
        val before = clocks
        val initial = reads
        assertTrue(before > 0)
        update { elapsed += 2000L }
        rule.mainClock.advanceTimeBy(1000L)
        rule.runOnIdle {
            assertTrue(reads > initial)
            assertEquals(before, clocks)
        }
        update { remote.callbacks.single().onMetadataChanged(metadata("456")) }
        homePlayerOnly()
        rule.onNodeWithText("曲456").assertIsDisplayed()
        subscriptions(1, 1, 1)
        update { owner.stop() }
        subscriptions(0, 0, 0)
        stopped()
        update { owner.resume() }
        homePlayerOnly()
        node("player_lyrics_toggle").assertIsOn()
        subscriptions(1, 1, 1)
        node("dock_applist").performScrollTo().performClick()
        node("applist_close").assertIsDisplayed()
        subscriptions(0, 0, 0)
        stopped()
        node("applist_close").performClick()
        homePlayerOnly()
        rule.onNodeWithText("曲456").assertIsDisplayed()
        subscriptions(1, 1, 1)
        update { shown = false }
        subscriptions(0, 0, 0)
        stopped()
    }

    @Test fun splitDraftKeepsPlaybackButStopsPositionLyricsAndWidgetsUntilCancel() {
        val remote = startSong()
        val split = config.copy(lyricsEnabled = true)
        var reads = 0
        rule.setContent {
            LauncherTheme {
                PanelScreen(true, fromPanelActivity = true, homeConfig = split,
                    elapsedRealtime = { reads++; 1000L }, onLaunchApp = {})
            }
        }
        node("board_music").assertIsDisplayed()
        val sources = (field(MediaWatcher, "_nowPlaying") as MutableStateFlow<*>).subscriptionCount
        val visibleSources = sources.value
        fun subscriptions(count: Int) {
            observers(1)
            assertEquals(visibleSources - 1 + count, sources.value)
            assertEquals(1, (field(AppGraph.runner, "_panelPartner") as MutableStateFlow<*>).subscriptionCount.value)
            assertEquals(count, (field(AppGraph.weather, "latest") as MutableStateFlow<*>).subscriptionCount.value)
            assertEquals(count, (field(AppGraph.lyrics, "mutableState") as MutableStateFlow<*>).subscriptionCount.value)
        }
        subscriptions(1)
        node("board_edit").performClick()
        node("board_pick_rain").performClick()
        update { remote.callbacks.single().onMetadataChanged(metadata("456")) }
        node("board_slot_left").assertIsSelected().assertTextContains("降雨予報")
        subscriptions(0)
        val before = reads
        assertTrue(before > 0)
        rule.mainClock.advanceTimeBy(1500L)
        rule.runOnIdle { assertEquals(before, reads) }
        rule.onNodeWithText("取消").performClick()
        rule.onNodeWithText("曲456").assertIsDisplayed()
        subscriptions(1)
        rule.mainClock.advanceTimeBy(1000L)
        rule.runOnIdle { assertTrue(reads > before) }
    }

    private val spotify = "com.spotify.music"

    private val partner by lazy {
        @Suppress("UNCHECKED_CAST")
        (field(AppGraph.runner, "_panelPartner") as MutableStateFlow<String?>)
    }

    private fun cacheLyrics(album: String, id: String, text: String?): MediaMetadata {
        // 非数値の ID は Apple Music ID にならない。歌詞のキャッシュキーはアルバムで分ける。
        val song = MediaMetadata.Builder(metadata(id))
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "$album-$id")
            .putString(MediaMetadata.METADATA_KEY_ALBUM, album)
            .build()
        val query = checkNotNull(LyricsQuery.of(
            song.getString(MediaMetadata.METADATA_KEY_TITLE),
            song.getString(MediaMetadata.METADATA_KEY_ARTIST),
            song.getString(MediaMetadata.METADATA_KEY_ALBUM),
            song.getLong(MediaMetadata.METADATA_KEY_DURATION),
        ))
        val request = LyricsRequest(query)
        val result = if (text == null) {
            AmllResult(LyricsState.Missing, AmllReason.NOT_FOUND, cacheable = true)
        } else {
            // 2秒から再生し、単語描画の毎フレーム更新がない2行目で表示内容を照合する。
            val lines = listOf(LyricLine(0L, "始まり", listOf(LyricWord(0L, 0))), LyricLine(1000L, text))
            AmllResult(LyricsState.Synced(lines), AmllReason.INDEX_TEXT,
                AmllTarget("raw-lyrics", "board-$id.ttml"), cacheable = true)
        }
        // Application が替わる場合に備え、初期化済みのリポジトリと今回の filesDir の両方に保存する。
        val dir = File(app.filesDir, "lyrics")
        val cache = field(AppGraph.lyrics, "cache") as LyricsCache
        val amll = field(AppGraph.lyrics, "amllCache") as AmllCache
        fun seed(lyrics: LyricsCache, words: AmllCache) {
            lyrics.put(query, result.state)
            words.put(request, null, result)
            assertEquals(result.state, lyrics.get(query))
            assertEquals(result, words.get(request, null))
        }
        seed(cache, amll)
        if (field(cache, "dir") != dir) {
            seed(LyricsCache(dir, System::currentTimeMillis), AmllCache(File(dir, "amll"), System::currentTimeMillis))
        }
        return song
    }

    private fun songState(playing: Boolean) = PlaybackState.Builder()
        .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
            2000L, if (playing) 1f else 0f, 1000L)
        .setActions(PlaybackState.ACTION_PLAY_PAUSE)
        .build()

    private fun ControllerShadow.setPlaying(playing: Boolean) {
        state = songState(playing)
        callbacks.single().onPlaybackStateChanged(state)
    }

    private fun withSplitSongs(
        lyricsEnabled: Boolean = false,
        partnerPkg: String = Defaults.PKG_APPLE_MUSIC,
        includeSpotify: Boolean = false,
        songMetadata: (String) -> MediaMetadata = ::metadata,
        verify: (ControllerShadow, ControllerShadow?) -> Unit,
    ) {
        val original = runBlocking { AppGraph.config.config.first() }
        val originalPartner = partner.value
        val split = config.copy(lyricsEnabled = lyricsEnabled, boardLayout = BoardLayout(left = BoardWidget.Empty))
        var shown by mutableStateOf(true)
        val manager = shadowOf(app.getSystemService(MediaSessionManager::class.java))
        fun registerSong(song: MediaSession, pkg: String, id: String, playing: Boolean): ControllerShadow {
            val remote = Shadow.extract<ControllerShadow>(song.controller)
            remote.pkg = pkg
            remote.metadataValue = songMetadata(id)
            remote.state = songState(playing)
            manager.addController(song.controller)
            return remote
        }
        val first = MediaSession(app, "A")
        session = first
        val second = if (includeSpotify) MediaSession(app, "B") else null
        try {
            val a = registerSong(first, Defaults.PKG_APPLE_MUSIC, "A", true)
            val b = second?.let { registerSong(it, spotify, "B", false) }
            partner.value = partnerPkg
            runBlocking { AppGraph.config.update { split } }
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == split }
            MediaWatcher.start(app)
            rule.setContent {
                CompositionLocalProvider(LocalLyricsDetailSemantics provides true) {
                    LauncherTheme {
                        if (shown) PanelScreen(true, fromPanelActivity = true, onLaunchApp = {})
                    }
                }
            }
            node("board_tab_board").assertIsSelected()
            verify(a, b)
        } finally {
            try {
                update { shown = false }
                rule.waitForIdle()
            } finally {
                MediaWatcher.stop()
                second?.release()
                partner.value = originalPartner
                runBlocking { AppGraph.config.update { original } }
                rule.waitUntil(5000L) { AppGraph.latestConfig.value == original }
            }
        }
    }

    private fun withCachedSongs(
        album: String,
        textA: String?,
        textB: String? = textA,
        partnerPkg: String = Defaults.PKG_APPLE_MUSIC,
        includeSpotify: Boolean = false,
        verify: (ControllerShadow, ControllerShadow?, MediaMetadata) -> Unit,
    ) {
        MediaWatcher.stop()
        val main = shadowOf(Looper.getMainLooper())
        main.idle()
        val songs = mapOf("A" to cacheLyrics(album, "A", textA), "B" to cacheLyrics(album, "B", textB))
        try {
            withSplitSongs(lyricsEnabled = true, partnerPkg = partnerPkg, includeSpotify = includeSpotify,
                songMetadata = { songs.getValue(it) }) { a, b ->
                verify(a, b, songs.getValue("B"))
            }
        } finally {
            // Compose ルールが Main を戻す前に、停止・設定復元でキューに入った通知を処理する。
            session?.release()
            session = null
            main.idle()
        }
    }

    private fun assertExpandedLyrics(title: String, text: String? = null) {
        node("board_title").assertTextEquals(title).assertIsDisplayed()
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        val missing = "歌詞なし。押すと歌詞表示をオフ"
        val expected = if (text == null) {
            hasTestTag("player_lyrics_toggle") and hasContentDescription(missing)
        } else {
            hasTestTag("player_lyrics_current") and hasText(text)
        }
        rule.waitUntil(5000L) { rule.onAllNodes(expected).fetchSemanticsNodes().size == 1 }
        node("board_title").assertTextEquals(title).assertIsDisplayed()
        node("player_lyrics_toggle").assertIsOn().assertIsDisplayed()
        assertTrue(runBlocking { AppGraph.config.config.first() }.lyricsEnabled)
        rule.onNodeWithText("歌詞を探しています…").assertDoesNotExist()
        if (text == null) {
            node("player_lyrics_toggle").assertContentDescriptionEquals(missing)
            node("player_lyrics").assertDoesNotExist()
        } else {
            node("player_lyrics_current").assertTextEquals(text).assertIsDisplayed()
        }
    }

    private fun checkConsecutiveLyrics(text: String?) {
        val album = if (text == null) "board-missing" else "board-identical"
        withCachedSongs(album, text) { a, _, next ->
            node("board_expand").performClick()
            assertExpandedLyrics("曲A", text)
            update {
                a.metadataValue = next
                a.callbacks.single().onMetadataChanged(a.metadataValue)
            }
            assertExpandedLyrics("曲B", text)
        }
    }

    @Test fun expandedSplitShowsMissingAgainAfterMetadataChangesInSameSession() {
        checkConsecutiveLyrics(null)
    }

    @Test fun expandedSplitShowsIdenticalSyncedLyricsAfterMetadataChangesInSameSession() {
        checkConsecutiveLyrics("二曲に共通の歌詞")
    }

    @Test fun expandedSplitShowsPartnerLyricsWithoutChangingNormalPlayback() {
        val normalLyrics = "通常の曲だけの歌詞"
        val partnerLyrics = "分割の曲だけの歌詞"
        withCachedSongs("board-partner", normalLyrics, partnerLyrics,
            partnerPkg = spotify, includeSpotify = true) { _, b, _ ->
            // A の再生中に B も再生し、通常側は直前の再生先 A を選ぶ。
            update { checkNotNull(b).setPlaying(true) }
            val normal = checkNotNull(MediaWatcher.nowPlaying.value)
            assertEquals(Defaults.PKG_APPLE_MUSIC, normal.pkg)
            assertEquals("曲A", normal.title)
            assertTrue(normal.playing)
            node("board_title").assertTextEquals("曲B").assertIsDisplayed()
            node("board_play").assertContentDescriptionEquals("一時停止")
            node("board_expand").performClick()
            rule.onNodeWithText(normalLyrics).assertDoesNotExist()
            assertExpandedLyrics("曲B", partnerLyrics)
            rule.onNodeWithText(normalLyrics).assertDoesNotExist()
            assertEquals(normal, MediaWatcher.nowPlaying.value)
        }
    }

    private fun awaitCachedLyrics(track: NowPlaying, text: String) {
        val key = checkNotNull(track.lyricsKey())
        rule.waitUntil(5000L) {
            val result = rule.runOnIdle { AppGraph.lyrics.state }
            result.key == key && (result.value as? LyricsState.Synced)?.lines?.lastOrNull()?.text == text
        }
        rule.waitForIdle()
    }

    private fun assertNoLyricsWhileEnabled(textA: String, textB: String) {
        node("player_lyrics_toggle").assertIsOn().assertIsDisplayed()
        assertTrue(runBlocking { AppGraph.config.config.first() }.lyricsEnabled)
        rule.onNodeWithText("歌詞を探しています…").assertDoesNotExist()
        rule.onNodeWithText(textA).assertDoesNotExist()
        rule.onNodeWithText(textB).assertDoesNotExist()
        node("player_lyrics").assertDoesNotExist()
    }

    @Test fun wideHomeKeepsItsPlayerAndRestoresLyricsWhenSplitStopsOrLeaves() {
        MediaWatcher.stop()
        val main = shadowOf(Looper.getMainLooper())
        main.idle()
        val album = "home-priority"
        val textA = "ホームの曲の歌詞"
        val textB = "分割専用の歌詞"
        val art = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        val songA = MediaMetadata.Builder(cacheLyrics(album, "A", textA))
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art).build()
        val songB = cacheLyrics(album, "B", textB)
        val otherAlbum = cacheLyrics("home-other-album", "A", textB)
        val original = runBlocking { AppGraph.config.config.first() }
        val home = config.copy(lyricsEnabled = true)
        val owner = PanelTestLifecycle().apply { resume() }
        var shown by mutableStateOf(true)
        var splitShown by mutableStateOf(false)
        val playback = mutableStateOf<BoardPanelBinding?>(null)
        fun prefer(track: NowPlaying) {
            playback.value = BoardPanelBinding(
                BoardPlaybackState(BoardKind.Music, track, BoardPlaybackKey(Any(), Any())),
            ) { _, _, _ -> error("ホームの操作が分割に届いた") }
        }
        val song = MediaSession(app, "home-A")
        try {
            val remote = Shadow.extract<ControllerShadow>(song.controller)
            remote.pkg = Defaults.PKG_APPLE_MUSIC
            remote.metadataValue = songA
            remote.state = songState(true)
            shadowOf(app.getSystemService(MediaSessionManager::class.java)).addController(song.controller)
            runBlocking { AppGraph.config.update { home } }
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == home }
            MediaWatcher.start(app)
            val a = checkNotNull(MediaWatcher.nowPlaying.value)
            assertEquals(Defaults.PKG_APPLE_MUSIC, a.pkg)
            assertEquals("曲A", a.title)
            assertTrue(a.playing)
            val titleB = checkNotNull(songB.getString(MediaMetadata.METADATA_KEY_TITLE))
            val b = a.copy(pkg = spotify, title = titleB, metaTitle = titleB, artwork = null)
            rule.setContent {
                CompositionLocalProvider(LocalLyricsDetailSemantics provides true) {
                    if (shown) LauncherTheme { PanelScreen(false, homeWide = true, onLaunchApp = {}) }
                    if (splitShown) CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                        rememberBoardLyricsSource(AppGraph.lyricsSource, enabled = true, splitPlayback = playback)
                    }
                }
            }
            fun assertHome() {
                assertEquals(a, MediaWatcher.nowPlaying.value)
                node("board_title").assertTextEquals("曲A").assertIsDisplayed()
                node("board_play").assertContentDescriptionEquals("一時停止").assertIsDisplayed()
                node("player_lyrics_toggle").assertIsOn().assertIsDisplayed()
                assertEquals(home, runBlocking { AppGraph.config.config.first() })
            }
            fun assertHomeLyrics() {
                awaitCachedLyrics(a, textA)
                val current = hasTestTag("player_lyrics_current") and hasText(textA)
                rule.waitUntil(5000L) { rule.onAllNodes(current).fetchSemanticsNodes().size == 1 }
                assertHome()
                node("player_lyrics_current").assertTextEquals(textA).assertIsDisplayed()
                rule.onNodeWithText(textB).assertDoesNotExist()
            }
            fun assertHomeJacket(track: NowPlaying, text: String) {
                awaitCachedLyrics(track, text)
                assertHome()
                node("board_art").assertIsDisplayed()
                assertNoLyricsWhileEnabled(textA, textB)
            }
            assertHomeLyrics()
            homePlayerOnly()
            update {
                prefer(a)
                splitShown = true
            }
            assertHomeLyrics()
            update { prefer(b) }
            assertHomeJacket(b, textB)
            node("board_play").performClick()
            assertEquals(listOf("pause"), Shadow.extract<TransportShadow>(remote.controls).actions)
            update { owner.stop() }
            assertHomeLyrics()
            // 停止中の変更は再開時にだけ反映する。同名でも別盤ならホームの歌詞ではない。
            val other = a.copy(album = checkNotNull(otherAlbum.getString(MediaMetadata.METADATA_KEY_ALBUM)))
            update { prefer(other) }
            assertHomeLyrics()
            update { owner.resume() }
            assertHomeJacket(other, textB)
            update { prefer(a) }
            assertHomeLyrics()
            // 曲情報が完全に同じでも、取得元のアプリが違う場合を区別する。
            val otherApp = a.copy(pkg = spotify)
            update { prefer(otherApp) }
            assertHomeJacket(otherApp, textA)
            update { splitShown = false }
            assertHomeLyrics()
            update { prefer(b) }
            assertHomeLyrics()
        } finally {
            try {
                update {
                    splitShown = false
                    shown = false
                    owner.registry.currentState = Lifecycle.State.DESTROYED
                }
                rule.waitForIdle()
            } finally {
                MediaWatcher.stop()
                song.release()
                runBlocking { AppGraph.config.update { original } }
                rule.waitUntil(5000L) { AppGraph.latestConfig.value == original }
                main.idle()
            }
        }
    }

    @Test fun expandedSplitHidesLyricsDuringPartnerAdAndRestoresThemAfterward() {
        val textA = "通常側だけの歌詞"
        val textB = "広告前後の分割の歌詞"
        withCachedSongs("board-partner-ad", textA, textB,
            partnerPkg = spotify, includeSpotify = true) { a, second, songB ->
            val b = checkNotNull(second)
            update { b.setPlaying(true) }
            val normal = checkNotNull(MediaWatcher.nowPlaying.value)
            assertEquals(Defaults.PKG_APPLE_MUSIC, normal.pkg)
            assertEquals("曲A", normal.title)
            node("board_expand").performClick()
            assertExpandedLyrics("曲B", textB)

            // 片方ずつ止めると再生中の一方に両画面が移る。一覧通知で通常 A・分割 B のまま両方を止める。
            val listener = field(MediaWatcher, "sessionsChangedListener")
                as MediaSessionManager.OnActiveSessionsChangedListener
            val controllers = (field(MediaWatcher, "cache") as MediaSessionCache<*>).controllers
                .map { it as MediaController }.toMutableList()
            fun setBothPlaying(playing: Boolean) = update {
                a.state = songState(playing)
                b.state = songState(playing)
                listener.onActiveSessionsChanged(controllers)
            }
            setBothPlaying(false)
            node("board_play").assertContentDescriptionEquals("再生")
            assertExpandedLyrics("曲B", textB)
            val paused = checkNotNull(MediaWatcher.nowPlaying.value)
            assertEquals(normal.lyricsKey(), paused.lyricsKey())
            update {
                b.metadataValue = MediaMetadata.Builder(songB)
                    .putLong("android.media.metadata.ADVERTISEMENT", 1L).build()
                b.callbacks.single().onMetadataChanged(b.metadataValue)
            }
            awaitCachedLyrics(paused, textA)
            assertEquals(paused, MediaWatcher.nowPlaying.value)
            node("board_title").assertTextEquals("曲B").assertIsDisplayed()
            node("board_play").assertDoesNotExist()
            node("board_expand").assertContentDescriptionEquals("ボードに戻る")
            assertNoLyricsWhileEnabled(textA, textB)
            update {
                b.metadataValue = songB
                b.callbacks.single().onMetadataChanged(songB)
            }
            node("board_play").assertContentDescriptionEquals("再生")
            assertExpandedLyrics("曲B", textB)
            setBothPlaying(true)
            node("board_play").assertContentDescriptionEquals("一時停止")
            assertExpandedLyrics("曲B", textB)
            assertEquals(normal, MediaWatcher.nowPlaying.value)
        }
    }

    @Test fun expandedSongResumesLyricsAfterAdWithNoOtherSource() {
        val text = "広告前後の曲Aの歌詞"
        withCachedSongs("board-single-ad", text) { a, _, _ ->
            val song = checkNotNull(a.metadataValue)
            val normal = checkNotNull(MediaWatcher.nowPlaying.value)
            assertEquals(Defaults.PKG_APPLE_MUSIC, normal.pkg)
            assertEquals("曲A", normal.title)
            fun notifyMetadata(metadata: MediaMetadata) = update {
                a.metadataValue = metadata
                a.callbacks.single().onMetadataChanged(metadata)
            }
            fun assertSong() {
                awaitCachedLyrics(normal, text)
                assertExpandedLyrics("曲A", text)
                node("board_play").assertContentDescriptionEquals("一時停止").assertIsDisplayed()
                assertEquals(normal, MediaWatcher.nowPlaying.value)
            }
            node("board_expand").performClick()
            assertSong()

            notifyMetadata(MediaMetadata.Builder(song)
                .putLong("android.media.metadata.ADVERTISEMENT", 1L).build())
            val held = "歌詞表示を保留中。押すと歌詞表示をオフ"
            val toggle = hasTestTag("player_lyrics_toggle") and hasContentDescription(held)
            rule.waitUntil(5000L) {
                val result = rule.runOnIdle { AppGraph.lyrics.state }
                result.key == null && result.value == LyricsState.Off &&
                    rule.onAllNodes(toggle).fetchSemanticsNodes().size == 1
            }
            val duringAd = checkNotNull(MediaWatcher.nowPlaying.value)
            assertEquals(normal.pkg, duringAd.pkg)
            assertEquals(normal.title, duringAd.title)
            assertEquals(normal.metaTitle, duringAd.metaTitle)
            assertEquals(normal.artist, duringAd.artist)
            assertEquals(normal.album, duringAd.album)
            assertEquals(normal.durationMs, duringAd.durationMs)
            node("board_title").assertTextEquals("曲A").assertIsDisplayed()
            node("board_expand").assertContentDescriptionEquals("ボードに戻る")
            node("board_play").assertDoesNotExist()
            assertNoLyricsWhileEnabled("始まり", text)
            node("player_lyrics_toggle").assertHasClickAction().assertIsEnabled()
                .assertContentDescriptionEquals(held)

            notifyMetadata(song)
            assertSong()
        }
    }

    private fun returnFromTab(tab: BoardTab) {
        val tag = "board_tab_${tab.name.lowercase()}"
        node(tag).performClick()
        node(tag).assertIsSelected()
        node("music_board").assertDoesNotExist()
        observers(0)
        rule.waitUntil(5000L) { AppGraph.latestConfig.value?.boardTab == tab }
        node("board_tab_board").performClick()
        rule.waitUntil(5000L) { AppGraph.latestConfig.value?.boardTab == BoardTab.Board }
        node("board_tab_board").assertIsSelected()
        node("music_board").assertIsDisplayed()
        observers(1)
    }

    @Test fun returningToSplitBoardDoesNotRestoreAnotherPausedPartnerUntilItPlays() {
        withSplitSongs(includeSpotify = true) { a, b ->
            node("board_title").assertTextEquals("曲A")
            node("board_play").assertContentDescriptionEquals("一時停止").assertIsDisplayed()
            update { partner.value = spotify }
            node("board_title").assertTextEquals("曲A")
            update { a.setPlaying(false) }
            fun idle() {
                node("music_board").assertIsDisplayed()
                node("board_play").assertDoesNotExist()
                node("board_title").assertDoesNotExist()
                node("board_music").assertDoesNotExist()
            }
            idle()
            for (tab in listOf(BoardTab.Apps, BoardTab.Sets)) {
                returnFromTab(tab)
                idle()
            }
            update { checkNotNull(b).setPlaying(true) }
            node("board_title").assertTextEquals("曲B").assertIsDisplayed()
            node("board_play").assertContentDescriptionEquals("一時停止").assertIsDisplayed()
        }
    }

    @Test fun returningToSplitBoardKeepsTheSamePausedItem() {
        withSplitSongs { a, _ ->
            node("board_play").assertContentDescriptionEquals("一時停止")
            update { a.setPlaying(false) }
            node("board_title").assertTextEquals("曲A")
            node("board_play").assertContentDescriptionEquals("再生")
            returnFromTab(BoardTab.Sets)
            node("board_title").assertTextEquals("曲A").assertIsDisplayed()
            node("board_play").assertContentDescriptionEquals("再生").assertIsDisplayed()
        }
    }

    @Test fun splitMusicSubscribesToUpperWeatherOnlyWhileVisibleAndCollapsed() {
        startSong()
        val owner = PanelTestLifecycle().apply { resume() }
        var shown by mutableStateOf(true)
        val subscriptions = (field(AppGraph.weather, "latest") as MutableStateFlow<*>).subscriptionCount
        fun weatherCount(expected: Int) = rule.runOnIdle { assertEquals(expected, subscriptions.value) }
        rule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                LauncherTheme {
                    if (shown) PanelScreen(true, fromPanelActivity = true, homeConfig = config, onLaunchApp = {})
                }
            }
        }
        node("board_music").assertIsDisplayed()
        node("board_weather").assertIsDisplayed()
        weatherCount(1)
        node("board_expand").assertContentDescriptionEquals("音楽を拡大").performClick()
        node("board_expand").assertContentDescriptionEquals("ボードに戻る")
        node("board_weather").assertDoesNotExist()
        weatherCount(0)
        node("board_expand").performClick()
        node("board_weather").assertIsDisplayed()
        weatherCount(1)
        update { owner.stop() }
        weatherCount(0)
        update { owner.resume() }
        node("board_weather").assertIsDisplayed()
        weatherCount(1)
        update { shown = false }
        weatherCount(0)
    }
}
