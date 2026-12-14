package com.gt8d.launcher.ui.panel

import android.app.Application
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Process
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.config.Defaults
import com.gt8d.launcher.config.LastSetIndexFixture
import com.gt8d.launcher.config.LauncherConfig
import com.gt8d.launcher.foreground.UsageStatsForegroundEvents
import com.gt8d.launcher.media.MediaWatcher
import com.gt8d.launcher.media.MediaWatcherTest.ControllerShadow
import com.gt8d.launcher.media.MediaWatcherTest.TransportShadow
import com.gt8d.launcher.media.lyrics.*
import com.gt8d.launcher.media.lyricsRequest
import com.gt8d.launcher.sets.SetRunnerDeps
import com.gt8d.launcher.curtain.CurtainController
import com.gt8d.launcher.curtain.CurtainView
import com.gt8d.launcher.curtain.CurtainTarget
import com.gt8d.launcher.curtain.HideReason
import com.gt8d.launcher.time.FakeScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PanelActivityTest {
    @Test fun onCreate_setsResultOk() {
        controller = Robolectric.buildActivity(PanelActivity::class.java).create()
        assertEquals(android.app.Activity.RESULT_OK, shadowOf(controller!!.get()).resultCode)
    }

    @Test fun contentRoot_doesNotFitSystemWindows() {
        controller = Robolectric.buildActivity(PanelActivity::class.java).create().start().resume().visible()
        val activity = controller!!.get()
        val parent = activity.findViewById<View>(android.R.id.content).parent
        assertTrue(parent is View)
        assertFalse((parent as View).fitsSystemWindows)
    }

    @Test fun launchRequest_usesPanelLaunchPath() {
        splitPanel()
        controller!!.get().launchApp = { pkg, adjacent -> appCalls.add(pkg to adjacent); false }
        rule.runOnIdle { assertTrue(AppGraph.panelLaunchRequests.tryEmit("maps")) }
        rule.waitUntil(5000L) { appCalls.isNotEmpty() }
        assertEquals(listOf("maps" to true), appCalls)
    }

    @Test fun placement_reportedAndClearedOnStop() {
        controller = Robolectric.buildActivity(PanelActivity::class.java)
        val activity = controller!!.get()
        shadowOf(activity).setInMultiWindowMode(true)
        var bounds = Triple(0, 768, 1920)
        activity.placementBounds = { bounds }
        controller!!.create().start().resume().visible()
        assertEquals(com.gt8d.launcher.split.PanelPlacement.Left, AppGraph.panelPlacement.value)
        bounds = Triple(1167, 1920, 1920)
        activity.window.decorView.viewTreeObserver.dispatchOnGlobalLayout()
        assertEquals(com.gt8d.launcher.split.PanelPlacement.Right, AppGraph.panelPlacement.value)
        controller!!.pause().stop()
        assertNull(AppGraph.panelPlacement.value)
        bounds = Triple(0, 768, 1920)
        activity.window.decorView.viewTreeObserver.dispatchOnGlobalLayout()
        assertNull(AppGraph.panelPlacement.value)
        controller!!.start().resume()
        assertEquals(com.gt8d.launcher.split.PanelPlacement.Left, AppGraph.panelPlacement.value)
    }

    @Test fun appList_survivesRecreate() {
        splitPanel()
        rule.onNodeWithTag("dock_applist").performScrollTo().performClick()
        rule.onNodeWithTag("applist_close").assertIsDisplayed()
        controller!!.recreate()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.onNodeWithTag("applist_close").assertIsDisplayed()
    }
    @get:Rule val rule = createEmptyComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private var controller: ActivityController<PanelActivity>? = null
    private lateinit var pkg: String
    private lateinit var savedConfig: LauncherConfig
    private var usageMode = 0
    private var savedSplit = false
    private var savedSplitPausedAt: Long? = null
    private val appCalls = mutableListOf<Pair<String, Boolean>>()
    private val componentCalls = mutableListOf<Pair<ComponentName, Boolean>>()
    private var safetyContents: String? = null
    private var savedHandled = false
    private lateinit var lastSetIndexFixture: LastSetIndexFixture
    private var snapshotObserver: androidx.compose.runtime.snapshots.ObserverHandle? = null

    @Before fun observeSnapshotWrites() {
        // Robolectric の同一 JVM 内で再開される Compose の状態通知をメインスレッドへ送る。
        val handler = android.os.Handler(Looper.getMainLooper())
        snapshotObserver = androidx.compose.runtime.snapshots.Snapshot.registerGlobalWriteObserver {
            handler.post { androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
        }
    }
    @After fun stopObservingSnapshotWrites() { snapshotObserver?.dispose() }

    @Before fun prepare() {
        RuntimeEnvironment.setQualifiers("w1280dp-h1000dp")
        AppGraph.init(app)
        val safetyFile = java.io.File(app.filesDir, "safety.json")
        safetyContents = safetyFile.takeIf { it.exists() }?.readText()
        com.gt8d.launcher.safety.SafetyGuard.clear(app)
        savedHandled = AppGraph.bootHandled
        lastSetIndexFixture = LastSetIndexFixture(AppGraph.config)
        savedSplit = AppGraph.panelInSplit
        savedSplitPausedAt = AppGraph.panelSplitPausedAtMs
        savedConfig = runBlocking { AppGraph.config.config.first() }
        val ops = app.getSystemService(AppOpsManager::class.java)
        usageMode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName)
        shadowOf(ops).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, AppOpsManager.MODE_ERRORED)
        assertFalse(UsageStatsForegroundEvents(app).available())
    }
    @After fun cleanup() {
        controller?.let {
            fun dispose(view: View) {
                if (view is ComposeView) view.disposeComposition()
                if (view is ViewGroup) for (i in 0 until view.childCount) dispose(view.getChildAt(i))
            }
            dispose(it.get().window.decorView)
            it.pause().stop().destroy()
        }
        runBlocking { AppGraph.config.update { savedConfig } }
        if (::pkg.isInitialized) {
            shadowOf(app.packageManager).removePackage(pkg)
            @Suppress("UNCHECKED_CAST")
            val warm = AppGraph.warm.javaClass.getDeclaredField("warmPkgs")
                .apply { isAccessible = true }.get(AppGraph.warm) as MutableSet<String>
            warm.remove(pkg)
            AppGraph.catalog.invalidatePackage(pkg)
        }
        AppGraph.panelInSplit = savedSplit
        val safetyFile = java.io.File(app.filesDir, "safety.json")
        safetyContents?.let { safetyFile.writeText(it) } ?: safetyFile.delete()
        AppGraph.bootHandled = savedHandled
        lastSetIndexFixture.close()
        AppGraph.panelSplitPausedAtMs = savedSplitPausedAt
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, usageMode,
        )
    }
    private fun host(id: String, success: Boolean) {
        pkg = "example.panel.$id"
        assertFalse(app.packageManager.getInstalledPackages(0).any { it.packageName == pkg })
        val pm = shadowOf(app.packageManager)
        for (entry in listOf("A", "B")) {
            val component = ComponentName(pkg, "$pkg.$entry")
            pm.addOrUpdateActivity(ActivityInfo().apply {
                name = component.className; packageName = pkg; nonLocalizedLabel = "Entry $entry"
            })
            pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
        assertEquals(ComponentName(pkg, "$pkg.A"), app.packageManager.getLaunchIntentForPackage(pkg)?.component)
        assertFalse(AppGraph.warm.isWarm(pkg))
        val latest = AppGraph.latestConfig
        runBlocking { AppGraph.config.update {
            Defaults.build(emptySet()).copy(panelApps = listOf(pkg), dockApps = emptyList(), idleApp = "example.other.idle")
        } }
        rule.waitUntil(5000L) { latest.value?.panelApps == listOf(pkg) }
        controller = Robolectric.buildActivity(PanelActivity::class.java).also { c ->
            c.get().launchApp = { p, adjacent ->
                assertFalse(AppGraph.warm.isWarm(pkg))
                appCalls.add(p to adjacent); success
            }
            c.get().launchComponent = { component, adjacent ->
                assertFalse(AppGraph.warm.isWarm(pkg))
                componentCalls.add(component to adjacent); success
            }
        }.create().start().resume().visible()
        rule.waitForIdle()
    }
    private fun icon() { rule.onNodeWithTag("icon_$pkg").performScrollTo().performClick() }
    @Test fun redirect_inSplit_launchesTargetAndUpdatesPanelPartner() {
        host("redirect", true)
        val activity = controller!!.get()
        shadowOf(activity).setInMultiWindowMode(true)
        val redirect = com.gt8d.launcher.apps.SplitRedirect("com.openai.chatgpt", null, android.net.Uri.parse("https://chat.com/?mode=voice"))
        activity.redirects = com.gt8d.launcher.apps.SplitRedirects { redirect }
        val calls = mutableListOf<Pair<com.gt8d.launcher.apps.SplitRedirect, Boolean>>()
        activity.launchRedirect = { r, adjacent -> calls.add(r to adjacent); true }
        val runner = AppGraph.runner
        val pairField = runner.javaClass.getDeclaredField("lastOpenedPair").apply { isAccessible = true }
        val readyField = runner.javaClass.getDeclaredField("panelSessionReady").apply { isAccessible = true }
        val oldPair = pairField.get(runner); val oldReady = readyField.get(runner)
        try {
            pairField.set(runner, com.gt8d.launcher.apps.OwnPackages.PANEL_HOST to pkg)
            readyField.set(runner, true)
            icon()
            assertEquals(listOf(redirect to true), calls)
            assertTrue(appCalls.isEmpty())
            assertEquals(com.gt8d.launcher.apps.OwnPackages.PANEL_HOST to redirect.targetPkg, runner.lastOpenedPair)
        } finally { pairField.set(runner, oldPair); readyField.set(runner, oldReady) }
    }
    @Test fun redirect_outsideSplit_opensOriginal() {
        host("redirectfull", true)
        controller!!.get().redirects = com.gt8d.launcher.apps.SplitRedirects { error("fullscreen must not resolve") }
        icon()
        assertEquals(listOf(pkg to false), appCalls)
    }
    @Test fun redirect_failure_fallsBackToOriginalAdjacent() {
        host("redirectfailure", true)
        val activity = controller!!.get()
        shadowOf(activity).setInMultiWindowMode(true)
        activity.redirects = com.gt8d.launcher.apps.SplitRedirects {
            com.gt8d.launcher.apps.SplitRedirect("com.openai.chatgpt", null, android.net.Uri.parse("https://chat.com/?mode=voice"))
        }
        var attempts = 0
        activity.launchRedirect = { _, adjacent -> assertTrue(adjacent); attempts++; false }
        icon()
        assertEquals(1, attempts)
        assertEquals(listOf(pkg to true), appCalls)
    }
    @Test fun redirect_packageOnly_launchesTargetAdjacent() {
        host("redirectpackage", true)
        val activity = controller!!.get()
        shadowOf(activity).setInMultiWindowMode(true)
        activity.redirects = com.gt8d.launcher.apps.SplitRedirects {
            com.gt8d.launcher.apps.SplitRedirect("com.openai.chatgpt", null, null)
        }
        activity.launchRedirect = { _, _ -> error("package-only must use startApp") }
        icon()
        assertEquals(listOf("com.openai.chatgpt" to true), appCalls)
    }
    private fun listB() {
        rule.onNodeWithTag("dock_applist").performScrollTo().performClick()
        rule.onNode(hasText("Entry B") and hasClickAction()).performClick()
    }
    @Test fun panelActivity_panelIcon_success_recordsWarmWithoutUsageAccess() {
        host("iconsuccess", true); icon()
        assertEquals(listOf(pkg to controller!!.get().isInMultiWindowMode), appCalls)
        assertTrue(AppGraph.warm.isWarm(pkg))
    }
    @Test fun panelActivity_panelIcon_failure_keepsColdWithoutUsageAccess() {
        host("iconfailure", false); icon()
        assertEquals(listOf(pkg to controller!!.get().isInMultiWindowMode), appCalls)
        assertFalse(AppGraph.warm.isWarm(pkg))
    }
    @Test fun panelActivity_appList_success_recordsSelectedPackageWithoutUsageAccess() {
        host("listsuccess", true); listB()
        assertTrue(AppGraph.warm.isWarm(pkg))
        assertEquals(listOf(ComponentName(pkg, "$pkg.B") to controller!!.get().isInMultiWindowMode), componentCalls)
        assertTrue(appCalls.isEmpty())
    }
    @Test fun panelActivity_appList_failure_keepsColdWithoutUsageAccess() {
        host("listfailure", false); listB()
        assertEquals(listOf(ComponentName(pkg, "$pkg.B") to controller!!.get().isInMultiWindowMode), componentCalls)
        assertTrue(appCalls.isEmpty())
        assertFalse(AppGraph.warm.isWarm(pkg))
        rule.onNodeWithTag("applist_close").assertDoesNotExist()
    }

    private fun clickSetAddCard() {
        rule.onNodeWithTag("dock_split").assertDoesNotExist()
        rule.onNodeWithTag("panel_view_sets").performClick()
        rule.onNodeWithTag("panel_set_add").performScrollTo().performClick()
    }

    @Test fun setAddCard_inSplit_opensNewSetInPanel() {
        splitPanel()
        clickSetAddCard()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.waitUntil(5000L) { rule.onNodeWithTag("set_left_app").isDisplayed() }
        rule.onNodeWithTag("set_left_app").assertIsDisplayed()
        assertTrue(controller!!.get().settingsShown)
        assertNull(shadowOf(controller!!.get()).nextStartedActivity)
        rule.onNodeWithTag("settings_back").performClick()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.onNodeWithTag("dock_home").assertIsDisplayed()
        rule.onNodeWithTag("dock_split").assertDoesNotExist()
        assertFalse(controller!!.get().settingsShown)
    }
    @Test fun setAddCard_outsideSplit_startsSettingsWithNewSet() {
        controller = Robolectric.buildActivity(PanelActivity::class.java).create().start().resume().visible()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        clickSetAddCard()
        val intent = shadowOf(controller!!.get()).nextStartedActivity
        assertEquals(com.gt8d.launcher.settings.SettingsActivity::class.java.name, intent?.component?.className)
        assertTrue(intent!!.getBooleanExtra("open_new_set", false))
    }
    @Test fun setAddCard_whileOpening_doesNothing() = whileOpening {
        splitPanel()
        clickSetAddCard()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.onNodeWithTag("set_left_app").assertDoesNotExist()
        assertFalse(controller!!.get().settingsShown)
        assertNull(shadowOf(controller!!.get()).nextStartedActivity)
    }
    @Test fun plus_inSplit_opensListsInPanel() {
        splitPanel()
        rule.onNodeWithTag("icon_add").performScrollTo().performClick()
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.onNodeWithTag("lists_panel_add").assertExists()
        assertTrue(controller!!.get().settingsShown)
        assertNull(shadowOf(controller!!.get()).nextStartedActivity)
    }

    private fun splitPanel() {
        controller = Robolectric.buildActivity(PanelActivity::class.java)
        shadowOf(controller!!.get()).setInMultiWindowMode(true)
        assertTrue(controller!!.get().isInMultiWindowMode)
        controller!!.create().start().resume().visible()
        rule.waitForIdle()
    }

    @Test fun pauseInSplit_recordsSplitPausedAt() {
        splitPanel()
        assertNull(AppGraph.panelSplitPausedAtMs)
        controller!!.pause()
        assertEquals(android.os.SystemClock.elapsedRealtime(), AppGraph.panelSplitPausedAtMs)
        assertFalse(AppGraph.panelInSplit)
        controller!!.resume()
        assertNull(AppGraph.panelSplitPausedAtMs)
    }

    @Test fun pauseOutsideSplit_doesNotRecord() {
        controller = Robolectric.buildActivity(PanelActivity::class.java).create().start().resume()
        controller!!.pause()
        assertNull(AppGraph.panelSplitPausedAtMs)
    }

    @Test fun leaveSplit_clearsSplitPausedAt() {
        splitPanel()
        controller!!.pause()
        assertNotNull(AppGraph.panelSplitPausedAtMs)
        shadowOf(controller!!.get()).setInMultiWindowMode(false)
        controller!!.get().onMultiWindowModeChanged(false, app.resources.configuration)
        assertNull(AppGraph.panelSplitPausedAtMs)
        shadowOf(android.os.Looper.getMainLooper()).runToEndOfTasks()
    }

    @Test fun back_doesNotFinishPanel() {
        host("back", true)
        rule.runOnIdle { controller!!.get().onBackPressedDispatcher.onBackPressed() }
        assertFalse(controller!!.get().isFinishing)
    }

    @Test fun back_withAppListOpen_closesListOnly() {
        host("backlist", true)
        rule.onNodeWithTag("dock_applist").performScrollTo().performClick()
        rule.onNodeWithTag("applist_close").assertExists()
        rule.runOnIdle { controller!!.get().onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("applist_close").assertDoesNotExist()
        rule.onNodeWithTag("dock_applist").assertExists()
        assertFalse(controller!!.get().isFinishing)
    }

    private fun settingsLongPress() {
        rule.onNodeWithTag("dock_applist").performScrollTo().performTouchInput { longClick() }
    }
    private fun activateSafety() {
        com.gt8d.launcher.safety.SafetyGuard.recordStart(app)
        repeat(3) { com.gt8d.launcher.safety.SafetyGuard.recordCrash(app) }
        assertTrue(com.gt8d.launcher.safety.SafetyGuard.isFallbackActive(app))
    }
    private fun whileOpening(block: (FakeScheduler) -> Unit) {
        val runner = AppGraph.runner
        val field = runner.javaClass.getDeclaredField("d").apply { isAccessible = true }
        val original = field.get(runner) as SetRunnerDeps
        val scheduler = FakeScheduler()
        val curtain = CurtainController(scheduler, object : CurtainView {
            override fun show(target: CurtainTarget) {}
            override fun update(target: CurtainTarget) {}
            override fun showProgress() {}
            override fun hide(reason: HideReason) {}
        })
        field.set(runner, original.copy(scheduler = scheduler, clock = scheduler, curtain = curtain, startHome = {}))
        try {
            runner.openForBoot(1); assertNotNull(runner.opening.value); block(scheduler)
        } finally { runner.abortBootToHome(); field.set(runner, original) }
    }
    @Test fun longPressAppList_inSplit_showsSettingsInPanel() {
        splitPanel(); settingsLongPress()
        rule.onNodeWithTag("settings_back").assertIsDisplayed()
        assertTrue(controller!!.get().settingsShown)
        assertNull(shadowOf(controller!!.get()).nextStartedActivity)
    }
    @Test fun longPressAppList_outsideSplit_startsSettingsActivity() {
        host("settings", true); settingsLongPress()
        assertEquals(com.gt8d.launcher.settings.SettingsActivity::class.java.name,
            shadowOf(controller!!.get()).nextStartedActivity?.component?.className)
        assertFalse(controller!!.get().settingsShown)
    }
    @Test fun longPressAppList_whileOpening_doesNothing() = whileOpening {
        splitPanel(); settingsLongPress()
        assertFalse(controller!!.get().settingsShown)
        assertNull(shadowOf(controller!!.get()).nextStartedActivity)
    }
    @Test fun settings_close_returnsToPanel() {
        splitPanel(); settingsLongPress(); rule.onNodeWithTag("settings_back").performClick()
        rule.onNodeWithTag("dock_applist").assertIsDisplayed(); assertFalse(controller!!.get().settingsShown)
    }

    private val spotify = "com.spotify.music"

    private fun songState(playing: Boolean) = PlaybackState.Builder()
        .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
            2000L, if (playing) 1f else 0f, 1000L)
        .setActions(PlaybackState.ACTION_PLAY_PAUSE)
        .build()

    private fun ControllerShadow.setPlaying(playing: Boolean) = rule.runOnIdle {
        state = songState(playing)
        callbacks.single().onPlaybackStateChanged(state)
    }

    private fun withSplitSongs(
        initialPartner: String,
        verify: (ControllerShadow, ControllerShadow, MutableStateFlow<String?>) -> Unit,
    ) {
        val runner = AppGraph.runner
        @Suppress("UNCHECKED_CAST")
        val partner = runner.javaClass.getDeclaredField("_panelPartner")
            .apply { isAccessible = true }.get(runner) as MutableStateFlow<String?>
        val originalPartner = partner.value
        val manager = shadowOf(app.getSystemService(MediaSessionManager::class.java))
        val sessions = mutableListOf<MediaSession>()
        fun song(pkg: String, id: String, playing: Boolean): ControllerShadow {
            val session = MediaSession(app, id)
            sessions += session
            val remote = Shadow.extract<ControllerShadow>(session.controller)
            remote.pkg = pkg
            remote.metadataValue = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, id)
                .putString(MediaMetadata.METADATA_KEY_TITLE, "曲$id")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 120_000L)
                .build()
            remote.state = songState(playing)
            manager.addController(session.controller)
            return remote
        }
        try {
            val config = Defaults.build(emptySet()).copy(
                appListPkgs = emptyList(), boardEnabled = true, lyricsEnabled = false,
                boardLayout = BoardLayout(left = BoardWidget.Empty),
            )
            runBlocking { AppGraph.config.update { config } }
            rule.waitUntil(5000L) { AppGraph.latestConfig.value == config }
            val a = song(Defaults.PKG_APPLE_MUSIC, "A", true)
            val b = song(spotify, "B", false)
            partner.value = initialPartner
            MediaWatcher.start(app)
            splitPanel()
            rule.waitUntil(5000L) { rule.onNodeWithTag("music_board").isDisplayed() }
            rule.onNodeWithTag("board_tab_board").assertIsSelected()
            rule.onNodeWithTag("board_title").assertTextEquals("曲A").assertIsDisplayed()
            rule.onNodeWithTag("board_play").assertContentDescriptionEquals("一時停止").assertIsDisplayed()
            verify(a, b, partner)
        } finally {
            MediaWatcher.stop()
            sessions.forEach { it.release() }
            partner.value = originalPartner
        }
    }

    private fun assertObservers(expected: Int) = rule.runOnIdle {
        val cache = checkNotNull(MediaWatcher.javaClass.getDeclaredField("cache")
            .apply { isAccessible = true }.get(MediaWatcher))
        val observers = cache.javaClass.getDeclaredField("boardObservers")
            .apply { isAccessible = true }.get(cache) as Set<*>
        assertEquals(expected, observers.size)
    }

    private fun returnFromBoardSettings(whileOpen: () -> Unit = {}) {
        assertObservers(1)
        settingsLongPress()
        rule.onNodeWithTag("settings_back").assertIsDisplayed()
        assertTrue(controller!!.get().settingsShown)
        rule.onNodeWithTag("music_board").assertDoesNotExist()
        assertObservers(0)
        rule.runOnIdle { whileOpen() }
        rule.onNodeWithTag("settings_back").performClick()
        rule.waitUntil(5000L) { rule.onNodeWithTag("music_board").isDisplayed() }
        rule.onNodeWithTag("board_tab_board").assertIsSelected()
        rule.onNodeWithTag("music_board").assertIsDisplayed()
        assertFalse(controller!!.get().settingsShown)
        assertObservers(1)
    }

    private fun visitTab(tab: BoardTab, whileHidden: () -> Unit = {}) {
        fun select(target: BoardTab) {
            val button = rule.onNodeWithTag("board_tab_${target.name.lowercase()}")
            button.performClick().assertIsSelected()
            rule.waitUntil(5000L) { AppGraph.latestConfig.value?.boardTab == target }
        }
        select(tab)
        rule.onNodeWithTag("music_board").assertDoesNotExist()
        assertObservers(0)
        whileHidden()
        select(BoardTab.Board)
        rule.onNodeWithTag("music_board").assertIsDisplayed()
        assertObservers(1)
    }

    private fun expandButton(expanded: Boolean) = rule.onNodeWithTag("board_expand")
        .assertIsDisplayed().assertContentDescriptionEquals(if (expanded) "ボードに戻る" else "音楽を拡大")

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun expandedSongFollowsSameAppAcrossTabsAndHonorsBackAndCollapse() {
        withSplitSongs(Defaults.PKG_APPLE_MUSIC) { a, b, _ ->
            expandButton(false).performClick()
            visitTab(BoardTab.Apps) {
                // 非表示中の一時的な別アプリの再生は追わない。
                a.setPlaying(false)
                b.setPlaying(true)
                b.setPlaying(false)
                rule.runOnIdle {
                    a.metadataValue = MediaMetadata.Builder(a.metadataValue!!)
                        .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "C")
                        .putString(MediaMetadata.METADATA_KEY_TITLE, "曲C").build()
                    a.callbacks.single().onMetadataChanged(a.metadataValue)
                }
                a.setPlaying(true)
            }
            rule.onNodeWithTag("board_title").assertTextEquals("曲C")
            expandButton(true)
            visitTab(BoardTab.Sets)
            expandButton(true).performClick()
            visitTab(BoardTab.Apps)
            expandButton(false).performClick()
            rule.runOnIdle { controller!!.get().onBackPressedDispatcher.onBackPressed() }
            expandButton(false)
            returnFromBoardSettings()
            expandButton(false)
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun settingsRestoresExpandedPauseButNotAfterImmediateSplitReentry() {
        withSplitSongs(Defaults.PKG_APPLE_MUSIC) { a, _, _ ->
            expandButton(false).performClick()
            a.setPlaying(false)
            returnFromBoardSettings()
            rule.onNodeWithTag("board_play").assertContentDescriptionEquals("再生")
            expandButton(true)
            rule.runOnIdle {
                val activity = controller!!.get()
                for (split in listOf(false, true)) {
                    shadowOf(activity).setInMultiWindowMode(split)
                    activity.onMultiWindowModeChanged(split, app.resources.configuration)
                }
            }
            rule.onNodeWithTag("board_title").assertTextEquals("曲A")
            expandButton(false)
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun returningToDifferentMusicOrStoppedPlaybackForgetsExpansion() {
        withSplitSongs(Defaults.PKG_APPLE_MUSIC) { a, b, _ ->
            expandButton(false).performClick()
            visitTab(BoardTab.Sets) {
                a.setPlaying(false)
                b.setPlaying(true)
            }
            rule.onNodeWithTag("board_title").assertTextEquals("曲B")
            expandButton(false)
            a.setPlaying(true)
            rule.onNodeWithTag("board_title").assertTextEquals("曲A")
            expandButton(false).performClick()
            b.setPlaying(false)
            returnFromBoardSettings {
                a.state = PlaybackState.Builder().setState(PlaybackState.STATE_STOPPED, 0L, 0f).build()
                a.callbacks.single().onPlaybackStateChanged(a.state)
            }
            rule.onNodeWithTag("board_music").assertDoesNotExist()
            rule.onNodeWithTag("board_play").assertDoesNotExist()
            a.setPlaying(true)
            expandButton(false)
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun disablingNewPanelInSettingsClearsExpansionBeforeNextEnable() {
        withSplitSongs(Defaults.PKG_APPLE_MUSIC) { _, _, _ ->
            fun switchPanel(enabled: Boolean) {
                settingsLongPress()
                assertObservers(0)
                rule.onNodeWithTag("settings_item_lists").performScrollTo().performClick()
                rule.onNodeWithTag("lists_board_enabled").performScrollTo().performClick()
                rule.waitUntil(5000L) { AppGraph.latestConfig.value?.boardEnabled == enabled }
                repeat(2) { rule.onNodeWithTag("settings_back").performClick() }
            }
            expandButton(false).performClick()
            expandButton(true)
            switchPanel(false)
            rule.onNodeWithTag("panel_view_segment").assertIsDisplayed()
            assertObservers(0)
            switchPanel(true)
            rule.waitUntil(5000L) { rule.onNodeWithTag("music_board").isDisplayed() }
            expandButton(false)
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun lyricsReturnAcrossTabsAndSettingsUsesLatestSharedPreference() {
        withSplitSongs(Defaults.PKG_APPLE_MUSIC) { a, _, _ ->
            rule.runOnIdle {
                a.metadataValue = MediaMetadata.Builder(a.metadataValue!!)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "歌手")
                    .putString(MediaMetadata.METADATA_KEY_ALBUM, "split-mode").build()
                a.callbacks.single().onMetadataChanged(a.metadataValue)
            }
            // 実際の取得先に単語同期済みのキャッシュを用意し、通信せず歌詞欄まで確かめる。
            val request = checkNotNull(MediaWatcher.nowPlaying.value?.lyricsRequest)
            val cache = AppGraph.lyrics.javaClass.getDeclaredField("amllCache")
                .apply { isAccessible = true }.get(AppGraph.lyrics) as AmllCache
            val dir = cache.javaClass.getDeclaredField("dir").apply { isAccessible = true }.get(cache) as java.io.File
            val file = dir.resolve(AmllCache.key(request) + ".json")
            val original = file.takeIf { it.exists() }?.readBytes()
            val lines = listOf(LyricLine(0L, "始まり", listOf(LyricWord(0L, 0))), LyricLine(1000L, "曲Aの歌詞"))
            val result = AmllResult(LyricsState.Synced(lines), AmllReason.INDEX_TEXT,
                AmllTarget("raw-lyrics", "split-mode.ttml"), cacheable = true)
            fun assertLyrics() {
                expandButton(true)
                rule.onNodeWithTag("player_lyrics_toggle").assertIsOn()
                rule.waitUntil(5000L) { rule.onNodeWithContentDescription("歌詞").isDisplayed() }
                rule.onNodeWithTag("player_lyrics").assertIsDisplayed()
                assertEquals(result.state, AppGraph.lyrics.state.value)
            }
            try {
                cache.put(request, null, result)
                assertEquals(result, cache.get(request, null))
                expandButton(false).performClick()
                rule.onNodeWithTag("player_lyrics_toggle").assertIsOff().performClick()
                rule.waitUntil(5000L) { AppGraph.latestConfig.value?.lyricsEnabled == true }
                assertLyrics()
                visitTab(BoardTab.Apps)
                assertLyrics()
                returnFromBoardSettings()
                assertLyrics()
                returnFromBoardSettings {
                    runBlocking { AppGraph.config.update { it.copy(lyricsEnabled = false) } }
                }
                rule.waitUntil(5000L) { AppGraph.latestConfig.value?.lyricsEnabled == false }
                expandButton(true)
                rule.onNodeWithTag("player_lyrics_toggle").assertIsOff()
                rule.onNodeWithTag("player_lyrics").assertDoesNotExist()
            } finally {
                if (original == null) file.delete() else file.writeBytes(original)
            }
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun settingsReturn_doesNotReviveAnotherPausedPartnerUntilItPlays() {
        withSplitSongs(Defaults.PKG_APPLE_MUSIC) { a, b, partner ->
            rule.runOnIdle { partner.value = spotify }
            rule.onNodeWithTag("board_title").assertTextEquals("曲A")
            a.setPlaying(false)
            fun assertIdleBoard() {
                rule.onNodeWithTag("music_board").assertIsDisplayed()
                rule.onNodeWithTag("board_play").assertDoesNotExist()
                rule.onNodeWithTag("board_title").assertDoesNotExist()
                rule.onNodeWithTag("board_music").assertDoesNotExist()
            }
            assertIdleBoard()
            returnFromBoardSettings()
            assertIdleBoard()
            b.setPlaying(true)
            rule.onNodeWithTag("board_title").assertTextEquals("曲B").assertIsDisplayed()
            rule.onNodeWithTag("board_play").assertContentDescriptionEquals("一時停止").assertIsDisplayed()
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun settingsReturn_keepsSamePausedSongAndSendsPlayOnlyToIt() {
        // 相手は最初から B。初回復元をやり直すと、表示していた A から B に移ってしまう。
        withSplitSongs(spotify) { a, b, _ ->
            a.setPlaying(false)
            rule.onNodeWithTag("board_title").assertTextEquals("曲A")
            val oldPlay = rule.onNodeWithTag("board_play").assertContentDescriptionEquals("再生").assertIsDisplayed()
                .fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
            returnFromBoardSettings()
            rule.onNodeWithTag("board_title").assertTextEquals("曲A").assertIsDisplayed()
            rule.runOnIdle {
                oldPlay()
                assertTrue(Shadow.extract<TransportShadow>(a.controls).actions.isEmpty())
                assertTrue(Shadow.extract<TransportShadow>(b.controls).actions.isEmpty())
            }
            rule.onNodeWithTag("board_play").assertContentDescriptionEquals("再生").performClick()
            rule.runOnIdle {
                assertEquals(listOf("play"), Shadow.extract<TransportShadow>(a.controls).actions)
                assertTrue(Shadow.extract<TransportShadow>(b.controls).actions.isEmpty())
            }
        }
    }

    @Test
    @Config(shadows = [ControllerShadow::class, TransportShadow::class])
    fun settingsReturn_afterLeavingAndReenteringSplit_allowsInitialPartnerRestore() {
        withSplitSongs(spotify) { a, _, _ ->
            a.setPlaying(false)
            rule.onNodeWithTag("board_title").assertTextEquals("曲A")
            rule.onNodeWithTag("board_play").assertContentDescriptionEquals("再生")
            returnFromBoardSettings {
                val activity = controller!!.get()
                // 設定表示中、次の描画を待たずに分割を組み直す。
                for (inSplit in listOf(false, true)) {
                    shadowOf(activity).setInMultiWindowMode(inSplit)
                    activity.onMultiWindowModeChanged(inSplit, app.resources.configuration)
                }
            }
            rule.onNodeWithTag("board_title").assertTextEquals("曲B").assertIsDisplayed()
            rule.onNodeWithTag("board_play").assertContentDescriptionEquals("再生").assertIsDisplayed()
        }
    }

    @Test fun settings_survivesRecreate() {
        splitPanel(); settingsLongPress(); controller!!.recreate(); rule.waitForIdle()
        assertTrue(controller!!.get().settingsShown); rule.onNodeWithTag("settings_item_sets").assertIsDisplayed()
    }
    @Test fun permissionBanner_inSplit_opensPermissionsAndSurvivesRecreate() {
        splitPanel()
        rule.onNodeWithTag("permission_banner").performScrollTo().performClick()
        rule.onNodeWithText("許可のチェック").assertIsDisplayed()
        rule.onNodeWithTag("perm_row_Notification").assertExists()
        assertTrue(controller!!.get().settingsShown)
        assertNull(shadowOf(controller!!.get()).nextStartedActivity)
        controller!!.recreate()
        rule.waitForIdle()
        assertTrue(controller!!.get().settingsShown)
        rule.onNodeWithText("許可のチェック").assertIsDisplayed()
        rule.onNodeWithTag("perm_row_Notification").assertExists()
    }

    @Test fun permissionBanner_outsideSplit_startsSettingsWithPermissionsRoute() {
        controller = Robolectric.buildActivity(PanelActivity::class.java).create().start().resume().visible()
        rule.onNodeWithTag("permission_banner").performScrollTo().performClick()
        val intent = shadowOf(controller!!.get()).nextStartedActivity
        assertEquals(com.gt8d.launcher.settings.SettingsActivity::class.java.name, intent?.component?.className)
        assertEquals("permissions", intent?.getStringExtra("open_route"))
        assertFalse(controller!!.get().settingsShown)
    }
    @Test fun safetyMode_showsRecovery_andDoesNotForward() {
        activateSafety()
        controller = Robolectric.buildActivity(PanelActivity::class.java).create().start().resume().visible()
        rule.onNodeWithTag("safety_recover").assertIsDisplayed()
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(2000))
        assertNull(shadowOf(controller!!.get()).nextStartedActivity); assertFalse(controller!!.get().isFinishing)
        rule.onNodeWithTag("dock_applist").assertDoesNotExist()
    }
    @Test fun safetyMode_recover_clearsAndStartsHome() {
        activateSafety(); splitPanel(); rule.onNodeWithTag("safety_recover").performClick()
        assertFalse(com.gt8d.launcher.safety.SafetyGuard.isFallbackActive(app)); assertTrue(AppGraph.bootHandled)
        assertEquals(com.gt8d.launcher.ui.home.HomeActivity::class.java.name,
            shadowOf(controller!!.get()).nextStartedActivity?.component?.className)
        assertTrue(controller!!.get().isFinishing)
    }
    @Test fun safetyMode_stock_startsStockLauncher() {
        activateSafety(); splitPanel(); rule.onNodeWithTag("safety_stock").performClick()
        assertEquals(com.gt8d.launcher.apps.stockLauncherIntent().component,
            shadowOf(controller!!.get()).nextStartedActivity?.component)
        assertTrue(controller!!.get().isFinishing)
    }
    @Test fun settings_leaveSplit_forwardsToHomeAfterWait() {
        splitPanel(); settingsLongPress()
        shadowOf(controller!!.get()).setInMultiWindowMode(false)
        controller!!.get().onMultiWindowModeChanged(false, app.resources.configuration)
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1501))
        assertEquals(com.gt8d.launcher.ui.home.HomeActivity::class.java.name,
            shadowOf(controller!!.get()).nextStartedActivity?.component?.className)
        assertTrue(controller!!.get().isFinishing)
    }
}
