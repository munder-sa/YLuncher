package com.gt8d.launcher.ui.panel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.MediaMetadata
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.AppCatalogState
import com.gt8d.launcher.config.*
import com.gt8d.launcher.media.MediaWatcher
import com.gt8d.launcher.media.MediaWatcherTest.ControllerShadow
import com.gt8d.launcher.media.MediaWatcherTest.TransportShadow
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.ui.home.HomeContent
import com.gt8d.launcher.ui.theme.LauncherTheme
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
}
