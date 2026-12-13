package com.gt8d.launcher.weather

import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class HourlyTemperatureTest {
    private val server = MockWebServer()
    private lateinit var client: OpenMeteoClient
    private val current = """{"weather_code":61,"temperature_2m":2.5,"relative_humidity_2m":87}"""
    private val rain = CurrentWeather(WeatherIcon.RAIN, 2.5, 87)
    private val yearEnd = LocalDate.of(2026, 12, 31)

    @Before fun setUp() {
        server.start()
        client = OpenMeteoClient(server.url("/"))
    }

    @After fun tearDown() = server.close()

    private suspend fun fetch(daily: String, now: String = current): CurrentWeather {
        server.enqueue(MockResponse(body = """{"current":$now,"daily":$daily}"""))
        return client.fetch(0.0, 0.0)
    }

    @Test fun oneRequestReturnsBothLocalDatesAcrossNewYear() = runBlocking {
        val result = fetch(
            """{"time":["2026-12-31","2027-01-01"],"weather_code":[3,71]}""",
        )
        val expected = listOf(
            DailyWeather(yearEnd, WeatherIcon.OVERCAST),
            DailyWeather(LocalDate.of(2027, 1, 1), WeatherIcon.SNOW),
        )
        assertEquals(rain.copy(daily = expected), result)
        assertEquals(1, server.requestCount)
        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("temperature_2m,relative_humidity_2m,weather_code,is_day", url.queryParameter("current"))
        assertEquals("weather_code", url.queryParameter("daily"))
        assertEquals("2", url.queryParameter("forecast_days"))
        assertEquals("auto", url.queryParameter("timezone"))
        assertFalse("hourly" in url.queryParameterNames)
        assertFalse("forecast_hours" in url.queryParameterNames)
    }

    @Test fun missingAndInvalidCodesKeepTheirDatesAndLaterValues() = runBlocking {
        val result = fetch(
            """{"time":["2026-12-31","2027-01-01","2027-01-02","2027-01-03","2027-01-04","2027-01-05"],
                "weather_code":[null,"61",{},true,1e999,95]}""",
            now = """{"relative_humidity_2m":87}""",
        )
        val expected = (0L..5L).map {
            DailyWeather(yearEnd.plusDays(it), if (it == 5L) WeatherIcon.THUNDERSTORM else null)
        }
        assertEquals(CurrentWeather(null, null, 87, expected), result)
        assertEquals(1, server.requestCount)
    }

    @Test fun malformedDailyDataNeverDiscardsCurrentOrInventsDates() = runBlocking {
        val cases = listOf(
            "null", "[]", "{}", "true", "0",
            """{"weather_code":[0]}""",
            """{"time":"2026-12-31","weather_code":[1]}""",
            """{"time":null,"weather_code":[1]}""",
            """{"time":[],"weather_code":[1]}""",
            """{"time":["2026-12-31T00:00"],"weather_code":[1]}""",
            """{"time":["2026-02-29"],"weather_code":[1]}""",
            """{"time":[null],"weather_code":[1]}""",
            """{"time":[{}],"weather_code":[1]}""",
            """{"time":[20261231,false,[],""],"weather_code":[0,1,2,3]}""",
        )
        for (bad in cases) assertEquals(bad, rain, fetch(bad))
        assertEquals(cases.size, server.requestCount)
    }

    @Test fun invalidEntriesBetweenValidDatesDoNotShiftLeapDayCode() = runBlocking {
        val result = fetch(
            """{"time":["2028-02-28",{},false,20280229,"2028-02-29T00:00","2028-02-29"],
                "weather_code":[45,0,1,2,3,99]}""",
        )
        val expected = listOf(
            DailyWeather(LocalDate.of(2028, 2, 28), WeatherIcon.FOG),
            DailyWeather(LocalDate.of(2028, 2, 29), WeatherIcon.THUNDERSTORM_WITH_HAIL),
        )
        assertEquals(rain.copy(daily = expected), result)
        assertEquals(1, server.requestCount)
    }

    @Test fun validForecastCannotMaskMissingCurrentForRetry() = runBlocking {
        val daily = """{"time":["2026-12-31"],"weather_code":[0]}"""
        val missing = CurrentWeather(null, null, null)
        assertEquals(missing, fetch(daily, now = "null"))
        assertEquals(missing, fetch(daily, now = """{"temperature_2m":"10","relative_humidity_2m":101,"weather_code":0}"""))
        assertEquals(missing, fetch(daily, now = "{}"))
        server.enqueue(MockResponse(body = """{"daily":$daily}"""))
        assertEquals(missing, client.fetch(0.0, 0.0))
        assertEquals(4, server.requestCount)
    }
}
