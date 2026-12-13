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
import com.gt8d.launcher.weather.DailyWeather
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
    private val midnight = LocalDateTime.of(2025, 1, 1, 0, 0)
    private var time by mutableStateOf(midnight.minusMinutes(1))
    private var layout by mutableStateOf(wide)
    private var weather by mutableStateOf(WeatherState(
        CurrentWeather(WeatherIcon.CLEAR_NIGHT, -1.7, 67, daily = listOf(
            DailyWeather(midnight.toLocalDate(), WeatherIcon.SNOW),
            DailyWeather(time.toLocalDate(), WeatherIcon.RAIN),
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
                    BoardWidgets(time.toLocalDate(), weather, idle = height >= 176, height = height.dp,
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
        val inside = hasAnyAncestor(hasTestTag("board_forecast"))
        val icons = SemanticsMatcher("天気アイコン") {
            it.config.getOrElse(SemanticsProperties.TestTag) { "" }.startsWith("board_forecast_icon")
        }
        rule.onAllNodes(inside and icons, useUnmergedTree = true).assertCountEquals(1)
        node("board_forecast_hours").assertDoesNotExist()
        for (index in 0..4) node("board_forecast_hour_$index").assertDoesNotExist()
        val icon = node("board_forecast_icon").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val divider = bounds("board_forecast_divider")
        val graph = bounds("board_forecast_graph")
        assertEquals(frame.center.x, icon.center.x, 1f)
        assertEquals(icon.width, icon.height, 0f)
        assertTrue(icon.left >= frame.left && icon.right <= frame.right)
        assertTrue(icon.top >= frame.top && icon.bottom < divider.top)
        assertTrue(divider.height > 0f && divider.bottom < graph.top && graph.height > 0f)
        assertEquals(graph.left, divider.left, 0f)
        assertEquals(graph.right, divider.right, 0f)
        assertTrue(graph.left >= frame.left && graph.right <= frame.right)
        rule.onAllNodes(inside and hasContentDescription("気温", substring = true), useUnmergedTree = true)
            .assertCountEquals(0)
        rule.onAllNodes(inside and hasScrollAction()).assertCountEquals(0)
        val credits = listOf("Open-Meteo", "Web Services by Yahoo! JAPAN").map {
            rule.onNode(inside and hasText(it)).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertTrue(credits.all { it.top >= graph.bottom && it.bottom <= frame.bottom })
        assertTrue(credits[0].right <= credits[1].left || credits[0].bottom <= credits[1].top)
        val texts = rule.onAllNodes(inside and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
            useUnmergedTree = true)
        val hourlyOrTemperature = Regex("今|[0-9]+時(?!間)|℃|湿度")
        for (i in texts.fetchSemanticsNodes().indices) {
            val text = texts[i].assertIsDisplayed()
            val result = text.textLayout()
            assertEquals(1, result.lineCount)
            assertFalse(result.layoutInput.text.text, result.hasVisualOverflow)
            val rect = text.fetchSemanticsNode().boundsInRoot
            assertTrue(rect.left >= frame.left && rect.right <= frame.right)
            assertTrue(rect.top >= frame.top && rect.bottom <= frame.bottom)
            assertTrue(rect.top >= graph.top)
            assertFalse(hourlyOrTemperature.containsMatchIn(result.layoutInput.text.text))
            assertEquals(result.size.height.toFloat(), rect.height, 0f)
        }
    }

    @Test fun homeCentersOneDailyIconAndChangesAtNewYearWithoutTimeOrTemperature() {
        tiles(390, 176)
        assertFits(390, 176)
        node("board_forecast_icon").assertContentDescriptionEquals("今日の天気、雨")
            .assertWidthIsEqualTo(48.dp)
        for (label in listOf("晴れ", "雪", "℃", "湿度")) {
            rule.onNodeWithText(label, substring = true, useUnmergedTree = true).assertDoesNotExist()
        }
        node("board_forecast_summary").assertIsDisplayed().assertTextEquals("1時間以上雨")
        for (m in 10..60 step 10) {
            node("board_forecast_bar_$m").assertIsDisplayed()
            rule.onNodeWithText("+${m}分").assertIsDisplayed()
        }
        update { time = midnight }
        node("board_forecast_icon").assertContentDescriptionEquals("今日の天気、雪")
        assertFits(390, 176)
    }

    @Test fun onlyExactDateMatchesAndMissingDailyIconFallsBackToCurrentOrUnknown() {
        val today = midnight.toLocalDate()
        time = midnight
        val otherDates = listOf(
            DailyWeather(today.minusYears(1), WeatherIcon.RAIN),
            DailyWeather(today.plusMonths(1), WeatherIcon.FOG),
            DailyWeather(today.plusDays(1), WeatherIcon.SNOW),
        )
        weather = weather.copy(current = weather.current.copy(daily = otherDates))
        tiles(390, 389)
        assertFits(390, 389)
        node("board_forecast_icon").assertWidthIsEqualTo(56.dp).assertContentDescriptionEquals("現在の天気、晴れ")
        update {
            weather = weather.copy(current = weather.current.copy(
                icon = WeatherIcon.OVERCAST, daily = otherDates + DailyWeather(today, null)))
        }
        node("board_forecast_icon").assertContentDescriptionEquals("現在の天気、曇り")
        update { weather = weather.copy(current = weather.current.copy(icon = null)) }
        node("board_forecast_icon").assertContentDescriptionEquals("天気不明")
        assertFits(390, 389)
        update {
            val daily = otherDates + DailyWeather(today, WeatherIcon.FOG)
            weather = weather.copy(current = weather.current.copy(daily = daily))
        }
        node("board_forecast_icon").assertContentDescriptionEquals("今日の天気、霧")
        update { weather = WeatherState(CurrentWeather(WeatherIcon.RAIN, null, null)) }
        node("board_forecast_icon").assertContentDescriptionEquals("現在の天気、雨")
        update { weather = WeatherState() }
        node("board_forecast_icon").assertContentDescriptionEquals("天気不明")
        assertFits(390, 389)
    }

    @Test fun largeFontKeepsSixBarsAndBothCreditsInWideAndSplitHomeTiles() {
        tiles(390, 176, 1.3f)
        assertFits(390, 176)
        update { layout = BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Forecast) }
        assertFits(191, 176)
        node("board_forecast_icon").assertContentDescriptionEquals("今日の天気、雨")
        val graph = bounds("board_forecast_graph")
        for (m in 10..60 step 10) {
            val bar = node("board_forecast_bar_$m").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(bar.top >= graph.top && bar.bottom <= graph.bottom)
            assertTrue(bar.left >= graph.left && bar.right <= graph.right)
        }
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
        checkWeatherTile("晴れ", "-2℃", "67%", showCredit = false)
        val inside = hasAnyAncestor(hasTestTag("board_forecast"))
        rule.onNode(inside and hasTestTag("board_forecast_summary"))
            .checkTextInside("1時間以上雨", node("board_forecast").getUnclippedBoundsInRoot())
        rule.onAllNodesWithText("1時間以上雨").assertCountEquals(1)
        rule.onAllNodesWithText("Open-Meteo").assertCountEquals(1)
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
