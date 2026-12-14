package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardTab
import com.gt8d.launcher.config.ScreenSet
import com.gt8d.launcher.config.Slot
import com.gt8d.launcher.split.PanelPlacement
import com.gt8d.launcher.ui.apps.AppListEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp")
class BoardPanelContentTest : BoardComposeTest() {
    private val events = mutableListOf<String>()
    private var tab by mutableStateOf(BoardTab.Board)
    private var width by mutableStateOf(506.dp)
    private var state by mutableStateOf(PanelState(
        now = null, idleApp = null, panelApps = (1..10).map { AppInfo("p$it", "$it", null, true) },
        dockApps = listOf(AppInfo("dock", "登録", null, true)), dockStatus = DockStatus(true, true),
        settingsApp = AppInfo("settings", "設定", null, true), showCar = true,
        needsPermission = true, missingPermissions = listOf(MissingPermission.Notification),
        sets = listOf(ScreenSet("pair", Slot.Panel, Slot.App("p1"))), currentSetIndex = 1,
        placement = PanelPlacement.Right,
    ))
    private val actions = PanelActions(
        onMediaAction = {}, onSeek = {}, onLaunch = { events += it }, onAdd = { events += "edit" },
        onHome = { events += "home" }, onCar = { events += "car" }, onSettings = { events += "settings" },
        onAppList = { events += "list" }, onAppListLongPress = { events += "long" },
        onOpenPermissions = { events += "permission" }, onOpenSet = { events += "set$it" },
        onNewSet = { events += "new" },
    )

    private fun panel(entries: List<AppListEntry> = (1..80).map { AppListEntry("p$it", "Main", "$it") }) = host {
        val grid = rememberLazyGridState()
        Box(Modifier.size(width, 641.dp)) {
            BoardPanelContent(state, actions, tab, { events += it.name; tab = it },
                apps = {
                    BoardAppsGrid(entries, state.panelApps.map { it.pkg }, grid, { null }) { events += it.pkg }
                }) {
                MusicBoard(state, actions, false, BoardControls(false, false, false, false, false), null)
            }
        }
    }

    // 図柄より上の走査線で灰色の両端を拾う。複数の背景が離れて残っていれば幅も合わない。
    private fun grayCenter(density: Density = rule.density): Float {
        val tabs = bounds("board_tabs")
        val y = tabs.top.toInt() + with(density) { 10.dp.roundToPx() }
        return rule.runOnIdle {
            val view = controller.get().findViewById<View>(android.R.id.content)
            val line = Bitmap.createBitmap(tabs.width.toInt(), 1, Bitmap.Config.ARGB_8888)
            try {
                view.draw(Canvas(line).apply { translate(-tabs.left, -y.toFloat()) })
                val gray = (0 until line.width).filter { line.getPixel(it, 0) == 0xFF353535.toInt() }
                assertTrue("灰色の選択背景がない", gray.isNotEmpty())
                assertEquals(gray.last() - gray.first() + 1, gray.size)
                tabs.left + (gray.first() + gray.last() + 1) / 2f
            } finally {
                line.recycle()
            }
        }
    }

    private fun nextFrame(change: () -> Unit) {
        rule.runOnIdle {
            change()
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun selectTab(entry: BoardTab) {
        val button = node("board_tab_${entry.name.lowercase()}")
        button.performSemanticsAction(SemanticsActions.OnClick)
        nextFrame { assertEquals(entry, tab) }
        button.assertIsSelected()
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onlyGrayBackgroundTravelsWhileRetappingAndRevertingSelection() {
        state = state.copy(placement = PanelPlacement.Left)
        panel()
        val dock = bounds("dock")
        val tabs = bounds("board_tabs")
        val body = bounds("music_board")
        val inset = with(rule.density) { 6.5.dp.toPx() }
        val board = bounds("board_tab_board").center.x + inset
        val apps = bounds("board_tab_apps").center.x
        val sets = bounds("board_tab_sets").center.x - inset
        assertEquals(board, grayCenter(), 1f)
        rule.mainClock.autoAdvance = false
        try {
            selectTab(BoardTab.Apps)
            node("music_board").assertDoesNotExist()
            assertEquals(body, bounds("board_apps_grid"))
            rule.mainClock.advanceTimeBy(48)
            val moving = grayCenter()
            assertTrue("$board < $moving < $apps", moving > board && moving < apps)
            node("board_app_p1/Main").performSemanticsAction(SemanticsActions.OnClick)
            selectTab(BoardTab.Sets)
            node("board_apps_grid").assertDoesNotExist()
            assertEquals(body, bounds("panel_sets"))
            node("panel_set_pair").performSemanticsAction(SemanticsActions.OnClick)
            val interrupted = grayCenter()
            assertTrue("$moving <= $interrupted < $apps", interrupted >= moving && interrupted < apps)
            rule.mainClock.advanceTimeBy(80)
            val onward = grayCenter()
            assertTrue("$apps < $onward < $sets", onward > apps && onward < sets)
            assertEquals(tabs, bounds("board_tabs"))
            assertEquals(dock, bounds("dock"))
            assertEquals(listOf("Apps", "p1", "Sets", "set1"), events)
            rule.mainClock.advanceTimeBy(80)
            assertEquals(sets, grayCenter(), 1f)
            // 保存できず親が選択を戻した場合もその値を追う。
            nextFrame { tab = BoardTab.Board }
            assertEquals(body, bounds("music_board"))
            rule.mainClock.advanceTimeBy(160)
            assertEquals(board, grayCenter(), 1f)
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun restoredTabResizeAndReducedMotionPlaceBackgroundImmediately() {
        tab = BoardTab.Sets
        rule.mainClock.autoAdvance = false
        try {
            panel()
            val inset = with(rule.density) { 6.5.dp.toPx() }
            assertEquals(bounds("board_tab_sets").center.x - inset, grayCenter(), 1f)
            nextFrame { tab = BoardTab.Apps }
            rule.mainClock.advanceTimeBy(48)
            assertTrue(grayCenter() > bounds("board_tab_apps").center.x)
            nextFrame { width = 390.dp }
            node("board_tabs").assertWidthIsEqualTo(289.dp)
            assertEquals(bounds("board_tab_apps").center.x, grayCenter(), 1f)
            nextFrame { tab = BoardTab.Board }
            rule.mainClock.advanceTimeBy(48)
            val board = bounds("board_tab_board").center.x + inset
            assertTrue(grayCenter() > board)
            nextFrame { state = state.copy(boardReduceMotion = true) }
            assertEquals(board, grayCenter(), 1f)
            selectTab(BoardTab.Sets)
            assertEquals(bounds("board_tab_sets").center.x - inset, grayCenter(), 1f)
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun densityChangeSnapsEvenWhenTabWidthInPixelsStaysTheSame() {
        var density by mutableStateOf(Density(1f))
        state = state.copy(needsPermission = false)
        host {
            CompositionLocalProvider(LocalDensity provides density) {
                // ドックと余白の101dpを除いた幅を405pxに固定する。
                Box(Modifier.size(101.dp + 405.dp / density.density, 480.dp)) {
                    BoardPanelContent(state, actions, tab, { tab = it }, apps = {}) {}
                }
            }
        }
        val widthPx = bounds("board_tabs").width
        rule.mainClock.autoAdvance = false
        try {
            nextFrame { tab = BoardTab.Sets }
            rule.mainClock.advanceTimeBy(48)
            assertTrue(grayCenter(density) < bounds("board_tab_sets").center.x - 6.5f)
            nextFrame { density = Density(2f) }
            assertEquals(widthPx, bounds("board_tabs").width, 0f)
            assertEquals(bounds("board_tab_sets").center.x - 13f, grayCenter(density), 1f)
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun equalTabsKeepPermissionsAndDockFixedWhileSwitchingAndScrolling() {
        panel()
        val dock = bounds("dock")
        val tabs = bounds("board_tabs")
        assertTrue(bounds("music_board").bottom < tabs.top)
        assertTrue(tabs.right < dock.left)
        val buttonWidth = tabs.width / 3f
        fun checkTab(name: String, label: String) {
            val tag = "board_tab_$name"
            node(tag).assertIsDisplayed().assertContentDescriptionEquals(label).assertHeightIsAtLeast(72.dp)
                .assertWidthIsAtLeast(72.dp).assertIsSelected()
            val insideTabs = hasAnyAncestor(hasTestTag("board_tabs"))
            rule.onAllNodes(insideTabs and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
                useUnmergedTree = true).assertCountEquals(0)
            for ((key, title) in listOf("board" to "ボード", "apps" to "アプリ", "sets" to "セット")) {
                val button = node("board_tab_$key").assertIsDisplayed()
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(title)))
                    .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Focused))
                if (key != name) button.assertIsNotSelected()
            }
            assertEquals(buttonWidth, bounds(tag).width, 1f)
            assertEquals(dock, bounds("dock"))
            assertEquals(tabs, bounds("board_tabs"))
            node("permission_banner").assertIsDisplayed().performClick()
        }
        node("board_tab_board").performClick()
        assertTrue(events.isEmpty())
        checkTab("board", "ボード")
        node("board_tab_apps").assertIsNotSelected().performClick()
        checkTab("apps", "アプリ")
        node("music_board").assertDoesNotExist()
        node("icon_pager").assertDoesNotExist()
        node("icon_pager_dots").assertDoesNotExist()
        node("icon_add").assertDoesNotExist()
        node("board_app_p10/Main").assertIsDisplayed().performClick()
        node("board_apps_grid").performScrollToIndex(79)
        node("board_app_p80/Main").assertIsDisplayed().performClick()
        assertEquals(dock, bounds("dock"))
        assertEquals(tabs, bounds("board_tabs"))
        assertTrue(bounds("permission_banner").bottom < bounds("board_apps_grid").top)
        assertTrue(bounds("board_apps_grid").bottom < tabs.top)
        node("board_tab_sets").performClick()
        checkTab("sets", "セット")
        node("icon_grid").assertDoesNotExist()
        node("board_apps_grid").assertDoesNotExist()
        node("panel_set_pair").assertIsSelected().performClick()
        node("panel_set_add").performClick()
        node("board_tab_apps").performClick()
        node("board_app_p80/Main").assertIsDisplayed()
        node("board_app_p1/Main").assertDoesNotExist()
        node("board_apps_grid").performScrollToIndex(0)
        node("board_app_p1/Main").assertIsDisplayed()
        node("board_tab_board").performClick()
        node("music_board").assertIsDisplayed()
        assertEquals(listOf("permission", "Apps", "permission", "p10", "p80",
            "Sets", "permission", "set1", "new", "Apps", "Board"), events)
    }

    @Test fun changingPlacementAndWidthMovesOnlyDockAndRetainsEveryAction() {
        panel()
        for (left in listOf(false, true)) {
            rule.runOnIdle {
                width = if (left) 766.dp else 506.dp
                state = state.copy(placement = if (left) PanelPlacement.Left else PanelPlacement.Right)
            }
            val tabs = bounds("board_tabs")
            val dock = bounds("dock")
            assertTrue(if (left) dock.right < tabs.left else tabs.right < dock.left)
            assertTrue(bounds("board_tab_board").right <= bounds("board_tab_apps").left)
            assertTrue(bounds("board_tab_apps").right <= bounds("board_tab_sets").left)
            assertTrue(bounds("board_weather").right < bounds("board_date").left)
            for (tag in listOf("dock_app_dock", "dock_settings", "dock_home", "dock_car", "dock_applist")) {
                node(tag).performScrollTo().assertIsDisplayed().performClick()
            }
            node("dock_applist").performTouchInput { longClick() }
            assertEquals(listOf("dock", "settings", "home", "car", "list", "long"), events)
            events.clear()
        }
    }

    @Test fun appsUseActualWidthAndStayLeftToRightWithEitherDock() {
        tab = BoardTab.Apps
        state = state.copy(needsPermission = false)
        panel()
        for (left in listOf(false, true)) {
            rule.runOnIdle {
                width = if (left) 390.dp else 491.dp
                state = state.copy(placement = if (left) PanelPlacement.Left else PanelPlacement.Right)
            }
            val grid = bounds("board_apps_grid")
            val dock = bounds("dock")
            assertTrue(if (left) dock.right < grid.left else grid.right < dock.left)
            node("board_apps_grid").assertWidthIsEqualTo(if (left) 289.dp else 390.dp)
                .assertHeightIsEqualTo(548.dp)
            val columns = if (left) 4 else 5
            val first = bounds("board_app_p1/Main")
            val last = bounds("board_app_p$columns/Main")
            assertEquals(first.top, last.top, 0f)
            assertTrue(first.right <= last.left)
            assertTrue(bounds("board_app_p${columns + 1}/Main").top > last.bottom)
        }
    }

    @Test fun emptyAppsShowGuidanceAndEmptySetsStillOfferCreation() {
        state = state.copy(sets = emptyList(), panelApps = emptyList(), needsPermission = false)
        panel(emptyList())
        node("permission_banner").assertDoesNotExist()
        node("music_board").assertWidthIsEqualTo(405.dp)
        node("board_tab_apps").performClick()
        rule.onNodeWithText("起動できるアプリがありません").assertIsDisplayed()
        node("icon_add").assertDoesNotExist()
        node("board_apps_grid").assertDoesNotExist()
        node("board_tab_sets").performClick()
        node("panel_set_add").assertIsDisplayed().performClick()
        assertEquals(listOf("Apps", "Sets", "new"), events)
    }
}
