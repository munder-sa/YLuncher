package com.gt8d.launcher.weather

import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class HourlyIconsTest {
    private val server = MockWebServer()
    private lateinit var client: OpenMeteoClient
    private val current = """{"weather_code":61,"temperature_2m":2.5,"relative_humidity_2m":87}"""
    private val rain = CurrentWeather(WeatherIcon.RAIN, 2.5, 87)
    private val first = LocalDate.of(2026, 12, 14)
    private val dates = """["2026-12-14","2026-12-15","2026-12-16"]"""

    @Before fun setUp() {
        server.start()
        client = OpenMeteoClient(server.url("/"))
    }

    @After fun tearDown() = server.close()

    private suspend fun fetch(daily: String, now: String = current): CurrentWeather {
        server.enqueue(MockResponse(body = """{"current":$now,"daily":$daily}"""))
        return client.fetch(0.0, 0.0)
    }

    @Test fun oneRequestReturnsNightCurrentAndDaytimeDailyIcons() = runBlocking {
        val result = fetch(
            """{"time":["2026-12-14","2026-12-15"],"weather_code":[0,2]}""",
            now = """{"weather_code":0,"is_day":0,"temperature_2m":2.5,"relative_humidity_2m":87}""",
        )
        val expected = listOf(
            DailyWeather(first, WeatherIcon.CLEAR_DAY),
            DailyWeather(first.plusDays(1), WeatherIcon.PARTLY_CLOUDY_DAY),
        )
        assertEquals(CurrentWeather(WeatherIcon.CLEAR_NIGHT, 2.5, 87, expected), result)
        assertEquals(1, server.requestCount)
        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals(setOf("latitude", "longitude", "current", "daily", "forecast_days", "timezone"), url.queryParameterNames)
        assertEquals(6, url.querySize)
        assertEquals("temperature_2m,relative_humidity_2m,weather_code,is_day", url.queryParameter("current"))
        assertEquals("weather_code", url.queryParameter("daily"))
        assertEquals("2", url.queryParameter("forecast_days"))
        assertEquals("auto", url.queryParameter("timezone"))
    }

    @Test fun currentDayFlagNeverChangesTheDailyIcons() = runBlocking {
        val daily = """{"time":$dates,"weather_code":[0,1,2],"is_day":[0,0,0]}"""
        val expected = listOf(
            DailyWeather(first, WeatherIcon.CLEAR_DAY),
            DailyWeather(first.plusDays(1), WeatherIcon.MAINLY_CLEAR_DAY),
            DailyWeather(first.plusDays(2), WeatherIcon.PARTLY_CLOUDY_DAY),
        )
        val night = listOf(WeatherIcon.CLEAR_NIGHT, WeatherIcon.MAINLY_CLEAR_NIGHT, WeatherIcon.PARTLY_CLOUDY_NIGHT)
        for (code in 0..2) {
            assertEquals(CurrentWeather(night[code], null, null, expected),
                fetch(daily, now = """{"weather_code":$code,"is_day":0}"""))
            assertEquals(CurrentWeather(expected[code].icon, null, null, expected),
                fetch(daily, now = """{"weather_code":$code,"is_day":1}"""))
        }
        assertEquals(6, server.requestCount)
    }

    @Test fun malformedDailyCodesAndCurrentDayFlagsNeverDefaultToClearOrShiftLaterIcons() = runBlocking {
        val cases = listOf("null", "\"0\"", "false", "{}", "[]", "0.5", "-1", "999", "2147483648")
        for (bad in cases) {
            val result = fetch(
                """{"time":$dates,"weather_code":[$bad,0,2]}""",
                now = """{"weather_code":0,"is_day":$bad,"temperature_2m":2.5}""",
            )
            val expected = listOf(
                DailyWeather(first, null),
                DailyWeather(first.plusDays(1), WeatherIcon.CLEAR_DAY),
                DailyWeather(first.plusDays(2), WeatherIcon.PARTLY_CLOUDY_DAY),
            )
            assertEquals(bad, CurrentWeather(null, 2.5, null, expected), result)
        }
        assertEquals(cases.size, server.requestCount)
    }

    @Test fun missingDayFlagOnlyAffectsCurrentCodesZeroThroughTwo() = runBlocking {
        val daily = """{"time":$dates,"weather_code":[1,2,71]}"""
        val expected = listOf(
            DailyWeather(first, WeatherIcon.MAINLY_CLEAR_DAY),
            DailyWeather(first.plusDays(1), WeatherIcon.PARTLY_CLOUDY_DAY),
            DailyWeather(first.plusDays(2), WeatherIcon.SNOW),
        )
        for (code in 0..2) {
            val result = fetch(daily, now = """{"weather_code":$code,"relative_humidity_2m":87}""")
            assertEquals(CurrentWeather(null, null, 87, expected), result)
        }
        assertEquals(rain.copy(daily = expected), fetch(daily))
    }

    @Test fun shortOrInvalidCodeArrayKeepsDatesAndPartialCurrent() = runBlocking {
        val short = fetch("""{"time":$dates,"weather_code":[61]}""")
        val days = listOf(
            DailyWeather(first, WeatherIcon.RAIN),
            DailyWeather(first.plusDays(1), null),
            DailyWeather(first.plusDays(2), null),
        )
        assertEquals(rain.copy(daily = days), short)
        val expected = (0L..2L).map { DailyWeather(first.plusDays(it), null) }
        for (codes in listOf("[null,\"0\"]", "[{},true,1e999]", "null", "{}", "[]", "\"0\"")) {
            val result = fetch(
                """{"time":$dates,"weather_code":$codes}""",
                now = """{"weather_code":0,"relative_humidity_2m":87}""",
            )
            assertEquals(codes, CurrentWeather(null, null, 87, expected), result)
        }
    }

    @Test fun missingScalarAndExtraCodesNeverChangeTheDates() = runBlocking {
        val expected = rain.copy(daily = (0L..2L).map { DailyWeather(first.plusDays(it), null) })
        assertEquals(expected, fetch("""{"time":$dates}"""))
        assertEquals(expected, fetch("""{"time":$dates,"weather_code":0}"""))
        val icons = listOf(
            DailyWeather(first, WeatherIcon.FOG),
            DailyWeather(first.plusDays(1), null),
            DailyWeather(first.plusDays(2), WeatherIcon.RAIN),
        )
        assertEquals(rain.copy(daily = icons), fetch("""{"time":$dates,"weather_code":[45,null,61,0]}"""))
    }

    @Test fun badDatesAndShortCodesKeepOriginalIndicesAndExactDates() = runBlocking {
        val result = fetch(
            """{"time":[null,"2026-12-14","2026-02-30","2026-12-16","2026-12-17"],
                "weather_code":[0,61,3,2]}""",
        )
        val expected = listOf(
            DailyWeather(first, WeatherIcon.RAIN),
            DailyWeather(first.plusDays(2), WeatherIcon.PARTLY_CLOUDY_DAY),
            DailyWeather(first.plusDays(3), null),
        )
        assertEquals(rain.copy(daily = expected), result)
    }

    @Test fun invalidForecastKeepsCurrentAndValidForecastCannotPreventRetry() = runBlocking {
        assertEquals(rain, fetch("""{"time":{},"weather_code":[61]}"""))
        val daily = """{"time":$dates,"weather_code":[61,3,71]}"""
        val missing = CurrentWeather(null, null, null)
        assertEquals(missing, fetch(daily, now = "null"))
        assertEquals(missing, fetch(daily, now = """{"weather_code":0,"is_day":"1","temperature_2m":"7"}"""))
        assertEquals(3, server.requestCount)
    }
}
