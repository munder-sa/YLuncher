package com.gt8d.launcher.ui.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.config.BoardLayout
import com.gt8d.launcher.config.BoardWidget
import com.gt8d.launcher.ui.layout.textLayout
import com.gt8d.launcher.weather.CurrentWeather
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
class BoardWidgetsTest : BoardComposeTest() {
    private val date = LocalDate.of(2024, 2, 29)

    private fun update(change: () -> Unit) = rule.runOnIdle {
        change()
        Snapshot.sendApplyNotifications()
    }

    private fun fittedClockSize(): Float {
        val layout = node("clock").assertIsDisplayed().assertTextEquals("23:59").textLayout()
        assertEquals(1, layout.lineCount)
        assertFalse(layout.hasVisualOverflow)
        val frame = bounds("board_clock")
        assertTrue(layout.size.width <= frame.width && layout.size.height <= frame.height)
        return layout.layoutInput.style.fontSize.value
    }

    @Test fun wideClockKeepsPanelSizeAndStaysCentered() {
        host { BoardClock(date.atTime(23, 59), 72.dp, Modifier.width(405.dp)) }
        assertEquals(44f, fittedClockSize(), 0f)
        assertEquals(bounds("board_clock").center.x, bounds("clock").center.x, 1f)
    }

    @Test fun compactClockKeepsMusicSizeAndStartAlignment() {
        host { BoardClock(date.atTime(23, 59), 72.dp, Modifier.width(229.dp), compact = true) }
        assertEquals(40f, fittedClockSize(), 0f)
        assertEquals(bounds("board_clock").left, bounds("clock").left, 0f)
    }

    @Test fun narrowClockShrinksToFitWithLargeFont() {
        host {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                BoardClock(date.atTime(23, 59), 72.dp, Modifier.width(88.dp))
            }
        }
        val size = fittedClockSize()
        assertTrue(size >= 16f && size < 44f)
    }

    @Test fun clockAndCalendarChangeTogetherAtMidnight() {
        var time by mutableStateOf(date.atTime(23, 59))
        host {
            Column(Modifier.width(405.dp)) {
                BoardClock(time, 128.dp)
                BoardWidgets(time.toLocalDate(), WeatherState(), idle = false, height = 166.dp)
            }
        }
        node("clock").assertTextEquals("23:59")
        rule.onNodeWithText("2月").assertIsDisplayed()
        rule.onNodeWithText("29").assertIsDisplayed()
        val weekday = rule.onNodeWithText("木曜日").assertIsDisplayed()
        assertEquals(Color.White, weekday.textLayout().layoutInput.style.color)
        rule.runOnIdle { time = time.plusMinutes(1) }
        node("clock").assertTextEquals("00:00")
        rule.onNodeWithText("3月").assertIsDisplayed()
        rule.onNodeWithText("1").assertIsDisplayed()
        rule.onNodeWithText("金曜日").assertIsDisplayed()
        rule.onNodeWithText("木曜日").assertDoesNotExist()
    }

    @Test fun weekAndMonthMarkTodayOnWhiteAndDistinguishSundaysByWeight() {
        var height by mutableStateOf(166.dp)
        var today by mutableStateOf(date)
        lateinit var view: View
        host {
            view = LocalView.current
            Column(Modifier.width(405.dp)) {
                BoardWidgets(today, WeatherState(), idle = true, height = height,
                    layout = BoardLayout(wide = true, single = BoardWidget.Calendar))
            }
        }
        fun checkToday() {
            val cell = node("board_day_$today").assertIsDisplayed().assertIsSelected()
            val style = cell.textLayout().layoutInput.style
            assertEquals(Color(0xFF09090E), style.color)
            assertEquals(FontWeight.Bold, style.fontWeight)
            // 数字と丸い端を避け、セル左側の中央で白地を確かめる。
            val rect = cell.fetchSemanticsNode().boundsInRoot
            rule.runOnIdle {
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                try {
                    view.draw(Canvas(bitmap))
                    assertEquals(android.graphics.Color.WHITE,
                        bitmap.getPixel((rect.left + rect.width / 8).toInt(), rect.center.y.toInt()))
                } finally {
                    bitmap.recycle()
                }
            }
        }
        val sunday = LocalDate.of(2024, 2, 25)
        for ((grid, size) in listOf("board_week" to 166.dp, "board_month" to 272.dp)) {
            update { height = size; today = date }
            node(grid).assertIsDisplayed()
            checkToday()
            val header = rule.onNodeWithText("日").textLayout().layoutInput.style
            assertEquals(Color.White, header.color)
            assertEquals(FontWeight.Bold, header.fontWeight)
            val otherSunday = node("board_day_$sunday").assertIsNotSelected().textLayout().layoutInput.style
            assertEquals(Color.White, otherSunday.color)
            assertEquals(FontWeight.Bold, otherSunday.fontWeight)
            assertEquals(FontWeight.Normal, node("board_day_2024-02-26").textLayout().layoutInput.style.fontWeight)
            update { today = sunday }
            checkToday()
            node("board_day_$date").assertIsNotSelected()
        }
    }

    @Test fun unknownAndPartialReadingsKeepBothTilesVisible() {
        var weather by mutableStateOf(WeatherState())
        host {
            Column(Modifier.width(405.dp)) {
                BoardWidgets(date, weather, idle = true, height = 272.dp)
            }
        }
        node("board_weather").assertIsDisplayed().assertHasNoClickAction()
        node("board_date").assertIsDisplayed().assertHasNoClickAction()
        assertWeatherTile("天気不明", null, null)
        rule.onAllNodesWithText("—", useUnmergedTree = true).assertCountEquals(2)
        rule.onNodeWithContentDescription("気温不明").assertTextEquals("—")
        rule.onNodeWithContentDescription("湿度不明").assertTextEquals("—")
        node("board_rain").assertDoesNotExist()
        update { weather = WeatherState(CurrentWeather(null, -1.6, null)) }
        assertWeatherTile("天気不明", "-2℃", null)
        rule.onNodeWithText("-2℃").assertIsDisplayed()
        rule.onNodeWithContentDescription("湿度不明").assertIsDisplayed()
        update { weather = WeatherState(CurrentWeather(WeatherIcon.SNOW, null, 90)) }
        assertWeatherTile("雪", null, "90%")
        rule.onNodeWithContentDescription("気温不明").assertIsDisplayed()
        rule.onNodeWithText("90%").assertIsDisplayed()
    }

    @Test fun idleOutlookTracksRainChangesAndCompactTilesHideExtraLines() {
        val forecast = List(6) { 0.0 }
        var rain by mutableStateOf<RainOutlook>(RainOutlook.Unknown)
        var idle by mutableStateOf(true)
        host {
            Column(Modifier.width(405.dp)) {
                val weather = WeatherState(CurrentWeather(WeatherIcon.OVERCAST, 16.6, 74), rain)
                BoardWidgets(date, weather, idle, if (idle) 272.dp else 166.dp)
            }
        }
        fun checkReadings() {
            assertWeatherTile("曇り", "17℃", "74%")
            node("board_rain").assertDoesNotExist()
            rule.onNodeWithText("Web Services by Yahoo! JAPAN").assertDoesNotExist()
            rule.onNodeWithText("曇り").assertDoesNotExist()
            rule.onNodeWithText("湿度", substring = true).assertDoesNotExist()
        }
        checkReadings()
        for (outlook in listOf(RainOutlook.None(forecast), RainOutlook.StartsIn(20, forecast),
            RainOutlook.StopsIn(30, forecast), RainOutlook.AllHour(forecast))) {
            update { rain = outlook }
            checkReadings()
        }
        update { idle = false }
        node("board_weather").assertHeightIsEqualTo(166.dp)
        checkReadings()
        rule.onNodeWithText("74%").assertIsDisplayed()
        rule.onNodeWithText("17℃").assertIsDisplayed()
        rule.onNodeWithText("木曜日").assertIsDisplayed()
    }

    @Test fun onlyVisibleForecastTakesOverCreditAcrossRowsAndPlayback() {
        var layout by mutableStateOf(BoardLayout(lowerWide = true, lowerSingle = BoardWidget.Forecast))
        var idle by mutableStateOf(true)
        var video by mutableStateOf(false)
        var weather by mutableStateOf(WeatherState(CurrentWeather(WeatherIcon.CLEAR_DAY, 23.0, 50)))
        host {
            CompositionLocalProvider(LocalVideoBoard provides video) {
                Column(Modifier.width(390.dp)) {
                    BoardWidgets(date, weather, idle, 176.dp, layout = layout,
                        lowerRow = layout.lowerRow.takeIf { idle && layout.hasLowerRow })
                }
            }
        }
        assertWeatherTile("晴れ", "23℃", "50%", showCredit = false)
        assertTrue(bounds("board_weather").bottom < bounds("board_forecast").top)
        update { idle = false }
        node("board_lower_row").assertDoesNotExist()
        assertWeatherTile("晴れ", "23℃", "50%")
        update {
            video = true
            weather = WeatherState(CurrentWeather(WeatherIcon.SNOW, -1.7, 67))
        }
        node("board_lower_row").assertDoesNotExist()
        assertWeatherTile("雪", "-2℃", "67%")
        update {
            video = false
            idle = true
            layout = BoardLayout(left = BoardWidget.Forecast, lowerRight = BoardWidget.Weather)
        }
        assertTrue(bounds("board_forecast").bottom < bounds("board_weather").top)
        assertWeatherTile("雪", "-2℃", "67%", showCredit = false)
        update { layout = layout.copy(left = BoardWidget.Empty, lowerWide = true, lowerSingle = BoardWidget.Weather) }
        node("board_weather").assertWidthIsEqualTo(390.dp)
        rule.onNode(hasAnyAncestor(hasTestTag("board_lower_row")) and hasTestTag("board_weather")).assertIsDisplayed()
        assertWeatherTile("雪", "-2℃", "67%")
    }

    @Test fun longConditionAndLargeFontFitNarrowTilesWithoutOverlap() {
        host {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                Column(Modifier.width(405.dp)) {
                    BoardClock(date.atTime(8, 5), 72.dp, Modifier.width(229.dp), compact = true)
                    val weather = WeatherState(CurrentWeather(WeatherIcon.THUNDERSTORM_WITH_HAIL, -12.0, 100),
                        RainOutlook.StopsIn(60, List(6) { 0.0 }))
                    BoardWidgets(date, weather, idle = true, height = 216.dp)
                }
            }
        }
        val clock = node("clock").assertTextEquals("08:05").textLayout()
        assertFalse(clock.hasVisualOverflow)
        assertEquals(1, clock.lineCount)
        val weather = bounds("board_weather")
        val calendar = bounds("board_date")
        assertTrue(weather.right < calendar.left)
        assertEquals(weather.top, calendar.top, 0f)
        assertEquals(weather.bottom, calendar.bottom, 0f)
        assertWeatherTile("ひょうを伴う雷雨", "-12℃", "100%")
        var bottom = calendar.top
        for (text in listOf("2月", "29", "木曜日")) {
            val label = rule.onNodeWithText(text).assertIsDisplayed()
            assertFalse(text, label.textLayout().hasVisualOverflow)
            val rect = label.fetchSemanticsNode().boundsInRoot
            assertTrue(text, rect.left >= calendar.left && rect.right <= calendar.right)
            assertTrue(text, rect.top >= bottom && rect.bottom <= calendar.bottom)
            bottom = rect.bottom
        }
    }
}
