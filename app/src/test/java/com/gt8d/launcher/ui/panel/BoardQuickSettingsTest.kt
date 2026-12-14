package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.ui.layout.textLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class BoardQuickSettingsTest : BoardComposeTest() {
    private var visible by mutableStateOf(true)
    private var leftDock by mutableStateOf(false)
    private var reduced by mutableStateOf(false)
    private var lyrics by mutableStateOf<Boolean?>(true)
    private var artwork by mutableStateOf<Boolean?>(false)
    private var width by mutableStateOf(405.dp)
    private var height by mutableStateOf(240.dp)
    private var scale by mutableStateOf(1f)
    private val events = mutableListOf<String>()
    private val surface = "board_quick_settings"

    private fun quick() = host {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, scale),
            LocalLayoutDirection provides if (leftDock) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Box(Modifier.size(width, height).testTag("frame")) {
                Box(Modifier.matchParentSize().background(Color.White).clickable { events += "back" })
                BoardQuickSettings(
                    visible, leftDock, reduced, lyrics, artwork,
                    onLyrics = { events += "lyrics" }, onArtworkColor = { events += "color" },
                    onReduceMotion = { events += "motion" }, onSettings = { events += "settings" },
                    modifier = Modifier.testTag("quick_slot"),
                )
            }
        }
    }

    private fun button(label: String) = rule.onNodeWithText(label).assertTextEquals(label)
        .assertHasClickAction().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))

    @Test fun onlyAvailableActionsAreReadAndSelectionComesFromCaller() {
        quick()
        button("歌詞").assertIsSelected().performTouchInput { click() }
        button("曲の色").assertIsNotSelected().performClick()
        button("設定").assert(!SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        rule.onNodeWithText("動きを減らす").assertDoesNotExist()
        button("歌詞").assertIsSelected()
        rule.runOnIdle { lyrics = false; artwork = true }
        button("歌詞").assertIsNotSelected()
        button("曲の色").assertIsSelected()
        rule.runOnIdle { lyrics = null }
        rule.onNodeWithText("歌詞").assertDoesNotExist()
        button("曲の色").performTouchInput { click() }
        rule.runOnIdle { lyrics = true; artwork = null }
        rule.onNodeWithText("歌詞").assertDoesNotExist()
        rule.onNodeWithText("曲の色").assertDoesNotExist()
        button("動きを減らす").assertIsNotSelected().performTouchInput { click() }
        rule.runOnIdle { reduced = true }
        button("動きを減らす").assertIsSelected()
        button("設定").performTouchInput { click() }
        rule.runOnIdle {
            assertEquals(listOf("lyrics", "color", "settings", "color", "motion", "settings"), events)
        }
    }

    @Test fun onlySelectedButtonsUseWhiteAndColorsFollowParentChanges() {
        quick()
        fun background(label: String): Int {
            val rect = button(label).fetchSemanticsNode().boundsInRoot
            return pixelAt(rect.center.x, rect.top + with(rule.density) { 8.dp.toPx() })
        }
        assertEquals(0xFFFFFFFF.toInt(), background("歌詞"))
        assertEquals(0xFF2A2931.toInt(), background("曲の色"))
        assertEquals(0xFF2A2931.toInt(), background("設定"))
        rule.runOnIdle { lyrics = false; artwork = true }
        assertEquals(0xFF2A2931.toInt(), background("歌詞"))
        assertEquals(0xFFFFFFFF.toInt(), background("曲の色"))
    }

    @Test fun fullWidthEqualTargetsAndUncutTextKeepTheirOrderWithEitherDock() {
        quick()
        fun check(vararg labels: String) {
            val slot = node("quick_slot").assertWidthIsEqualTo(width).getUnclippedBoundsInRoot()
            val area = bounds(surface)
            assertEquals(bounds("quick_slot"), area)
            with(rule.density) { assertTrue(area.height in 88.dp.toPx()..96.dp.toPx()) }
            val items = labels.map { label ->
                val target = button(label).assertWidthIsAtLeast(72.dp).assertHeightIsAtLeast(72.dp)
                val rect = target.checkInside(slot)
                val text = rule.onNodeWithText(label, useUnmergedTree = true)
                text.checkInside(rect)
                val layout = text.textLayout()
                val detail = "$label width=$width scale=$scale leftDock=$leftDock target=$rect " +
                    "text=${layout.size} paragraph=${layout.multiParagraph.width}x${layout.multiParagraph.height}"
                assertFalse(detail, layout.hasVisualOverflow)
                if (label == "動きを減らす") assertTrue(detail, layout.lineCount in 1..2)
                else assertEquals(detail, 1, layout.lineCount)
                target.fetchSemanticsNode().boundsInRoot
            }
            items.zipWithNext { a, b ->
                assertTrue(a.right < b.left)
                assertEquals(a.width, b.width, 1f)
                assertEquals(a.top, b.top, 0f)
                assertEquals(a.bottom, b.bottom, 0f)
            }
        }
        for (w in listOf(289, 360, 405, 430, 600)) for (font in listOf(1f, 1.3f)) {
            for (left in listOf(true, false)) {
                rule.runOnIdle {
                    width = w.dp
                    scale = font
                    leftDock = left
                    artwork = false
                    lyrics = true
                }
                check("歌詞", "曲の色", "設定")
                rule.runOnIdle { lyrics = null }
                check("曲の色", "設定")
                rule.runOnIdle { artwork = null }
                check("動きを減らす", "設定")
            }
        }
    }

    @Test fun narrowAndShortSlotScrollsToTheLastActionAndBack() {
        width = 128.dp
        height = 84.dp
        scale = 1.3f
        quick()
        node("quick_slot").assertHeightIsEqualTo(height)
        for (label in listOf("設定", "曲の色", "歌詞")) {
            button(label).performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(72.dp)
                .assertHeightIsAtLeast(72.dp).performTouchInput { click() }
        }
        rule.runOnIdle { assertEquals(listOf("settings", "color", "lyrics"), events) }
    }

    @Test fun paddingAndGapsBlockOnlyTheCoveredArea() {
        quick()
        val frame = bounds("frame")
        val area = bounds("quick_slot")
        val first = button("歌詞").fetchSemanticsNode().boundsInRoot
        val middle = button("曲の色").fetchSemanticsNode().boundsInRoot
        val last = button("設定").fetchSemanticsNode().boundsInRoot
        node("frame").performTouchInput {
            click(area.topLeft - frame.topLeft + Offset(1f, 1f))
            click(Offset((first.right + middle.left) / 2, middle.center.y) - frame.topLeft)
            click(Offset((middle.right + last.left) / 2, middle.center.y) - frame.topLeft)
            click(area.bottomRight - frame.topLeft - Offset(2f, 2f))
        }
        rule.runOnIdle { assertTrue(events.isEmpty()) }
        node("frame").performTouchInput {
            click(first.topLeft - frame.topLeft + Offset(2f, 2f))
            click(last.bottomRight - frame.topLeft - Offset(2f, 2f))
        }
        rule.runOnIdle {
            assertEquals(listOf("lyrics", "settings"), events)
            events.clear()
        }
        node("frame").performTouchInput { click(Offset(centerX, height - 2f)) }
        rule.runOnIdle { assertEquals(listOf("back"), events) }
    }

    private fun frame(change: () -> Unit) {
        rule.runOnIdle {
            change()
            Snapshot.sendApplyNotifications()
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun pixelAt(x: Float, y: Float): Int = rule.runOnIdle {
        val view = controller.get().findViewById<View>(android.R.id.content)
        val pixel = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        try {
            view.draw(Canvas(pixel).apply { translate(-x, -y) })
            pixel.getPixel(0, 0)
        } finally {
            pixel.recycle()
        }
    }

    // 白い背面に重なる上余白を採色し、位置と同時に透明度も変わることを調べる。
    private fun paddingRed(): Int {
        val slot = bounds("frame")
        val y = slot.top + with(rule.density) { 5.dp.toPx() }
        return android.graphics.Color.red(pixelAt(slot.center.x, y))
    }

    @Test fun slidesAndFadesFromDockWithinFixedSlotAndBlocksTapsUntilGone() {
        visible = false
        quick()
        node("quick_slot").assertDoesNotExist()
        rule.mainClock.autoAdvance = false
        try {
            for (left in listOf(false, true)) {
                frame { leftDock = left; visible = true }
                val slot = bounds("quick_slot")
                fun shift(): Float {
                    val moving = bounds(surface)
                    assertEquals(slot.top, moving.top, 0f)
                    return if (left) slot.right - moving.right else moving.left - slot.left
                }
                val distance = with(rule.density) { 12.dp.toPx() }
                assertEquals(distance, shift(), 1f)
                rule.onNodeWithText("設定").assertDoesNotExist()
                val hidden = paddingRed()
                rule.mainClock.advanceTimeBy(64)
                assertTrue(shift() > 0f && shift() < distance)
                val opening = paddingRed()
                rule.mainClock.advanceTimeBy(80)
                assertTrue(shift() > 0f)
                rule.mainClock.advanceTimeBy(32)
                assertEquals(0f, shift(), 0f)
                val shown = paddingRed()
                assertTrue(shown < opening && opening < hidden)
                val tap = button("設定").fetchSemanticsNode().boundsInRoot.center - bounds("frame").topLeft
                node("frame").performTouchInput { click(tap) }
                frame { visible = false }
                val closeStart = rule.mainClock.currentTime
                rule.onNodeWithText("設定").assertDoesNotExist()
                rule.onNode(hasClickAction() and hasAnyAncestor(hasTestTag("quick_slot"))).assertDoesNotExist()
                rule.mainClock.advanceTimeBy(64)
                assertTrue(shift() > 0f && shift() < distance)
                assertEquals(slot, bounds("quick_slot"))
                val closing = paddingRed()
                assertTrue(shown < closing && closing < hidden)
                node("frame").performTouchInput { click(tap); click(Offset(2f, 2f)) }
                rule.runOnIdle { assertEquals(listOf("settings"), events) }
                // autoAdvance=false でも上の2タップで32ms進む。退場開始から112msまでの残りだけ進める。
                val elapsed = rule.mainClock.currentTime - closeStart
                assertTrue("elapsed=$elapsed", elapsed in 64L..112L)
                rule.mainClock.advanceTimeBy(112L - elapsed)
                assertEquals(112L, rule.mainClock.currentTime - closeStart)
                node("quick_slot").assertExists()
                rule.mainClock.advanceTimeBy(48)
                assertEquals(160L, rule.mainClock.currentTime - closeStart)
                node("quick_slot").assertDoesNotExist()
                node("frame").performTouchInput { click(tap) }
                rule.runOnIdle {
                    assertEquals(listOf("settings", "back"), events)
                    events.clear()
                }
            }
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun interruptedPressAndRapidReopenKeepOnlyLatestActionsAndReducedMotionSnaps() {
        quick()
        val slot = bounds("quick_slot")
        rule.mainClock.autoAdvance = false
        try {
            button("曲の色").performTouchInput { down(center) }
            frame { visible = false }
            rule.mainClock.advanceTimeBy(48)
            frame { artwork = null; visible = true }
            node("frame").performTouchInput { up() }
            frame { visible = false }
            rule.mainClock.advanceTimeBy(32)
            frame { visible = true }
            rule.mainClock.advanceTimeBy(208)
            assertEquals(slot, bounds(surface))
            rule.onNodeWithText("曲の色").assertDoesNotExist()
            button("動きを減らす").performTouchInput { click() }
            rule.runOnIdle { assertEquals(listOf("motion"), events) }
            frame { visible = false }
            rule.mainClock.advanceTimeBy(48)
            frame { reduced = true }
            node("quick_slot").assertDoesNotExist()
            frame { visible = true }
            assertEquals(slot, bounds(surface))
            button("動きを減らす").assertIsSelected()
            frame { visible = false }
            node("quick_slot").assertDoesNotExist()
            node("frame").performTouchInput { click(Offset(centerX, 12f)) }
            rule.runOnIdle { assertEquals(listOf("motion", "back"), events) }
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }
}
