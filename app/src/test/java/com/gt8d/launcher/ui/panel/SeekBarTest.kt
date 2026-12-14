package com.gt8d.launcher.ui.panel

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.gt8d.launcher.ui.theme.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SeekBarTest {
    @get:Rule(order = 0) val register = object : org.junit.rules.ExternalResource() {
        override fun before() {
            val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
            val pm = org.robolectric.Shadows.shadowOf(app.packageManager)
            val cn = android.content.ComponentName(app.packageName, androidx.activity.ComponentActivity::class.java.name)
            pm.addOrUpdateActivity(android.content.pm.ActivityInfo().apply {
                name = cn.className; packageName = cn.packageName
            })
            pm.addIntentFilterForActivity(cn, android.content.IntentFilter(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            })
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onlyElapsedTrackChangesAndRecoloringDuringDragKeepsTheSeek() {
        lateinit var view: View
        val color = mutableStateOf(Color.Cyan)
        val seeks = mutableListOf<Long>()
        rule.setContent {
            view = LocalView.current
            LauncherTheme {
                Column(Modifier.background(Color.Black)) {
                    SeekBar(120_000L, { 60_000L }, {}, showTimes = false)
                    SeekBar(120_000L, { 60_000L }, { seeks += it }, tag = "colored",
                        showTimes = false, activeTrackColor = color.value)
                }
            }
        }
        val slider = rule.onNodeWithTag("colored")
        val original = rule.onNodeWithTag("progress").drawPanelPixels(rule, view)
        val colored = slider.drawPanelPixels(rule, view)
        val x = original.width / 2
        val y = original.height / 2
        assertEquals(Color.White, original[x / 2, y])
        assertEquals(Color.Cyan, colored[x / 2, y])
        assertEquals(Color.White, colored[x, y])
        // つまみ中央から未再生部分の端まで、黒背景への合成結果も変えない。
        for (row in 0 until original.height) {
            for (column in x until original.width) {
                assertEquals(original[column, row], colored[column, row])
            }
        }
        slider.performTouchInput { click(center) }
        slider.performTouchInput {
            down(center)
            moveTo(Offset(width - 1f, centerY))
        }
        rule.runOnIdle {
            assertTrue(seeks.isEmpty())
            color.value = Color.Yellow
        }
        assertEquals(Color.Yellow, slider.drawPanelPixels(rule, view)[x / 2, y])
        slider.performTouchInput { up() }
        rule.runOnIdle { assertEquals(listOf(120_000L), seeks) }
    }

    @Test fun autoProgressUpdatesPerSecond() {
        val position = mutableLongStateOf(0L)
        rule.setContent {
            LauncherTheme { Column { SeekBar(120000L, { position.longValue }, {}) } }
        }
        for ((value, expected) in listOf(0L to 0f, 400L to 0f, 900L to 0f, 1100L to 1000f)) {
            rule.runOnIdle { position.longValue = value }
            assertEquals(expected, rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).fetchSemanticsNode()
                .config[SemanticsProperties.ProgressBarRangeInfo].current, 0f)
        }
    }
}
