package com.gt8d.launcher.settings

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.AppGraph
import com.gt8d.launcher.apps.AppCatalogState
import com.gt8d.launcher.apps.FrequentApp
import com.gt8d.launcher.apps.OwnPackages
import com.gt8d.launcher.config.*
import com.gt8d.launcher.ui.apps.AppListEntry
import com.gt8d.launcher.ui.layout.textLayout
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.LauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w516dp-h1000dp")
class DailyScreensTest {
    @Test fun lists_hiddenExcludedOnlyFromDockRowsAndPicker() {
        val hidden = com.gt8d.launcher.apps.HiddenApps.packages
        config = config.copy(dockApps = hidden.toList() + "a")
        hostDock(hidden.map { com.gt8d.launcher.apps.FrequentApp(it, 99) }, true)
        hidden.forEach { rule.onNodeWithTag("lists_dock_auto_row_$it").assertDoesNotExist() }
        rule.onNodeWithTag("lists_dock_auto_row_a").assertExists()
        click("lists_dock_mode_manual")
        hidden.forEach { rule.onNodeWithTag("lists_dock_row_$it").assertDoesNotExist() }
        click("lists_dock_add")
        hidden.forEach { rule.onNodeWithTag("lists_dock_pick_$it").assertDoesNotExist() }
        rule.onNodeWithTag("lists_dock_pick_b").assertExists()
        click("lists_dock_pick_back")
        click("lists_panel_add")
        hidden.forEach { rule.onNodeWithTag("lists_panel_pick_$it").assertExists() }
        click("lists_panel_pick_back")
        click("lists_idle_change")
        hidden.forEach { rule.onNodeWithTag("lists_idle_pick_$it").assertExists() }
    }
    @get:Rule(order = 0) val register = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val component = ComponentName(app, ComponentActivity::class.java)
            shadowOf(app.packageManager).addOrUpdateActivity(ActivityInfo().apply {
                name = component.className; packageName = component.packageName
            })
            shadowOf(app.packageManager).addIntentFilterForActivity(component,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()
    private var config by mutableStateOf(LauncherConfig(screenSets = emptyList(), homeApps = listOf("a", "b"), panelApps = emptyList(), dockApps = emptyList(), idleApp = "a"))
    private var writes = 0
    private val update: ((LauncherConfig) -> LauncherConfig) -> Unit = { config = it(config); writes++ }
    private fun host(route: SettingsRoute) {
        rule.setContent { LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            when (route) {
                SettingsRoute.Lists -> ListsScreen(config, update, { it }, { listOf("a", "b", "c", "d", "e") })
                SettingsRoute.Link -> LinkScreen(config, update)
                SettingsRoute.Gesture -> GestureScreen(config, update)
                SettingsRoute.Boot -> BootSettingsScreen(config, update)
                else -> error("unsupported")
            }
        } } }
    }
    private fun click(tag: String) { rule.onNodeWithTag(tag).performScrollTo().performClick() }
    @After fun clearCatalog() {
        AppGraph.appCatalogStateForTest?.close()
        AppGraph.appCatalogStateForTest = null
    }

    @Test fun lists_sharedCatalog_blocksWritesWhileLoadingAndRetriesFailureOnResume() {
        val source = SettingsTestSource().apply {
            fixed = ComponentName("alpha", "First")
            fail = true
        }
        val dispatcher = StandardTestDispatcher()
        val state = AppCatalogState(source, dispatcher)
        AppGraph.appCatalogStateForTest = state
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        fun resume() = rule.runOnIdle {
            owner.lifecycle.currentState = Lifecycle.State.STARTED
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            dispatcher.scheduler.runCurrent()
        }
        config = config.copy(dockMode = DockMode.Manual, dockApps = listOf("alpha", "gamma"))
        val before = config
        rule.setContent { CompositionLocalProvider(LocalLifecycleOwner provides owner) {
            LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
                ListsScreen(config, update)
            } }
        } }
        rule.onNodeWithText("読み込み中").assertExists()
        rule.onNodeWithTag("lists_dock_add").assertIsNotEnabled()
        rule.onNodeWithTag("lists_dock_remove_gamma").assertIsNotEnabled()
        rule.onNodeWithTag("lists_dock_mode_auto").assertIsNotEnabled()
        rule.runOnIdle { dispatcher.scheduler.runCurrent() }
        rule.onNodeWithText("アプリ一覧を取得できませんでした").assertExists()
        rule.onNodeWithTag("lists_dock_add").assertIsNotEnabled()
        source.fail = false
        resume()
        rule.onNodeWithTag("lists_dock_settings_row").assertExists()
        rule.onNodeWithTag("lists_dock_row_alpha").assertDoesNotExist()
        click("lists_dock_add")
        rule.runOnIdle { dispatcher.scheduler.runCurrent() }
        rule.onNodeWithTag("lists_dock_pick_alpha").assertDoesNotExist()
        rule.onNodeWithTag("lists_dock_pick_beta").assertIsEnabled()
        rule.onNodeWithTag("lists_dock_pick_gamma").assertIsNotEnabled()
        assertFalse("alpha" in source.labels)
        rule.runOnIdle {
            source.fixed = ComponentName("beta", "Main")
            state.invalidate("beta")
        }
        rule.onNodeWithTag("lists_dock_pick_beta").assertDoesNotExist()
        rule.onNodeWithText("読み込み中").assertExists()
        rule.runOnIdle { dispatcher.scheduler.runCurrent() }
        rule.runOnIdle { dispatcher.scheduler.runCurrent() }
        rule.onNodeWithTag("lists_dock_pick_beta").assertDoesNotExist()
        rule.onNodeWithTag("lists_dock_pick_alpha").assertIsNotEnabled()
        rule.runOnIdle {
            source.fixed = null
            source.fail = true
            state.invalidate("beta")
            dispatcher.scheduler.runCurrent()
        }
        rule.onNodeWithText("アプリ一覧を取得できませんでした").assertExists()
        rule.onNodeWithTag("lists_dock_pick_beta").assertDoesNotExist()
        source.fail = false
        resume()
        rule.onNodeWithTag("lists_dock_pick_beta").assertIsEnabled()
        click("lists_dock_pick_back")
        rule.onNodeWithTag("lists_dock_settings_row").assertDoesNotExist()
        assertEquals(before, config)
        assertEquals(0, writes)
        assertEquals(5, source.lists)
        assertTrue(source.icons.isEmpty())
    }

    @Test fun lists_sharedAutoAndPicker_useAppLabelsAndDoNotQueryOnRedraw() {
        val own = ApplicationProvider.getApplicationContext<Application>().packageName
        val source = SettingsTestSource().apply {
            entries = entries + AppListEntry(own, "Home", "Home")
            fixed = ComponentName("gamma", "Main")
        }
        val state = AppCatalogState(source, Dispatchers.Unconfined)
        AppGraph.appCatalogStateForTest = state
        config = config.copy(dockApps = listOf("missing", "beta", "gamma"), idleApp = "missing")
        var count by mutableIntStateOf(3)
        rule.setContent { LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            ListsScreen(config, update, frequent = listOf(FrequentApp("alpha", count)), usageAvailable = true)
        } } }
        rule.onNodeWithText("1. Zoo").assertExists()
        rule.onNodeWithText("2. Apple").assertExists()
        rule.onNodeWithTag("lists_dock_auto_row_gamma").assertDoesNotExist()
        rule.onNodeWithTag("lists_dock_auto_row_missing").assertDoesNotExist()
        rule.onNodeWithTag("lists_idle_row_missing").assertTextEquals("missing")
        assertEquals(setOf("alpha", "beta", "missing"), source.labels.toSet())
        rule.runOnIdle { count++ }
        rule.onNodeWithText("7日で 4 回").assertExists()
        click("lists_panel_add")
        val alpha = rule.onNodeWithTag("lists_panel_pick_alpha").assertTextContains("Zoo")
        val beta = rule.onNodeWithTag("lists_panel_pick_beta").assertTextContains("Apple")
        assertTrue(beta.fetchSemanticsNode().positionInRoot.y < alpha.fetchSemanticsNode().positionInRoot.y)
        rule.onNodeWithTag("lists_panel_pick_gamma").assertIsEnabled()
        rule.onNodeWithTag("lists_panel_pick_$own").assertDoesNotExist()
        rule.onNodeWithTag("lists_panel_pick_${OwnPackages.PANEL_HOST}").assertDoesNotExist()
        rule.runOnIdle { config = config.copy(panelApps = listOf("alpha")) }
        alpha.assertIsNotEnabled()
        assertEquals(1, source.lists)
        assertEquals(4, source.labels.size)
        assertTrue(source.icons.isEmpty())
        rule.runOnIdle {
            source.entries = source.entries.filterNot { it.pkg == "beta" }
            state.invalidate("beta")
        }
        beta.assertDoesNotExist()
        click("lists_panel_pick_gamma")
        assertEquals(listOf("alpha", "gamma"), config.panelApps)
        assertEquals(1, writes)
        assertEquals(2, source.lists)
    }

    private fun hostDock(frequent: List<com.gt8d.launcher.apps.FrequentApp>?, available: Boolean,
                         settings: com.gt8d.launcher.ui.panel.AppInfo? = com.gt8d.launcher.ui.panel.AppInfo("settings", "設定", null, true)) {
        rule.setContent { LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            ListsScreen(config, update, { it }, { listOf("a", "b", "c", "d", "settings") + com.gt8d.launcher.apps.HiddenApps.packages },
                frequent, available, settings)
        } } }
    }
    @Test fun lists_boardSwitch_updatesOnlyEnabledAndKeepsPickerChanges() {
        val original = config.copy(
            screenSets = listOf(ScreenSet("s", Slot.App("a"), Slot.Panel)),
            panelApps = listOf("b"), dockApps = listOf("a"), dockMode = DockMode.Manual,
            panelView = PanelView.Sets, boardTab = BoardTab.Apps, lyricsEnabled = true,
        )
        config = original
        host(SettingsRoute.Lists)
        val toggle = rule.onNodeWithTag("lists_board_enabled")
        toggle.assertIsDisplayed().assertIsOff().assertTextContains("新しいパネル")
            .assertWidthIsAtLeast(Dims.MinTouch).assertHeightIsAtLeast(Dims.MinTouch)
        assertEquals(0, writes)
        toggle.performClick().assertIsOn()
        assertEquals(original.copy(boardEnabled = true), config)
        assertEquals(1, writes)

        click("lists_panel_add")
        toggle.assertDoesNotExist()
        click("lists_panel_pick_c")
        val edited = original.copy(panelApps = listOf("b", "c"))
        assertEquals(edited.copy(boardEnabled = true), config)
        assertEquals(2, writes)
        toggle.performScrollTo().assertIsOn().performClick().assertIsOff()
        assertEquals(edited, config)
        assertEquals(3, writes)
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
    fun lists_boardLegendOnlyWhenEnabledFitsNarrowWidthAndLargeText() {
        var narrow by mutableStateOf(false)
        rule.setContent {
            val density = Density(LocalDensity.current.density, if (narrow) 1.3f else 1f)
            CompositionLocalProvider(LocalDensity provides density) {
                LauncherTheme {
                    Column(Modifier.width(if (narrow) 289.dp else 516.dp).verticalScroll(rememberScrollState())) {
                        ListsScreen(config, update, { it }, { listOf("a") })
                    }
                }
            }
        }
        val legend = rule.onNodeWithTag("lists_board_legend")
        legend.assertDoesNotExist()
        click("lists_board_enabled")
        for (compact in listOf(false, true)) {
            rule.runOnIdle { narrow = compact }
            val frame = legend.performScrollTo().assertIsDisplayed().assertHasNoClickAction()
                .getUnclippedBoundsInRoot()
            val inside = hasAnyAncestor(hasTestTag("lists_board_legend"))
            rule.onAllNodes(inside and hasClickAction(), useUnmergedTree = true).assertCountEquals(0)
            for ((key, name) in listOf("board" to "ボード", "apps" to "アプリ", "sets" to "セット")) {
                val icon = rule.onNode(inside and hasTestTag("lists_board_icon_$key"))
                    .assertIsDisplayed().getUnclippedBoundsInRoot()
                val label = rule.onNode(inside and hasText(name)).assertIsDisplayed()
                val layout = label.textLayout()
                assertFalse(
                    "$name compact=$compact size=${layout.size} lines=${layout.lineCount} " +
                        "paragraph=${layout.multiParagraph.width}x${layout.multiParagraph.height} " +
                        "constraints=${layout.layoutInput.constraints} legend=$frame",
                    layout.hasVisualOverflow,
                )
                val text = label.getUnclippedBoundsInRoot()
                assertTrue(name, icon.right <= text.left && icon.top < text.bottom && text.top < icon.bottom)
                for (item in listOf(icon, text)) {
                    assertTrue(name, item.left >= frame.left && item.right <= frame.right)
                    assertTrue(name, item.top >= frame.top && item.bottom <= frame.bottom)
                }
            }
        }
        click("lists_panel_add")
        legend.assertDoesNotExist()
        click("lists_panel_pick_back")
        legend.assertExists()
        click("lists_board_enabled")
        legend.assertDoesNotExist()
        assertEquals(2, writes)
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
    fun lists_reduceMotionFollowsLegendAndSurvivesDisablingBoard() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                LauncherTheme {
                    Column(Modifier.width(289.dp).verticalScroll(rememberScrollState())) {
                        ListsScreen(config, update, { it }, { listOf("a") })
                    }
                }
            }
        }
        val toggle = rule.onNodeWithTag("lists_board_reduce_motion")
        toggle.assertDoesNotExist()
        click("lists_board_enabled")
        val row = toggle.performScrollTo().assertIsDisplayed().assertIsOff().assertTextEquals("動きを減らす")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertWidthIsAtLeast(Dims.MinTouch).assertHeightIsAtLeast(Dims.MinTouch).getUnclippedBoundsInRoot()
        assertTrue(rule.onNodeWithTag("lists_board_legend").getUnclippedBoundsInRoot().bottom <= row.top)
        val label = rule.onNodeWithText("動きを減らす", useUnmergedTree = true).assertIsDisplayed()
        assertFalse(label.textLayout().hasVisualOverflow)
        val text = label.getUnclippedBoundsInRoot()
        assertTrue(text.left >= row.left && text.right <= row.right && text.top >= row.top && text.bottom <= row.bottom)
        toggle.performClick().assertIsOn()
        assertTrue(config.boardReduceMotion)
        click("lists_panel_add")
        toggle.assertDoesNotExist()
        click("lists_panel_pick_back")
        click("lists_board_enabled")
        toggle.assertDoesNotExist()
        assertTrue(config.boardReduceMotion)
        click("lists_board_enabled")
        toggle.performScrollTo().assertIsOn().performClick().assertIsOff()
        assertFalse(config.boardReduceMotion)
        assertEquals(5, writes)
    }

    @Test fun lists_reduceMotionUsesLatestConfigAndWaitsForSuccessfulSave() {
        config = config.copy(boardEnabled = true)
        val pending = mutableListOf<(LauncherConfig) -> LauncherConfig>()
        rule.setContent {
            LauncherTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ListsScreen(config, { pending += it }, { it }, { listOf("a") })
                }
            }
        }
        val toggle = rule.onNodeWithTag("lists_board_reduce_motion")
        toggle.performScrollTo().assertIsOff().performClick()
        val change = pending.single()
        val latest = config.copy(panelApps = listOf("a"), boardTab = BoardTab.Sets,
            boardLayout = BoardLayout(wide = true), lyricsEnabled = true)
        val saved = latest.copy(boardReduceMotion = true)
        assertEquals(saved, change(latest))
        assertEquals(saved, change(saved))
        val disabled = latest.copy(boardEnabled = false)
        assertEquals(disabled, change(disabled))
        // 保存失敗時は新しい設定が届かない。再試行が成功して初めて切り替わる。
        toggle.assertIsOff().performClick()
        assertEquals(2, pending.size)
        rule.runOnIdle { config = pending.last()(latest) }
        toggle.assertIsOn()
        assertEquals(saved, config)
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
    fun lists_artworkColorFollowsMotionAndSurvivesDisablingBoard() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                LauncherTheme {
                    Column(Modifier.width(289.dp).verticalScroll(rememberScrollState())) {
                        ListsScreen(config, update, { it }, { listOf("a") })
                    }
                }
            }
        }
        val toggle = rule.onNodeWithTag("lists_board_artwork_color")
        toggle.assertDoesNotExist()
        click("lists_board_enabled")
        val row = toggle.performScrollTo().assertIsDisplayed().assertIsOff().assertTextEquals("曲の色")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertHeightIsAtLeast(Dims.MinTouch).getUnclippedBoundsInRoot()
        val motion = rule.onNodeWithTag("lists_board_reduce_motion").getUnclippedBoundsInRoot()
        assertTrue(motion.bottom <= row.top)
        assertEquals(motion.left, row.left)
        assertEquals(motion.right, row.right)
        val label = rule.onNodeWithText("曲の色", useUnmergedTree = true).assertIsDisplayed()
        assertFalse(label.textLayout().hasVisualOverflow)
        val text = label.getUnclippedBoundsInRoot()
        assertTrue(text.left >= row.left && text.right <= row.right && text.top >= row.top && text.bottom <= row.bottom)
        toggle.performClick().assertIsOn()
        click("lists_board_reduce_motion")
        assertTrue(config.boardArtworkColor)
        click("lists_panel_add")
        toggle.assertDoesNotExist()
        click("lists_panel_pick_back")
        click("lists_board_enabled")
        toggle.assertDoesNotExist()
        assertTrue(config.boardArtworkColor)
        click("lists_board_enabled")
        toggle.performScrollTo().assertIsOn().performClick().assertIsOff()
        assertFalse(config.boardArtworkColor)
        assertTrue(config.boardReduceMotion)
        assertEquals(6, writes)
    }

    @Test fun lists_artworkColorUsesLatestConfigAndKeepsSavedStateOnFailure() {
        config = config.copy(boardEnabled = true)
        val pending = mutableListOf<(LauncherConfig) -> LauncherConfig>()
        rule.setContent {
            LauncherTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ListsScreen(config, { pending += it }, { it }, { listOf("a", "b") })
                }
            }
        }
        val toggle = rule.onNodeWithTag("lists_board_artwork_color")
        toggle.performScrollTo().assertIsOff().performClick()
        val change = pending.single()
        val latest = config.copy(screenSets = listOf(ScreenSet("s", Slot.App("a"), Slot.Panel)),
            homeApps = listOf("b", "a"), panelApps = listOf("a"), dockApps = listOf("b"),
            panelView = PanelView.Sets, boardTab = BoardTab.Apps, boardLayout = BoardLayout(wide = true),
            lyricsEnabled = true, boardReduceMotion = true)
        val saved = latest.copy(boardArtworkColor = true)
        assertEquals(saved, change(latest))
        assertSame(saved, change(saved))
        val disabled = latest.copy(boardEnabled = false)
        assertSame(disabled, change(disabled))
        // 最初の保存は失敗し、再試行が成功したときだけ設定が届く。
        toggle.assertIsOff().performClick()
        assertEquals(2, pending.size)
        rule.runOnIdle { config = pending.last()(latest) }
        toggle.assertIsOn().performClick().assertIsOn()
        assertEquals(saved, config)
        assertEquals(3, pending.size)
        assertEquals(latest, pending.last()(saved))
    }

    @Test fun lists_dockSegmentsSaveAndManualReordersRemoves() {
        config = config.copy(dockApps = listOf("a", "b"))
        hostDock(emptyList(), true)
        click("lists_dock_mode_manual")
        assertEquals(DockMode.Manual, config.dockMode)
        click("lists_dock_down_a"); assertEquals(listOf("b", "a"), config.dockApps)
        click("lists_dock_up_a"); assertEquals(listOf("a", "b"), config.dockApps)
        click("lists_dock_remove_a"); assertEquals(listOf("b"), config.dockApps)
        click("lists_dock_mode_auto")
        assertEquals(DockMode.Auto, config.dockMode)
        assertEquals(5, writes)
    }
    @Test fun lists_dockAutoCountsFallbackAndFixedSettings() {
        config = config.copy(dockApps = listOf("b", "settings"))
        hostDock(listOf(com.gt8d.launcher.apps.FrequentApp("a", 7)), true)
        rule.onNodeWithTag("lists_dock_auto_row_a").assertExists()
        rule.onNodeWithText("7日で 7 回").assertExists()
        rule.onNodeWithTag("lists_dock_auto_row_b").assertExists()
        rule.onNodeWithText("記録なし").assertExists()
        rule.onNodeWithTag("lists_dock_auto_row_settings").assertDoesNotExist()
        rule.onNodeWithTag("lists_dock_settings_row").assertExists()
        rule.onNodeWithText("固定").assertExists()
        rule.onNodeWithTag("lists_dock_add").assertDoesNotExist()
        rule.onNodeWithTag("lists_dock_remove_b").assertDoesNotExist()
        rule.onNodeWithText("使用状況へのアクセスを許可すると、よく使うアプリが並びます").assertDoesNotExist()
    }
    @Test fun lists_dockPermissionNoticeOnlyWithoutPermission() {
        config = config.copy(dockApps = listOf("a"))
        var available by mutableStateOf(false)
        rule.setContent { LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            ListsScreen(config, update, { it }, { listOf("a") }, null, available, null)
        } } }
        rule.onNodeWithText("使用状況へのアクセスを許可すると、よく使うアプリが並びます").assertExists()
        rule.onNodeWithText("記録なし").assertExists()
        rule.onNodeWithTag("lists_dock_settings_row").assertDoesNotExist()
        rule.runOnIdle { available = true }
        rule.onNodeWithText("使用状況へのアクセスを許可すると、よく使うアプリが並びます").assertDoesNotExist()
        rule.onNodeWithText("記録なし").assertExists()
    }
    @Test fun lists_dockManualPickerExcludesSettings() {
        config = config.copy(dockMode = DockMode.Manual)
        hostDock(null, false)
        click("lists_dock_add")
        rule.onNodeWithTag("lists_dock_pick_settings").assertDoesNotExist()
        rule.onNodeWithTag("lists_dock_pick_a").assertExists()
    }
    @Test fun lists_addToDock_disabledAt4() {
        config = config.copy(dockMode = DockMode.Manual, dockApps = listOf("a", "b", "c", "d")); host(SettingsRoute.Lists)
        rule.onNodeWithTag("lists_dock_add").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("最大 4 個まで").assertExists()
        assertEquals(0, writes)
    }
    @Test fun lists_removeAndReorder_updatesImmediately() {
        config = config.copy(panelApps = listOf("a", "b"))
        host(SettingsRoute.Lists)
        rule.onNodeWithTag("lists_home_add").assertDoesNotExist()
        rule.onNodeWithTag("lists_panel_row_a").assertWidthIsAtLeast(Dims.MinTouch)
        listOf("up", "down", "remove").forEach {
            val node = rule.onNodeWithTag("lists_panel_${it}_a").performScrollTo().assertIsDisplayed()
                .assertWidthIsAtLeast(Dims.MinTouch).assertHeightIsAtLeast(Dims.MinTouch)
            val bounds = node.fetchSemanticsNode().boundsInRoot
            val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.left >= root.left && bounds.right <= root.right)
        }
        click("lists_panel_down_a"); assertEquals(listOf("b", "a"), config.panelApps)
        click("lists_panel_up_a"); assertEquals(listOf("a", "b"), config.panelApps)
        click("lists_panel_remove_a"); assertEquals(listOf("b"), config.panelApps)
        assertEquals(listOf("a", "b"), config.homeApps)
        assertEquals(3, writes)
    }
    @Test fun lists_idleChange_setsIdleApp() {
        host(SettingsRoute.Lists); click("lists_idle_change"); click("lists_idle_pick_b")
        assertEquals("b", config.idleApp); assertEquals(1, writes)
    }
    @Test fun lists_add_disablesDuplicates_andSaves() {
        config = config.copy(panelApps = listOf("a", "b"))
        host(SettingsRoute.Lists)
        rule.onNodeWithTag("lists_home_add").assertDoesNotExist()
        click("lists_panel_add")
        rule.onNodeWithTag("lists_panel_pick_a").assertIsNotEnabled()
        click("lists_panel_pick_c"); assertEquals(listOf("a", "b", "c"), config.panelApps)
        assertEquals(listOf("a", "b"), config.homeApps)
    }
    @Test fun lists_panel_addsTenAndDisablesRemainingCandidate() {
        val candidates = (1..11).map { "p$it" }
        rule.setContent { LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            ListsScreen(config, update, { it }, { candidates })
        } } }
        for (count in 1..10) {
            click("lists_panel_add")
            click("lists_panel_pick_p$count")
            assertEquals(candidates.take(count), config.panelApps)
        }
        rule.onNodeWithTag("lists_panel_add").performScrollTo().assertIsNotEnabled()
        assertEquals(10, writes)
        rule.runOnIdle { config = config.copy(panelApps = candidates.take(9)) }
        click("lists_panel_add")
        rule.runOnIdle { config = config.copy(panelApps = candidates.take(10)) }
        rule.onNodeWithTag("lists_panel_pick_p11").performScrollTo().assertIsNotEnabled()
    }
    @Test fun link_switchToFull_saves() {
        host(SettingsRoute.Link); click("link_mode_full")
        assertEquals(LinkMode.Chrome, config.link.mode); assertEquals(1, writes)
        rule.onNodeWithTag("link_mode_full").assertIsSelected()
    }
    private fun registerBrowser(pkg: String, label: String) {
        val pm = shadowOf(ApplicationProvider.getApplicationContext<Application>().packageManager)
        val component = ComponentName(pkg, "$pkg.Main")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            name = component.className; packageName = pkg; nonLocalizedLabel = label
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_VIEW).apply {
            addDataScheme("https"); addDataScheme("http")
        })
    }
    @Test fun link_chooseBrowser_saves() {
        registerBrowser("com.brave.browser", "Brave")
        host(SettingsRoute.Link)
        click("link_browser_com.brave.browser")
        assertEquals("com.brave.browser", config.link.browserPkg)
        assertEquals(1, writes)
        rule.onNodeWithTag("link_browser_com.brave.browser").assertIsSelected()
    }
    @Test fun link_missingBrowser_showsActual() {
        registerBrowser("com.android.chrome", "Chrome")
        config = config.copy(link = config.link.copy(browserPkg = "missing"))
        host(SettingsRoute.Link)
        rule.onNodeWithText("missing (入っていません)").assertExists()
        rule.onNodeWithText("実際に使うブラウザ: Chrome").assertExists()
        rule.onNodeWithTag("link_browser_com.android.chrome").assertIsNotSelected()
        assertEquals("missing", config.link.browserPkg)
        assertEquals(0, writes)
    }
    @Test fun link_noDomainSection() {
        host(SettingsRoute.Link)
        rule.onNodeWithText("Chrome に回すドメイン").assertDoesNotExist()
        rule.onNodeWithTag("link_domain_input").assertDoesNotExist()
        rule.onNodeWithTag("link_domain_add").assertDoesNotExist()
        rule.onNodeWithText("ブラウザが入っていません").assertExists()
        rule.onNodeWithTag("link_mode_split").assertIsSelected()
        assertEquals(0, writes)
    }
    @Test fun gesture_chooseWidth_saves() {
        host(SettingsRoute.Gesture); click("gesture_width_24")
        assertEquals(24, config.gesture.stripWidthPx); assertEquals(1, writes)
    }
    @Test fun gesture_unknownWidth_noneSelected() {
        config = config.copy(gesture = GestureConfig(stripWidthPx = 12, longPressMs = 600)); host(SettingsRoute.Gesture)
        listOf(24, 48, 72, 96).forEach { rule.onNodeWithTag("gesture_width_$it").assertIsNotSelected() }
        listOf(500, 750, 1000, 1500).forEach { rule.onNodeWithTag("gesture_longpress_$it").assertIsNotSelected() }
        assertEquals(12, config.gesture.stripWidthPx); assertEquals(600, config.gesture.longPressMs); assertEquals(0, writes)
    }
    @Test fun gesture_toggleGlow_saves() {
        host(SettingsRoute.Gesture); click("gesture_glow")
        assertFalse(config.gesture.glow); assertEquals(1, writes)
    }
    @Test fun gesture_chooseLongPress_saves() {
        host(SettingsRoute.Gesture); click("gesture_longpress_750")
        assertEquals(750, config.gesture.longPressMs); assertEquals(1, writes)
    }
    @Test fun boot_waitCar_isDisabled_withNote() {
        config = config.copy(boot = BootConfig(true)); host(SettingsRoute.Boot)
        rule.onNodeWithTag("boot_wait_car").assertIsNotEnabled().assertIsOn()
        rule.onNodeWithTag("boot_wait_car_note").assertTextEquals("車での確認の後に使えるようになります")
        assertTrue(config.boot.waitForCar); assertEquals(0, writes)
    }

    @Test fun autoSaveNote_onAllImmediateScreens_andListsPicker() {
        var route by mutableStateOf<SettingsRoute>(SettingsRoute.Gesture)
        rule.setContent { LauncherTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            when (route) {
                SettingsRoute.Gesture -> GestureScreen(config, update)
                SettingsRoute.Boot -> BootSettingsScreen(config, update)
                SettingsRoute.Link -> LinkScreen(config, update)
                SettingsRoute.Lists -> ListsScreen(config, update, { it }, { listOf("a") })
                else -> Unit
            }
        } } }
        listOf(SettingsRoute.Gesture, SettingsRoute.Boot, SettingsRoute.Link, SettingsRoute.Lists).forEach {
            rule.runOnIdle { route = it }
            rule.onNodeWithText("変更は自動で保存されます").performScrollTo().assertIsDisplayed()
        }
        click("lists_panel_add")
        rule.onNodeWithText("変更は自動で保存されます").performScrollTo().assertIsDisplayed()
    }
}
