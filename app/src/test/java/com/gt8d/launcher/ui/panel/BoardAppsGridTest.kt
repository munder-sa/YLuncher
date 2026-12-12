package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.MAX_PANEL_APPS
import com.gt8d.launcher.ui.apps.AppListEntry
import com.gt8d.launcher.ui.layout.OneLineKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w900dp-h1000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class BoardAppsGridTest : BoardComposeTest() {
    private val all = (1..100).map { AppListEntry("p$it", "Main", "長いアプリ名 $it") }
    private var entries by mutableStateOf(all)
    private var width by mutableStateOf(390.dp)
    private val launches = mutableListOf<AppListEntry>()

    private fun grid(height: Int) = host {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
            Box(Modifier.size(width, height.dp)) {
                BoardAppsGrid(entries, emptyList(), rememberLazyGridState(), { null }) { launches += it }
            }
        }
    }

    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    @Test fun registrationOrdersAllTargetsWithoutTruncatingOrRepeatingComponents() {
        val pinned = all.take(MAX_PANEL_APPS + 2).reversed()
        val packages = pinned.map { it.pkg } + listOf("absent", pinned.first().pkg)
        val other = all.first().copy(cls = "Other")
        val input = all + other + all.first().copy(label = "重複")
        val expected = pinned + other + all.drop(pinned.size)
        assertEquals(expected, boardAppEntries(input, packages))
        assertEquals(all + other, boardAppEntries(input, emptyList()))
        assertTrue(boardAppEntries(emptyList(), packages).isEmpty())
    }

    @Test fun missingIdentifiersAreSkippedAndBlankLabelUsesPackageName() {
        val valid = AppListEntry("sample", "Start", " ")
        entries = listOf(valid.copy(pkg = ""), valid.copy(cls = " "), valid)
        grid(116)
        node("board_app_/Start").assertDoesNotExist()
        node("board_app_sample/ ").assertDoesNotExist()
        node("board_app_sample/Start").assertTextEquals("sample").performClick()
        assertEquals(listOf(valid), launches)
    }

    @Test fun boundariesDistributeActualWidthAndKeepThreeOrMoreRowsReadable() {
        grid(480)
        for ((dpWidth, columns) in listOf(320 to 4, 359 to 4, 360 to 5, 390 to 5, 431 to 5, 432 to 6, 600 to 8)) {
            update { width = dpWidth.dp }
            val area = bounds("board_apps_grid")
            val first = bounds("board_app_p1/Main")
            assertEquals(area.top, first.top, 0f)
            var edge = area.left
            for (index in 1..columns) {
                val tag = "board_app_p$index/Main"
                node(tag).assertIsDisplayed().assertHasClickAction()
                    .assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
                val cell = bounds(tag)
                assertEquals(first.top, cell.top, 0f)
                assertEquals(area.width / columns, cell.width, 1f)
                assertEquals(edge, cell.left, 0f)
                edge = cell.right
            }
            assertEquals(area.right, edge, 0f)
            val second = bounds("board_app_p${columns + 1}/Main")
            val third = bounds("board_app_p${2 * columns + 1}/Main")
            assertEquals(first.left, second.left, 0f)
            assertTrue(second.top > first.bottom)
            assertTrue(third.top > second.bottom && third.bottom <= area.bottom)
        }
        rule.onNode(hasText(all.first().label) and SemanticsMatcher.expectValue(OneLineKey, true),
            useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun shortGridReachesLastRowAndReflectsRemovalAndReinstallation() {
        grid(116)
        node("board_apps_grid").assertHeightIsEqualTo(116.dp)
        node("board_app_p1/Main").assertIsDisplayed()
        node("board_app_p100/Main").assertDoesNotExist()
        node("board_apps_grid").performTouchInput { swipeUp() }
        val scroll = node("board_apps_grid").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue(scroll.value() > 0f)
        node("board_apps_grid").performScrollToIndex(99)
        node("board_app_p100/Main").assertIsDisplayed().performClick()
        node("board_app_p1/Main").assertDoesNotExist()
        update { entries = all.take(2) }
        node("board_app_p100/Main").assertDoesNotExist()
        node("board_app_p1/Main").assertIsDisplayed().performClick()
        update { entries = emptyList() }
        rule.onNodeWithText("起動できるアプリがありません").assertIsDisplayed()
        val replacement = all.last().copy(cls = "New", label = "更新")
        update { entries = all.take(2) + replacement }
        node("board_app_p100/New").assertIsDisplayed().assertTextEquals("更新").performClick()
        assertEquals(listOf(all.last(), all.first(), replacement), launches)
    }
}
