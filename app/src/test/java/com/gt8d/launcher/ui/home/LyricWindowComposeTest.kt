package com.gt8d.launcher.ui.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricWindowComposeTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
    fun composeTextMeasurementMatchesRenderedTwoLineText() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val measured = IntArray(4)
        val rendered = IntArray(4)
        try {
            controller.get().setContent {
                Column {
                    listOf(120 to 1f, 300 to 1f, 120 to 1.5f, 300 to 1.5f).forEachIndexed { i, (width, scale) ->
                        CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                            val measurer = rememberTextMeasurer()
                            val style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            val text = "折り返して表示する長い歌詞\n省略される続きの歌詞"
                            val result = measurer.measure(text, style, overflow = TextOverflow.Ellipsis,
                                maxLines = 2, constraints = Constraints(maxWidth = width))
                            SideEffect { measured[i] = result.size.height }
                            Text(text, Modifier.width(with(LocalDensity.current) { width.toDp() }),
                                style = style, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                onTextLayout = { rendered[i] = it.size.height })
                        }
                    }
                }
            }
            controller.visible()
            rule.waitForIdle()
            assertTrue(measured.all { it > 0 })
            assertArrayEquals(measured, rendered)
            assertTrue(measured[2] > measured[0])
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
