package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.ui.layout.textLayout
import com.gt8d.launcher.weather.CurrentWeather
import com.gt8d.launcher.weather.HourlyTemperature
import com.gt8d.launcher.weather.RainOutlook
import com.gt8d.launcher.weather.WeatherIcon
import com.gt8d.launcher.weather.WeatherState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.TextLayoutMode
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w600dp-h1000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class BoardCombinedForecastTest : BoardComposeTest() {
    private val wide = BoardLayout(wide = true, single = BoardWidget.Forecast)
    private val nine = LocalDateTime.of(2024, 12, 31, 21, 0)
    private var time by mutableStateOf(nine.minusMinutes(1))
    private var layout by mutableStateOf(wide)
    private var weather by mutableStateOf(WeatherState(
        CurrentWeather(WeatherIcon.CLEAR_NIGHT, -1.7, 67, listOf(
            HourlyTemperature(nine.plusHours(9), 4.1, WeatherIcon.CLEAR_DAY),
            HourlyTemperature(nine, 3.0, WeatherIcon.RAIN),
            HourlyTemperature(nine.plusHours(3), -2.8, WeatherIcon.SNOW),
            HourlyTemperature(nine.plusHours(6).plusMinutes(1), 51.0, WeatherIcon.OVERCAST),
            HourlyTemperature(nine.plusHours(12), Double.NaN, WeatherIcon.FOG),
        )),
        RainOutlook.AllHour(listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0)),
    ))

    private fun tiles(width: Int, height: Int, scale: Float = 1f, direction: LayoutDirection = LayoutDirection.Ltr) {
        host {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, scale),
                LocalLayoutDirection provides direction,
            ) {
                Column(Modifier.width(width.dp)) {
                    BoardWidgets(time.toLocalDate(), weather, idle = height >= 216, height = height.dp,
                        layout = layout, time = time)
                }
            }
        }
    }

    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    private fun assertFits(width: Int, height: Int) {
        node("board_forecast").assertHasNoClickAction().assertWidthIsEqualTo(width.dp).assertHeightIsEqualTo(height.dp)
        val frame = bounds("board_forecast")
        val hours = bounds("board_forecast_hours")
        val graph = bounds("board_forecast_graph")
        assertTrue(hours.top >= frame.top && hours.bottom < graph.top && graph.height > 0f)
        for (index in 0..4) {
            val hour = bounds("board_forecast_hour_$index")
            assertEquals(hours.left + hours.width * (index + .5f) / 5, hour.center.x, 1f)
            assertEquals(hours.top, hour.top, 0f)
            val icon = rule.onNodeWithTag("board_forecast_icon_$index", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(icon.left >= hour.left && icon.right <= hour.right && icon.bottom <= hours.bottom)
        }
        val inside = hasAnyAncestor(hasTestTag("board_forecast"))
        rule.onAllNodes(inside and hasScrollAction()).assertCountEquals(0)
        val credits = listOf("Open-Meteo", "Web Services by Yahoo! JAPAN").map {
            rule.onNode(inside and hasText(it)).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertTrue(credits.all { it.top >= graph.bottom && it.bottom <= frame.bottom })
        assertTrue(credits[0].right <= credits[1].left || credits[0].bottom <= credits[1].top)
        val texts = rule.onAllNodes(inside and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
            useUnmergedTree = true)
        for (i in texts.fetchSemanticsNodes().indices) {
            val text = texts[i].assertIsDisplayed()
            val result = text.textLayout()
            assertEquals(1, result.lineCount)
            assertFalse(result.layoutInput.text.text, result.hasVisualOverflow)
            val rect = text.fetchSemanticsNode().boundsInRoot
            assertTrue(rect.left >= frame.left && rect.right <= frame.right)
            assertTrue(rect.top >= frame.top && rect.bottom <= frame.bottom)
            assertEquals(result.size.height.toFloat(), rect.height, 0f)
        }
    }

    @Test fun homeShowsFiveIconsWithOnlyTimeLabelsAndPreservesGapsAcrossNewYear() {
        tiles(390, 389)
        assertFits(390, 389)
        val descriptions = listOf("今（20時59分）、晴れ、気温-2℃", "今日21時、雨、気温3℃",
            "明日0時、雪、気温-3℃", "明日3時、天気不明、気温不明", "明日6時、晴れ、気温4℃")
        listOf("今", "21時", "0時", "3時", "6時").forEachIndexed { index, label ->
            node("board_forecast_hour_$index").assertContentDescriptionEquals(descriptions[index]).assertTextEquals(label)
        }
        rule.onNodeWithTag("board_forecast_icon_0", useUnmergedTree = true).assertWidthIsAtLeast(60.dp)
        node("board_forecast_hour_5").assertDoesNotExist()
        for (label in listOf("晴れ", "雪", "℃", "湿度")) {
            rule.onNodeWithText(label, substring = true, useUnmergedTree = true).assertDoesNotExist()
        }
        update { time = nine }
        node("board_forecast_hour_1").assertContentDescriptionEquals("明日0時、雪、気温-3℃")
        node("board_forecast_hour_4").assertContentDescriptionEquals("明日9時、霧、気温不明")
        update {
            weather = WeatherState(CurrentWeather(null, null, null, listOf(HourlyTemperature(nine.plusHours(3), 1.0))))
        }
        node("board_forecast_hour_0").assertContentDescriptionEquals("今（21時0分）、天気不明、気温不明")
        node("board_forecast_hour_1").assertContentDescriptionEquals("明日0時、天気不明、気温1℃")
    }

    @Test fun sixRainSamplesUseOneScaleAndTenMinuteLabels() {
        tiles(390, 389)
        node("board_forecast_summary").assertTextEquals("1時間以上雨")
        node("board_forecast_graph").assertContentDescriptionEquals(
            "10分後 1.0 mm/h、20分後 2.0 mm/h、30分後 3.0 mm/h、40分後 4.0 mm/h、50分後 5.0 mm/h、60分後 6.0 mm/h")
        rule.onNodeWithText("mm/h").assertIsDisplayed()
        val peak = bounds("board_forecast_bar_60")
        assertTrue(peak.height > 0f)
        var right = bounds("board_forecast_graph").left
        for (i in 1..6) {
            val bar = bounds("board_forecast_bar_${i * 10}")
            assertTrue(right < bar.left)
            assertEquals(peak.bottom, bar.bottom, 0f)
            assertEquals(peak.height * i / 6, bar.height, 1f)
            val amount = rule.onNodeWithText("$i.0").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val tick = rule.onNodeWithText("+${i * 10}分").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(amount.bottom <= bar.top && bar.bottom <= tick.top)
            assertEquals(bar.center.x, tick.center.x, 1f)
            right = bar.right
        }
        update { weather = weather.copy(rain = RainOutlook.StartsIn(20, listOf(0.0, 1.0, 0.0, 0.0, 0.0, 0.0))) }
        node("board_forecast_summary").assertTextEquals("20分後に雨")
        node("board_forecast_bar_10").assertDoesNotExist()
        node("board_forecast_bar_20").assertIsDisplayed()
        update {
            weather = weather.copy(rain = RainOutlook.AllHour(listOf(1.0, Double.MAX_VALUE, 3.0, 4.0, 5.0, 6.0)))
        }
        assertFits(390, 389)
        rule.onNodeWithText(Double.MAX_VALUE.toString()).assertDoesNotExist()
        rule.onNodeWithText("1.0").assertDoesNotExist()
        rule.onNodeWithText("+60分").assertIsDisplayed()
        node("board_forecast_bar_10").assertIsDisplayed()
        node("board_forecast_bar_20").assertIsDisplayed()
    }

    @Test fun dryAndUnknownReplaceTheChartWithDistinctCompactSummaries() {
        tiles(390, 389)
        node("board_forecast_bar_10").assertIsDisplayed()
        val dry = List(6) { 0.0 }
        update { weather = weather.copy(rain = RainOutlook.None(dry)) }
        node("board_forecast_summary").assertTextEquals("雨の予報なし")
        node("board_forecast_graph").assertContentDescriptionEquals(
            "10分後 0.0 mm/h、20分後 0.0 mm/h、30分後 0.0 mm/h、40分後 0.0 mm/h、50分後 0.0 mm/h、60分後 0.0 mm/h")
        assertEquals(bounds("board_forecast_summary").height, bounds("board_forecast_graph").height, 0f)
        for (m in 10..60 step 10) node("board_forecast_bar_$m").assertDoesNotExist()
        for (rain in listOf(RainOutlook.Unknown, RainOutlook.None(dry.take(5)), RainOutlook.StopsIn(15, dry),
            RainOutlook.AllHour(dry.drop(1) + Double.NaN), RainOutlook.AllHour(dry.drop(1) + -1.0))) {
            update { weather = weather.copy(rain = rain) }
            node("board_forecast_summary").assertTextEquals("雨予報不明")
            node("board_forecast_graph").assertContentDescriptionEquals("降雨強度のデータなし")
            for (m in 10..60 step 10) node("board_forecast_bar_$m").assertDoesNotExist()
        }
        assertFits(390, 389)
    }

    @Test fun lowMusicSlotsKeepBothRowsAndCreditsOnEitherSideWithLeftDockAndLargeFont() {
        layout = BoardLayout(left = BoardWidget.Forecast, right = BoardWidget.Empty)
        tiles(320, 116, 1.3f, LayoutDirection.Rtl)
        assertTrue(bounds("board_forecast").right < bounds("board_add_right").left)
        assertFits(156, 116)
        update { layout = layout.swapped() }
        assertTrue(bounds("board_add_left").right < bounds("board_forecast").left)
        assertFits(156, 116)
        for (m in 10..60 step 10) node("board_forecast_bar_$m").assertIsDisplayed()
        update { weather = WeatherState() }
        node("board_forecast_summary").assertIsDisplayed().assertTextEquals("雨予報不明")
        assertFits(156, 116)
        update { weather = WeatherState(rain = RainOutlook.None(List(6) { 0.0 })) }
        node("board_forecast_summary").assertIsDisplayed().assertTextEquals("雨の予報なし")
        assertFits(156, 116)
    }

    @Test fun lowWideMusicAndExtremeAmountsFitWithoutWrapping() {
        weather = weather.copy(rain = RainOutlook.StopsIn(60, List(5) { Double.MAX_VALUE } + 0.0))
        tiles(320, 116, 1.3f)
        assertFits(320, 116)
        node("board_forecast_bar_50").assertIsDisplayed()
        node("board_forecast_bar_60").assertDoesNotExist()
        rule.onNodeWithText(Double.MAX_VALUE.toString()).assertDoesNotExist()
    }

    @Test fun standaloneTilesKeepTheirTagsAndWeatherDoesNotRepeatTheRainSummary() {
        layout = BoardLayout(left = BoardWidget.Weather, right = BoardWidget.Forecast)
        tiles(600, 272)
        assertFits(296, 272)
        node("board_weather").assertIsDisplayed()
        node("board_rain").assertDoesNotExist()
        rule.onNodeWithText("湿度 67%").assertIsDisplayed()
        rule.onAllNodesWithText("1時間以上雨").assertCountEquals(1)
        rule.onAllNodesWithText("Web Services by Yahoo! JAPAN").assertCountEquals(1)
        update { layout = BoardLayout(left = BoardWidget.Forecast, right = BoardWidget.Rain) }
        assertFits(296, 272)
        node("board_rain").assertTextEquals("1時間以上雨")
        node("board_forecast_summary").assertTextEquals("1時間以上雨")
        assertTrue(bounds("board_forecast_graph").right < bounds("board_rain_graph").left)
        for (m in 10..60 step 10) {
            node("board_forecast_bar_$m").assertIsDisplayed()
            node("board_rain_bar_$m").assertIsDisplayed()
        }
    }
}
