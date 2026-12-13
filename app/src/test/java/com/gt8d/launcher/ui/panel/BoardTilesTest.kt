package com.gt8d.launcher.ui.panel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.text.style.TextAlign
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
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w600dp-h1000dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@TextLayoutMode(TextLayoutMode.Mode.REALISTIC)
class BoardTilesTest : BoardComposeTest() {
    private var time by mutableStateOf(LocalDate.of(2024, 12, 31).atTime(20, 59))
    private var layout by mutableStateOf(BoardLayout())
    private var weather by mutableStateOf(WeatherState())
    private var height by mutableStateOf(272)
    private val additions = mutableListOf<Boolean>()

    private fun tiles(width: Int = 405, scale: Float = 1f) = host {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, scale),
            LocalLayoutDirection provides LayoutDirection.Rtl,
        ) {
            Column(Modifier.width(width.dp)) {
                BoardWidgets(time.toLocalDate(), weather, idle = height >= 216, height = height.dp,
                    layout = layout, onAdd = { additions += it }, time = time)
            }
        }
    }

    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    @Test fun swapAndEmptySlotsKeepPhysicalSidesWithLeftDock() {
        tiles()
        assertTrue(bounds("board_weather").right < bounds("board_date").left)
        update { layout = layout.swapped() }
        assertTrue(bounds("board_date").right < bounds("board_weather").left)
        assertEquals(bounds("board_date").width, bounds("board_weather").width, 1f)
        update { layout = BoardLayout(left = BoardWidget.Empty, right = BoardWidget.Empty) }
        rule.onAllNodesWithText("＋ 追加").assertCountEquals(2)
        for (tag in listOf("board_add_left", "board_add_right")) {
            node(tag).assertHeightIsAtLeast(72.dp).assertWidthIsAtLeast(72.dp).performClick()
        }
        update { layout = BoardLayout(wide = true, single = BoardWidget.Empty) }
        node("board_add_right").assertDoesNotExist()
        node("board_add_left").assertWidthIsEqualTo(405.dp).performClick()
        assertEquals(listOf(false, true, false), additions)
    }

    @Test fun wideCalendarStartsSundayAndFollowsTodayAcrossLeapDayAndSixWeekMonth() {
        layout = BoardLayout(wide = true, single = BoardWidget.Calendar)
        time = LocalDate.of(2024, 2, 29).atTime(23, 59)
        tiles()
        node("board_weather").assertDoesNotExist()
        node("board_date").assertWidthIsEqualTo(405.dp).assertHasNoClickAction()
        node("board_month").assertIsDisplayed()
        node("board_day_2024-02-29").assertIsSelected().assertTextEquals("29")
        node("board_day_2024-02-28").assertIsNotSelected()
        node("board_day_2024-01-31").assertDoesNotExist()
        assertEquals(bounds("board_month").left, bounds("board_day_2024-02-04").left, 0f)
        assertEquals(bounds("board_day_2024-02-01").left, bounds("board_day_2024-02-29").left, 0f)
        update { time = time.plusMinutes(1) }
        node("board_day_2024-02-29").assertDoesNotExist()
        node("board_day_2024-03-01").assertIsSelected()
        node("board_day_2024-03-31").assertIsDisplayed()
        assertTrue(bounds("board_day_2024-03-31").top > bounds("board_day_2024-03-30").top)
    }

    @Test fun lowCalendarShowsExactlyTheCurrentWeekAcrossNewYear() {
        layout = BoardLayout(wide = true, single = BoardWidget.Calendar)
        height = 116
        tiles()
        node("board_date").assertHeightIsEqualTo(116.dp)
        node("board_month").assertDoesNotExist()
        node("board_week").assertIsDisplayed()
        node("board_day_2024-12-28").assertDoesNotExist()
        node("board_day_2025-01-05").assertDoesNotExist()
        node("board_day_2024-12-31").assertIsSelected()
        val sunday = LocalDate.of(2024, 12, 29)
        var left = bounds("board_week").left
        repeat(7) {
            val day = bounds("board_day_${sunday.plusDays(it.toLong())}")
            assertEquals(left, day.left, 0f)
            left = day.right
        }
        assertEquals(bounds("board_week").right, left, 0f)
    }

    private fun assertCenteredWeather(labels: List<String>) {
        val frame = bounds("board_weather")
        val icon = node("board_weather_icon").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(frame.center.x, icon.center.x, 1f)
        assertTrue(icon.top >= frame.top && icon.bottom <= frame.bottom)
        for (index in 0..4) node("board_hour_$index").assertDoesNotExist()
        rule.onNodeWithText("時", substring = true, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("明日", substring = true, useUnmergedTree = true).assertDoesNotExist()
        rule.onAllNodesWithContentDescription("気温", substring = true, useUnmergedTree = true).assertCountEquals(1)
        var bottom = icon.bottom
        for (label in labels) {
            val text = rule.onNodeWithText(label).assertIsDisplayed()
            val result = text.textLayout()
            assertFalse(label, result.hasVisualOverflow)
            assertEquals(1, result.lineCount)
            assertEquals(TextAlign.Center, result.layoutInput.style.textAlign)
            val rect = text.fetchSemanticsNode().boundsInRoot
            assertEquals(frame.center.x, rect.center.x, 1f)
            assertTrue(rect.left >= frame.left && rect.right <= frame.right)
            assertTrue(rect.top >= bottom && rect.bottom <= frame.bottom)
            bottom = rect.bottom
        }
    }

    @Test fun wideWeatherCentersOnlyCurrentReadingsAcrossNewYear() {
        layout = BoardLayout(wide = true)
        weather = WeatherState(CurrentWeather(WeatherIcon.CLEAR_NIGHT, -1.7, 67, daily = listOf(
            DailyWeather(time.toLocalDate(), WeatherIcon.RAIN),
            DailyWeather(time.toLocalDate().plusDays(1), WeatherIcon.FOG),
        )))
        tiles()
        node("board_weather").assertWidthIsEqualTo(405.dp).assertHasNoClickAction()
        node("board_date").assertDoesNotExist()
        rule.onNodeWithText("Open-Meteo").assertIsDisplayed()
        rule.onNodeWithText("-2℃").assertIsDisplayed()
        val labels = listOf("-2℃", "晴れ", "湿度 67%", "Open-Meteo")
        assertCenteredWeather(labels)
        rule.onNodeWithContentDescription("気温-2℃").assertTextEquals("-2℃")
        rule.onNodeWithContentDescription("湿度67%").assertTextEquals("湿度 67%")
        rule.onNodeWithText("雨").assertDoesNotExist()
        update { time = time.toLocalDate().plusDays(1).atStartOfDay() }
        assertCenteredWeather(labels)
        rule.onNodeWithText("霧").assertDoesNotExist()
        update { weather = weather.copy(current = weather.current.copy(icon = null, temperatureC = Double.NaN)) }
        rule.onNodeWithContentDescription("気温不明").assertTextEquals("—")
        assertCenteredWeather(listOf("—", "天気不明", "湿度 67%", "Open-Meteo"))
        update { weather = WeatherState(CurrentWeather(WeatherIcon.SNOW, -1.0, null)) }
        rule.onNodeWithText("雪").assertIsDisplayed()
        rule.onNodeWithText("-1℃").assertIsDisplayed()
        rule.onAllNodesWithText("—", useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithContentDescription("湿度不明").assertTextEquals("湿度 —")
        assertCenteredWeather(listOf("-1℃", "雪", "湿度 —", "Open-Meteo"))
    }

    @Test fun rainBesideWeatherOwnsTheOnlySummaryAndCreditForAllFiveStates() {
        layout = BoardLayout(right = BoardWidget.Rain)
        tiles()
        val dry = List(6) { 0.0 }
        val wet = List(6) { 1.0 }
        val cases = listOf(
            RainOutlook.Unknown to "雨予報不明",
            RainOutlook.None(dry) to "雨の予報なし",
            RainOutlook.StartsIn(20, listOf(0.0) + wet.drop(1)) to "20分後に雨",
            RainOutlook.StopsIn(30, wet.take(2) + dry.drop(2)) to "あと30分でやむ",
            RainOutlook.AllHour(wet) to "1時間以上雨",
        )
        for ((rain, label) in cases) {
            update { weather = weather.copy(rain = rain) }
            node("board_rain_tile").assertHasNoClickAction()
            node("board_rain").assertTextEquals(label)
            rule.onAllNodesWithText("Web Services by Yahoo! JAPAN").assertCountEquals(1)
            assertTrue(bounds("board_rain").left > bounds("board_weather").right)
        }
        update { layout = layout.swapped() }
        assertTrue(bounds("board_rain").right < bounds("board_weather").left)
        for (minutes in 10..60 step 10) node("board_rain_bar_$minutes").assertIsDisplayed()
        rule.onAllNodesWithText("Web Services by Yahoo! JAPAN").assertCountEquals(1)
    }

    @Test fun wideRainHasProportionalBarsNoZeroBarAndAccessibleTenMinuteTicks() {
        layout = BoardLayout(wide = true, single = BoardWidget.Rain)
        weather = WeatherState(rain = RainOutlook.StartsIn(20, listOf(0.0, 1.0, 2.0, 3.0, 4.0, 0.5)))
        tiles()
        node("board_rain_tile").assertWidthIsEqualTo(405.dp).assertHasNoClickAction()
        node("board_rain_graph").assertContentDescriptionEquals(
            "10分後 0.0 mm/h、20分後 1.0 mm/h、30分後 2.0 mm/h、40分後 3.0 mm/h、50分後 4.0 mm/h、60分後 0.5 mm/h")
        rule.onNodeWithText("mm/h").assertIsDisplayed()
        for (minutes in 10..60 step 10) rule.onNodeWithText("+${minutes}分").assertIsDisplayed()
        node("board_rain_bar_10").assertDoesNotExist()
        val peak = bounds("board_rain_bar_50")
        assertTrue(peak.height > 0f)
        var last = bounds("board_rain_graph").left
        for ((minutes, ratio) in listOf(20 to .25f, 30 to .5f, 40 to .75f, 50 to 1f, 60 to .125f)) {
            val bar = bounds("board_rain_bar_$minutes")
            assertTrue(bar.left > last)
            assertEquals(peak.bottom, bar.bottom, 0f)
            assertEquals(peak.height * ratio, bar.height, 1f)
            last = bar.right
        }
        update { weather = WeatherState(rain = RainOutlook.None(List(6) { 0.0 })) }
        node("board_rain").assertTextEquals("雨の予報なし")
        for (minutes in 10..60 step 10) node("board_rain_bar_$minutes").assertDoesNotExist()
    }

    @Test fun invalidAndUnknownRainNeverShowDryOrLeaveStaleBars() {
        layout = BoardLayout(wide = true, single = BoardWidget.Rain)
        val wet = List(6) { 1.0 }
        weather = WeatherState(rain = RainOutlook.AllHour(wet))
        tiles()
        node("board_rain_bar_10").assertIsDisplayed()
        for (rain in listOf(
            RainOutlook.Unknown, RainOutlook.None(wet.take(5)), RainOutlook.None(wet + 0.0),
            RainOutlook.None(wet.drop(1) + Double.NaN), RainOutlook.AllHour(wet.drop(1) + Double.POSITIVE_INFINITY),
            RainOutlook.StartsIn(10, wet.drop(1) + -1.0), RainOutlook.StopsIn(15, wet),
        )) {
            update { weather = WeatherState(rain = rain) }
            node("board_rain").assertTextEquals("雨予報不明")
            node("board_rain_graph").assertContentDescriptionEquals("降雨強度のデータなし")
            for (minutes in 10..60 step 10) node("board_rain_bar_$minutes").assertDoesNotExist()
        }
    }

    @Test fun lowMusicTilesFitAndKeepTheLastLineInside() {
        height = 116
        weather = WeatherState(CurrentWeather(WeatherIcon.THUNDERSTORM_WITH_HAIL, -12.0, 100),
            RainOutlook.StopsIn(60, List(5) { 1.0 } + 0.0))
        tiles()
        node("board_weather").assertHeightIsEqualTo(116.dp)
        node("board_date").assertHeightIsEqualTo(116.dp)
        update { layout = BoardLayout(wide = true) }
        node("board_weather").assertHeightIsEqualTo(116.dp)
        rule.onNodeWithText("Open-Meteo").assertIsDisplayed()
        update { layout = BoardLayout(wide = true, single = BoardWidget.Rain) }
        node("board_rain_tile").assertHeightIsEqualTo(116.dp)
        val credit = rule.onNodeWithText("Web Services by Yahoo! JAPAN").assertIsDisplayed()
        assertTrue(credit.fetchSemanticsNode().boundsInRoot.bottom <= bounds("board_rain_tile").bottom)
    }

    @Test fun narrowLargeFontKeepsForecastAndRainReadable() {
        height = 116
        layout = BoardLayout(wide = true)
        weather = WeatherState(CurrentWeather(WeatherIcon.THUNDERSTORM_WITH_HAIL, -12.0, null),
            RainOutlook.StopsIn(60, List(5) { 1.0 } + 0.0))
        tiles(width = 320, scale = 1.3f)
        assertCenteredWeather(listOf("-12℃", "ひょうを伴う雷雨", "Open-Meteo"))
        update { layout = BoardLayout(right = BoardWidget.Rain) }
        assertEquals(bounds("board_weather").bottom, bounds("board_rain_tile").bottom, 0f)
        assertTrue(bounds("board_weather").right < bounds("board_rain_tile").left)
        assertFalse(node("board_rain").textLayout().hasVisualOverflow)
        assertTrue(bounds("board_rain").bottom <= bounds("board_rain_graph").top)
        rule.onNodeWithText("Web Services by Yahoo! JAPAN").assertIsDisplayed()
        update { layout = BoardLayout(wide = true, single = BoardWidget.Calendar) }
        node("board_week").assertIsDisplayed()
        val today = node("board_day_2024-12-31").assertIsSelected().textLayout()
        assertEquals(1, today.lineCount)
        assertFalse(today.hasVisualOverflow)
    }
}
