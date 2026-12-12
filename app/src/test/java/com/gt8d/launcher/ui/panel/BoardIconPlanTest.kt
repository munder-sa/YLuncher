package com.gt8d.launcher.ui.panel

import com.gt8d.launcher.apps.FrequentApp
import com.gt8d.launcher.config.*
import org.junit.Assert.assertEquals
import org.junit.Test

class BoardIconPlanTest {
    private val panel = (1..MAX_PANEL_APPS + 1).map { "app$it" }
    private val config = LauncherConfig(
        screenSets = listOf(ScreenSet("pair", Slot.App("left"), Slot.App("right"))),
        homeApps = listOf("home"), panelApps = panel, dockApps = listOf("settings", "dock", "absent"),
        idleApp = "idle", dockMode = DockMode.Manual, boardEnabled = true,
    )
    private val common = setOf("dock", "settings")

    private fun plan(tab: BoardTab?, pkg: String? = "song", wide: Boolean = false) =
        initialIconPlan(config, PanelView.Sets, wide, pkg, null, common, "settings", tab)

    @Test fun idleAppIsNeededOnlyForTheIdleBoard() {
        val idle = plan(BoardTab.Board, null)
        assertEquals(common + "idle", idle.foreground)
        assertEquals(listOf("dock"), idle.dockPackages)
        assertEquals(panel.toSet() + setOf("absent", "home", "left", "right"), idle.background)
        val playing = plan(BoardTab.Board)
        assertEquals(common, playing.foreground)
        assertEquals(idle.background + setOf("idle", "song"), playing.background)
    }

    @Test fun appsWaitOnlyForTheDockAndSetsWaitForBothSlots() {
        val apps = plan(BoardTab.Apps)
        assertEquals(common, apps.foreground)
        assertEquals(panel.toSet() + setOf("absent", "home", "left", "right", "idle", "song"), apps.background)
        val sets = plan(BoardTab.Sets)
        assertEquals(common + setOf("left", "right"), sets.foreground)
        assertEquals(panel.toSet() + setOf("absent", "home", "idle", "song"), sets.background)
    }

    @Test fun onlyAppsAddsAllLaunchablePackagesAfterTheFirstFrame() {
        val launchable = common + panel + setOf("extra", "another")
        for (tab in listOf<BoardTab?>(null) + BoardTab.entries) {
            val actual = initialIconPlan(config, PanelView.Sets, false, "song", null, launchable,
                "settings", tab, launchable)
            val expected = plan(tab)
            assertEquals(expected.foreground, actual.foreground)
            assertEquals(expected.dockPackages, actual.dockPackages)
            val extra = if (tab == BoardTab.Apps) setOf("extra", "another") else emptySet()
            assertEquals(expected.background + extra, actual.background)
        }
    }

    @Test fun autoDockAndSettingsAreSharedAcrossTabs() {
        val ranked = (1..5).map { FrequentApp("often$it", 6 - it) }
        val dock = ranked.take(4).map { it.pkg }
        for (tab in BoardTab.entries) {
            val auto = initialIconPlan(config.copy(dockMode = DockMode.Auto), PanelView.Sets, false,
                "song", ranked, common + ranked.map { it.pkg }, "settings", tab)
            assertEquals(dock, auto.dockPackages)
            assertEquals(plan(tab).foreground - "dock" + dock, auto.foreground)
            assertEquals(plan(tab).background + setOf("dock", "often5"), auto.background)
        }
    }

    @Test fun optInDoesNotChangeLegacyOrHomePreparation() {
        assertEquals(common + setOf("left", "right"), plan(null).foreground)
        assertEquals(common + setOf("left", "right", "song") + panel.take(MAX_PANEL_APPS),
            plan(null, wide = true).foreground)
    }
}
