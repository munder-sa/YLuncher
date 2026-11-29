package com.gt8d.launcher.ui.panel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.runtime.snapshots.Snapshot
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.config.PanelView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.gt8d.launcher.media.NowPlaying
import com.gt8d.launcher.ui.theme.LauncherTheme
import com.gt8d.launcher.weather.CurrentWeather
import com.gt8d.launcher.weather.RainOutlook
import com.gt8d.launcher.weather.WeatherIcon
import com.gt8d.launcher.weather.WeatherState
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class PanelContentTest {
    @Test fun panel_pageSurvivesViewSwitchAndVerticalSwipe() {
        var state by mutableStateOf(PanelState(null, null, { 0L },
            (1..10).map { AppInfo("p$it", "$it", null, true) }, emptyList(),
            DockStatus(true, null), false, false))
        val launches = mutableListOf<String>()
        rule.setContent { LauncherTheme { Box(Modifier.size(516.dp, 320.dp)) {
            PanelContent(state, emptyActions().copy(onLaunch = { launches.add(it) },
                onSelectView = { state = state.copy(view = it) }))
        } } }
        rule.onNodeWithTag("icon_pager").performScrollTo().performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithTag("icon_pager_dots").assertContentDescriptionEquals("ページ 2/2")
        rule.onNodeWithTag("icon_p9").performScrollTo().performClick()
        assertEquals(listOf("p9"), launches)
        rule.onNodeWithTag("panel_view_sets").performClick()
        rule.onNodeWithTag("panel_view_apps").performClick()
        rule.onNodeWithTag("icon_pager_dots").assertContentDescriptionEquals("ページ 2/2")
        val vertical = hasScrollAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
            hasAnyDescendant(hasTestTag("icon_grid"))
        fun position() = rule.onNode(vertical).fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()
        rule.onNodeWithTag("icon_pager_dots").performScrollTo()
        val before = position()
        rule.onNodeWithTag("icon_pager").performTouchInput { swipeDown() }
        rule.waitForIdle()
        assertTrue(position() < before)
        rule.onNodeWithTag("icon_pager_dots").assertContentDescriptionEquals("ページ 2/2")
    }
    @Test fun panel_missingPermissions_textAndCallback() {
        var missing by mutableStateOf(listOf(MissingPermission.Notification))
        var opened = 0
        rule.setContent {
            LauncherTheme {
                PanelContent(PanelState(null, null, { 0L }, emptyList(), emptyList(),
                    DockStatus(true, null), false, missing.isNotEmpty(), missingPermissions = missing),
                    emptyActions { opened++ })
            }
        }
        val cases = listOf(
            listOf(MissingPermission.Notification) to "再生情報の表示に許可が必要です",
            listOf(MissingPermission.Overlay) to "画面の端の操作に許可が必要です",
            listOf(MissingPermission.UsageStats) to "アプリの切り替えの検知に許可が必要です",
            listOf(MissingPermission.Overlay, MissingPermission.UsageStats) to "許可が 2 件足りません",
        )
        for ((permissions, text) in cases) {
            rule.runOnIdle { missing = permissions; Snapshot.sendApplyNotifications() }
            rule.onNodeWithText(text).assertIsDisplayed()
        }
        rule.onNodeWithTag("permission_banner").performClick()
        assertEquals(1, opened)
        rule.runOnIdle { missing = emptyList(); Snapshot.sendApplyNotifications() }
        rule.onNodeWithTag("permission_banner").assertDoesNotExist()
    }

    private fun assertDockSide(left: Boolean) {
        val dock = rule.onNodeWithTag("dock").getBoundsInRoot()
        val content = rule.onNodeWithTag("panel_view_segment").getBoundsInRoot()
        if (left) assertTrue(dock.right <= content.left)
        else assertTrue(dock.left >= content.right)
    }

    @Test fun leftPlacement_dockOnLeft() {
        var placement by mutableStateOf<PanelPlacement?>(PanelPlacement.Left)
        rule.setContent {
            LauncherTheme {
                Box(Modifier.size(516.dp, 400.dp)) {
                    PanelContent(PanelState(null, null, { 0L }, emptyList(), emptyList(),
                        DockStatus(true, null), false, false, placement = placement), emptyActions())
                }
            }
        }
        assertDockSide(true)
        for (p in listOf(PanelPlacement.Right, null)) {
            rule.runOnIdle { placement = p; Snapshot.sendApplyNotifications() }
            assertDockSide(false)
        }
    }

    @Test fun placementChange_keepsState() = checkPlacementState(PanelView.Sets)
    @Test fun placementChange_keepsAppsState() = checkPlacementState(PanelView.Apps)

    private fun checkPlacementState(view: PanelView) {
        var state by mutableStateOf(PanelState(null, null, { 0L },
            (1..5).map { AppInfo("a$it", "App $it", null, true) }, emptyList(),
            DockStatus(true, null), false, true, placement = PanelPlacement.Left,
            sets = (1..20).map { com.gt8d.launcher.config.ScreenSet("s$it",
                com.gt8d.launcher.config.Slot.App("a$it"), com.gt8d.launcher.config.Slot.Panel) }))
        rule.setContent {
            LauncherTheme {
                Box(Modifier.size(516.dp, 320.dp)) {
                    PanelContent(state, emptyActions().copy(onSelectView = {
                        state = state.copy(view = it)
                        Snapshot.sendApplyNotifications()
                    }))
                }
            }
        }
        val segment = if (view == PanelView.Sets) "panel_view_sets" else "panel_view_apps"
        rule.onNodeWithTag(segment).performClick().assertIsSelected()
        if (view == PanelView.Sets) rule.onNodeWithTag("panel_set_s10").performScrollTo()
        else rule.onNodeWithTag("icon_add").performScrollTo()
        fun positions() = rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.VerticalScrollAxisRange].value()
        }
        val before = positions()
        assertTrue(before.any { it > 0f })
        assertDockSide(true)
        rule.runOnIdle { state = state.copy(placement = PanelPlacement.Right); Snapshot.sendApplyNotifications() }
        assertDockSide(false)
        rule.onNodeWithTag(segment).assertIsSelected()
        assertEquals(before, positions())
    }

    @Test fun panel_viewSegment_defaultsAndSelection() {
        val selections = mutableListOf<com.gt8d.launcher.config.PanelView>()
        rule.setContent {
            LauncherTheme {
                Box(Modifier.size(516.dp, 800.dp)) {
                    PanelContent(PanelState(null, null, { 0L }, emptyList(), emptyList(),
                        DockStatus(true, null), false, false),
                        emptyActions().copy(onSelectView = { selections.add(it) }))
                }
            }
        }
        rule.onNodeWithTag("panel_view_segment").assertIsDisplayed().assertHeightIsEqualTo(48.dp)
        rule.onNodeWithTag("panel_view_apps").assertIsSelected().performClick()
        assertTrue(selections.isEmpty())
        rule.onNodeWithTag("media_card").assertExists()
        rule.onNodeWithTag("icon_grid").assertExists()
        for (tag in listOf("panel_view_apps", "panel_view_sets")) {
            val bounds = rule.onNodeWithTag(tag).getBoundsInRoot()
            assertTrue(bounds.width >= 72.dp && bounds.height == 48.dp)
        }
        rule.onNodeWithTag("panel_view_sets").performClick()
        assertEquals(listOf(com.gt8d.launcher.config.PanelView.Sets), selections)
    }

    @Test fun panel_sets_cardsAndCallbacks() {
        val opened = mutableListOf<Int>()
        var added = 0
        var selected = 0
        val sets = (1..3).map {
            com.gt8d.launcher.config.ScreenSet("s$it", com.gt8d.launcher.config.Slot.App("a$it"),
                com.gt8d.launcher.config.Slot.Panel)
        }
        rule.setContent {
            LauncherTheme {
                Box(Modifier.size(360.dp, 400.dp)) {
                    PanelContent(PanelState(null, null, { 0L }, emptyList(), emptyList(),
                        DockStatus(true, null), false, true,
                        view = com.gt8d.launcher.config.PanelView.Sets, sets = sets),
                        emptyActions().copy(onOpenSet = { opened.add(it) }, onNewSet = { added++ },
                            onSelectView = { selected++ }))
                }
            }
        }
        rule.onNodeWithTag("panel_view_sets").assertIsSelected().performClick()
        assertEquals(0, selected)
        rule.onNodeWithTag("media_card").assertDoesNotExist()
        rule.onNodeWithTag("icon_grid").assertDoesNotExist()
        rule.onNodeWithTag("panel_sets").assertIsDisplayed()
        rule.onNodeWithTag("home_sets").assertDoesNotExist()
        rule.onAllNodes(hasTestTag("home_set_s1")).assertCountEquals(0)
        rule.onNodeWithTag("permission_banner").assertIsDisplayed()
        val banner = rule.onNodeWithTag("permission_banner").getBoundsInRoot()
        for (i in 1..3) rule.onNodeWithTag("panel_set_s$i").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(rule.onNodeWithTag("permission_banner").getBoundsInRoot().top < banner.top)
        rule.onNodeWithTag("permission_banner").performScrollTo().assertIsDisplayed()
        assertEquals(banner, rule.onNodeWithTag("permission_banner").getBoundsInRoot())
        assertEquals(listOf(1, 2, 3), opened)
        rule.onNodeWithTag("panel_set_add").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, added)
    }

    @Test
    fun narrowPanelKeepsClockAndHidesWeatherThatWouldBeClipped() {
        val weather = WeatherState(CurrentWeather(WeatherIcon.RAIN, 12.0, 91),
            RainOutlook.StopsIn(20, listOf(.6, 0.0, 0.0, 0.0, 0.0, 0.0)))
        rule.setContent { LauncherTheme {
            Box(Modifier.size(270.dp, 600.dp)) {
                PanelContent(PanelState(null, null, panelApps = emptyList(), dockApps = emptyList(),
                    dockStatus = DockStatus(true, null), showCar = false, needsPermission = false,
                    weather = weather), emptyActions())
            }
        } }
        rule.onNodeWithTag("clock").assertIsDisplayed()
        rule.onNodeWithTag("weather_badge").assertIsNotDisplayed()
    }

    @Test
    fun panel_clockShownWhileIdleAndPlaying() {
        var now by mutableStateOf<NowPlaying?>(null)
        rule.setContent {
            LauncherTheme {
                PanelContent(
                    PanelState(now, null, { 0L }, emptyList(), emptyList(), DockStatus(true, null), false, false),
                    emptyActions(),
                )
            }
        }
        rule.onNodeWithTag("clock").assertIsDisplayed()
        rule.runOnIdle {
            now = NowPlaying("music", "曲名", "歌手", null, 180000L, true, true)
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        rule.onNodeWithTag("clock").assertIsDisplayed()
    }

    @Test
    fun panel_narrowShortWithFavorite_allControlsReachable() {
        val events = mutableListOf<String>()
        val seeks = mutableListOf<Long>()
        rule.setContent {
            LauncherTheme {
                Box(Modifier.size(516.dp, 400.dp)) {
                    PanelContent(
                        PanelState(
                            NowPlaying("music", "Song", "Artist", null, 200000L, true, true),
                            null, { 50000L },
                            (1..5).map { AppInfo("panel$it", "Panel $it", null, true) },
                            (1..4).map { AppInfo("dock$it", "Dock $it", null, true) },
                            DockStatus(true, true), true, true,
                        ),
                        PanelActions(
                            onMediaAction = { events.add(it.name) },
                            onSeek = { seeks.add(it) }, onLaunch = { events.add(it) },
                            onAdd = { events.add("add") }, onHome = { events.add("home") },
                            onCar = { events.add("car") },
                            onAppList = { events.add("applist") }, onAppListLongPress = {},
                            onOpenPermissions = { events.add("permission") },
                        ),
                    )
                }
            }
        }
        val targets = listOf(
            "permission_banner" to "permission", "progress" to "seek",
            "btn_prev" to "Prev", "btn_playpause" to "Pause", "btn_next" to "Next",
            "btn_favorite" to "Favorite",
        ) + (1..5).map { "icon_panel$it" to "panel$it" } +
            listOf("icon_add" to "add") + (1..4).map { "dock_app_dock$it" to "dock$it" } +
            listOf("dock_home" to "home", "dock_car" to "car", "dock_applist" to "applist")
        rule.onNodeWithTag("dock_split").assertDoesNotExist()
        for ((tag, expected) in targets) {
            val node = rule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
            val bounds = node.getBoundsInRoot()
            val minWidth = when {
                tag.startsWith("dock_") || tag.startsWith("btn_") -> 64.dp
                tag.startsWith("icon_") -> 80.dp
                else -> 72.dp
            }
            val minHeight = if (tag == "progress") 88.dp else minWidth
            assertTrue("$tag width", bounds.width >= minWidth)
            assertTrue("$tag height", bounds.height >= minHeight)
            assertTrue("$tag left", bounds.left >= 0.dp)
            assertTrue("$tag right", bounds.right <= 516.dp)
            if (tag == "progress") {
                node.performTouchInput {
                    down(center); moveTo(Offset(width - 1f, centerY))
                }
                rule.runOnIdle { assertEquals(emptyList<Long>(), seeks) }
                node.performTouchInput { up() }
                rule.runOnIdle { assertEquals(listOf(200000L), seeks) }
            } else {
                val count = events.size
                node.performTouchInput { down(center); up() }
                rule.runOnIdle {
                    assertEquals(count + 1, events.size)
                    assertEquals(expected, events.last())
                }
            }
        }
    }

    @get:Rule(order = 0)
    val registerActivityRule = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers("w1280dp-h800dp")
            val app = ApplicationProvider.getApplicationContext<Application>()
            val shadowPm = Shadows.shadowOf(app.packageManager)
            val cn = ComponentName(app.packageName, ComponentActivity::class.java.name)
            shadowPm.addOrUpdateActivity(
                ActivityInfo().apply {
                    name = cn.className
                    packageName = cn.packageName
                },
            )
            shadowPm.addIntentFilterForActivity(
                cn,
                IntentFilter(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                },
            )
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun emptyActions(
        onOpenPermissions: () -> Unit = {},
    ) = PanelActions(
        onMediaAction = {},
        onSeek = {},
        onLaunch = {},
        onAdd = {},
        onHome = {},
        onCar = {},
        onAppList = {},
        onAppListLongPress = {},
        onOpenPermissions = onOpenPermissions,
    )

    @Test
    fun panel_needsPermission_showsBanner() {
        var needsPermission by mutableStateOf(true)
        var permissionsOpened = false

        rule.setContent {
            LauncherTheme {
                Box(modifier = Modifier.size(576.dp, 800.dp)) {
                    PanelContent(
                        state = PanelState(
                            now = null,
                            idleApp = null,
                            position = { 0L },
                            panelApps = emptyList(),
                            dockApps = emptyList(),
                            dockStatus = DockStatus(wifiOn = true, bluetoothOn = null),
                            showCar = false,
                            needsPermission = needsPermission,
                        ),
                        actions = emptyActions(
                            onOpenPermissions = { permissionsOpened = true },
                        ),
                    )
                }
            }
        }

        rule.onNodeWithTag("permission_banner").assertIsDisplayed()
        rule.onNodeWithText("許可が必要").assertIsDisplayed()
        val bannerBounds = rule.onNodeWithTag("permission_banner").getBoundsInRoot()
        assertTrue("permission_banner width >= 72.dp", bannerBounds.width >= 72.dp)
        assertTrue("permission_banner height >= 72.dp", bannerBounds.height >= 72.dp)
        rule.onNodeWithTag("permission_banner").performClick()
        assertTrue(permissionsOpened)

        needsPermission = false
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.waitForIdle()
        rule.onNodeWithTag("permission_banner").assertDoesNotExist()
    }

    @Test
    fun panel_narrowWidth_noOverflow() {
        val panelApps = (1..5).map { i ->
            AppInfo(
                pkg = "com.example.panel$i",
                label = "Panel $i",
                icon = null,
                installed = true,
            )
        }
        val dockApps = (1..4).map { i ->
            AppInfo(
                pkg = "com.example.dock$i",
                label = "Dock $i",
                icon = null,
                installed = true,
            )
        }
        rule.setContent {
            LauncherTheme {
                Box(modifier = Modifier.size(516.dp, 800.dp)) {
                    PanelContent(
                        state = PanelState(
                            now = NowPlaying(
                                pkg = "com.apple.android.music",
                                title = "Narrow Width Song",
                                artist = "Artist",
                                artwork = null,
                                durationMs = 200_000L,
                                playing = true,
                                hasFavorite = false,
                            ),
                            idleApp = null,
                            position = { 50_000L },
                            panelApps = panelApps,
                            dockApps = dockApps,
                            dockStatus = DockStatus(wifiOn = true, bluetoothOn = true),
                            showCar = false,
                            needsPermission = false,
                        ),
                        actions = emptyActions(),
                    )
                }
            }
        }

        rule.onNodeWithTag("dock_split").assertDoesNotExist()
        val requiredTags = listOf(
            "dock_home",
            "dock_applist",
            "icon_add",
            "btn_prev",
            "btn_playpause",
            "btn_next",
        )
        for (tag in requiredTags) {
            val node = rule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.getBoundsInRoot()
            val size = if (tag == "icon_add") 80.dp else 64.dp
            assertEquals("$tag width", size, bounds.width)
            assertEquals("$tag height", size, bounds.height)
            assertTrue("$tag right (${bounds.right}) > 516.dp", bounds.right <= 516.dp)
        }
    }

    @Test
    fun panel_limitsPanelAppsTo10() {
        val panelApps = (1..11).map { i ->
            AppInfo(
                pkg = "com.example.panel$i",
                label = "Panel $i",
                icon = null,
                installed = true,
            )
        }
        rule.setContent {
            LauncherTheme {
                Box(modifier = Modifier.size(516.dp, 800.dp)) {
                    PanelContent(
                        state = PanelState(
                            now = null,
                            idleApp = null,
                            position = { 0L },
                            panelApps = panelApps,
                            dockApps = emptyList(),
                            dockStatus = DockStatus(wifiOn = true, bluetoothOn = null),
                            showCar = false,
                            needsPermission = false,
                        ),
                        actions = emptyActions(),
                    )
                }
            }
        }

        for (i in 1..8) {
            rule.onNodeWithTag("icon_com.example.panel$i").assertIsDisplayed()
        }
        rule.onNodeWithTag("icon_pager").performScrollTo().performTouchInput { swipeLeft() }
        rule.waitForIdle()
        for (i in 9..10) rule.onNodeWithTag("icon_com.example.panel$i").assertIsDisplayed()
        rule.onNodeWithTag("icon_com.example.panel11").assertDoesNotExist()
        rule.onNodeWithTag("icon_add").assertIsDisplayed()
    }
}
