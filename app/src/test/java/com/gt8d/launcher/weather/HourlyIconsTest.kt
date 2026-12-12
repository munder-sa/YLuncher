package com.gt8d.launcher.weather

import java.time.LocalDateTime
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
    private val midnight = LocalDateTime.of(2026, 12, 14, 0, 0)
    private val times = """["2026-12-14T00:00","2026-12-14T01:00","2026-12-14T02:00"]"""

    @Before fun setUp() {
        server.start()
        client = OpenMeteoClient(server.url("/"), includeHourlyIcons = true)
    }

    @After fun tearDown() = server.close()

    private suspend fun fetch(hourly: String, now: String = current): CurrentWeather {
        server.enqueue(MockResponse(body = """{"current":$now,"hourly":$hourly}"""))
        return client.fetch(0.0, 0.0)
    }

    @Test fun oneRequestReturnsDayAndNightIconsAcrossMidnight() = runBlocking {
        val result = fetch(
            """{"time":["2026-12-13T22:00","2026-12-13T23:00","2026-12-14T00:00",
                "2026-12-14T08:00","2026-12-14T09:00","2026-12-14T10:00"],
                "temperature_2m":[3,2,1,4,5,6],"weather_code":[0,1,2,0,1,2],"is_day":[0,0,0,1,1,1]}""",
        )
        val expected = listOf(
            HourlyTemperature(midnight.minusHours(2), 3.0, WeatherIcon.CLEAR_NIGHT),
            HourlyTemperature(midnight.minusHours(1), 2.0, WeatherIcon.MAINLY_CLEAR_NIGHT),
            HourlyTemperature(midnight, 1.0, WeatherIcon.PARTLY_CLOUDY_NIGHT),
            HourlyTemperature(midnight.plusHours(8), 4.0, WeatherIcon.CLEAR_DAY),
            HourlyTemperature(midnight.plusHours(9), 5.0, WeatherIcon.MAINLY_CLEAR_DAY),
            HourlyTemperature(midnight.plusHours(10), 6.0, WeatherIcon.PARTLY_CLOUDY_DAY),
        )
        assertEquals(rain.copy(hourly = expected), result)
        assertEquals(1, server.requestCount)
        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("temperature_2m,relative_humidity_2m,weather_code,is_day", url.queryParameter("current"))
        assertEquals("temperature_2m,weather_code,is_day", url.queryParameter("hourly"))
        assertEquals("14", url.queryParameter("forecast_hours"))
        assertEquals("auto", url.queryParameter("timezone"))
    }

    @Test fun malformedCodesAndDayFlagsNeverDefaultToClearOrShiftLaterIcons() = runBlocking {
        for (bad in listOf("null", "\"0\"", "false", "{}", "[]", "0.5", "-1", "999")) {
            val result = fetch(
                """{"time":$times,"temperature_2m":[1,2,3],"weather_code":[$bad,0,2],"is_day":[1,$bad,0]}""",
            )
            val expected = listOf(
                HourlyTemperature(midnight, 1.0),
                HourlyTemperature(midnight.plusHours(1), 2.0),
                HourlyTemperature(midnight.plusHours(2), 3.0, WeatherIcon.PARTLY_CLOUDY_NIGHT),
            )
            assertEquals(bad, rain.copy(hourly = expected), result)
        }
    }

    @Test fun onlyCodesZeroThroughTwoRequireDayFlags() = runBlocking {
        val result = fetch(
            """{"time":$times,"temperature_2m":[0,1,2],"weather_code":[1,2,71],"is_day":[2]}""",
        )
        val expected = listOf(
            HourlyTemperature(midnight, 0.0),
            HourlyTemperature(midnight.plusHours(1), 1.0),
            HourlyTemperature(midnight.plusHours(2), 2.0, WeatherIcon.SNOW),
        )
        assertEquals(rain.copy(hourly = expected), result)
    }

    @Test fun shortOrInvalidTemperatureArrayKeepsIconsAndPartialCurrent() = runBlocking {
        val short = fetch("""{"time":$times,"temperature_2m":[-1],"weather_code":[61,3,71]}""")
        val hours = listOf(
            HourlyTemperature(midnight, -1.0, WeatherIcon.RAIN),
            HourlyTemperature(midnight.plusHours(1), null, WeatherIcon.OVERCAST),
            HourlyTemperature(midnight.plusHours(2), null, WeatherIcon.SNOW),
        )
        assertEquals(rain.copy(hourly = hours), short)
        for (temperatures in listOf("[null,\"7\"]", "[{},true,1e999]", "null", "{}")) {
            val result = fetch(
                """{"time":$times,"temperature_2m":$temperatures,"weather_code":[61,3,0],"is_day":[null,{},1]}""",
                now = """{"weather_code":0,"relative_humidity_2m":87}""",
            )
            val expected = listOf(
                HourlyTemperature(midnight, null, WeatherIcon.RAIN),
                HourlyTemperature(midnight.plusHours(1), null, WeatherIcon.OVERCAST),
                HourlyTemperature(midnight.plusHours(2), null, WeatherIcon.CLEAR_DAY),
            )
            assertEquals(temperatures, CurrentWeather(null, null, 87, expected), result)
        }
    }

    @Test fun missingOrMalformedArraysDoNotDiscardTheOtherForecast() = runBlocking {
        val temperatures = listOf(
            HourlyTemperature(midnight, 1.0),
            HourlyTemperature(midnight.plusHours(1), null),
            HourlyTemperature(midnight.plusHours(2), -2.5),
        )
        val expected = rain.copy(hourly = temperatures)
        assertEquals(expected, fetch("""{"time":$times,"temperature_2m":[1,null,-2.5]}"""))
        assertEquals(expected, fetch("""{"time":$times,"temperature_2m":[1,null,-2.5],"weather_code":0,"is_day":[1]}"""))
        val icons = listOf(
            HourlyTemperature(midnight, null, WeatherIcon.FOG),
            HourlyTemperature(midnight.plusHours(1), null),
            HourlyTemperature(midnight.plusHours(2), null, WeatherIcon.RAIN),
        )
        assertEquals(rain.copy(hourly = icons), fetch("""{"time":$times,"weather_code":[45,0,61]}"""))
    }

    @Test fun badTimesAndShortCodesKeepOriginalIndicesAndExactTimes() = runBlocking {
        val result = fetch(
            """{"time":[null,"2026-12-14T00:15","2026-02-30T01:00","2026-12-14T02:00","2026-12-14T03:00"],
                "temperature_2m":[9,1,8,null,3],"weather_code":[0,61,3,2],"is_day":[1,1,1,0,1]}""",
        )
        val expected = listOf(
            HourlyTemperature(midnight.plusMinutes(15), 1.0, WeatherIcon.RAIN),
            HourlyTemperature(midnight.plusHours(2), null, WeatherIcon.PARTLY_CLOUDY_NIGHT),
            HourlyTemperature(midnight.plusHours(3), 3.0),
        )
        assertEquals(rain.copy(hourly = expected), result)
    }

    @Test fun invalidForecastKeepsCurrentAndValidForecastCannotPreventRetry() = runBlocking {
        assertEquals(rain, fetch("""{"time":{},"temperature_2m":[1],"weather_code":[61]}"""))
        val hourly = """{"time":$times,"temperature_2m":[1,2,3],"weather_code":[61,3,71]}"""
        val missing = CurrentWeather(null, null, null)
        assertEquals(missing, fetch(hourly, now = "null"))
        assertEquals(missing, fetch(hourly, now = """{"weather_code":0,"is_day":"1","temperature_2m":"7"}"""))
        assertEquals(3, server.requestCount)
    }
}
