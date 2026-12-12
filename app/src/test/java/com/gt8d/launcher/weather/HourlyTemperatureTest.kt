package com.gt8d.launcher.weather

import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class HourlyTemperatureTest {
    private val server = MockWebServer()
    private lateinit var client: OpenMeteoClient
    private val current = """{"weather_code":61,"temperature_2m":2.5,"relative_humidity_2m":87}"""
    private val rain = CurrentWeather(WeatherIcon.RAIN, 2.5, 87)
    private val midnight = LocalDateTime.of(2026, 12, 14, 0, 0)

    @Before fun setUp() {
        server.start()
        client = OpenMeteoClient(server.url("/"))
    }

    @After fun tearDown() = server.close()

    private suspend fun fetch(hourly: String, now: String = current): CurrentWeather {
        server.enqueue(MockResponse(body = """{"current":$now,"hourly":$hourly}"""))
        return client.fetch(0.0, 0.0)
    }

    @Test fun oneRequestReturnsAllLocalHoursAcrossMidnight() = runBlocking {
        val result = fetch(
            """{"time":["2026-12-13T22:00","2026-12-13T23:00","2026-12-14T00:00",
                "2026-12-14T01:00","2026-12-14T02:00"],"temperature_2m":[2.5,1,0,-1.25,-2]}""",
        )
        val expected = listOf(
            HourlyTemperature(midnight.minusHours(2), 2.5),
            HourlyTemperature(midnight.minusHours(1), 1.0),
            HourlyTemperature(midnight, 0.0),
            HourlyTemperature(midnight.plusHours(1), -1.25),
            HourlyTemperature(midnight.plusHours(2), -2.0),
        )
        assertEquals(rain.copy(hourly = expected), result)
        assertEquals(1, server.requestCount)
        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("temperature_2m,relative_humidity_2m,weather_code,is_day", url.queryParameter("current"))
        assertEquals("temperature_2m", url.queryParameter("hourly"))
        assertEquals("14", url.queryParameter("forecast_hours"))
        assertEquals("auto", url.queryParameter("timezone"))
    }

    @Test fun missingAndInvalidTemperaturesKeepTheirTimesAndLaterValues() = runBlocking {
        val result = fetch(
            """{"time":["2026-12-14T00:00","2026-12-14T01:00","2026-12-14T02:00","2026-12-14T03:00",
                "2026-12-14T04:00","2026-12-14T05:00"],"temperature_2m":[null,"7",{},true,1e999,3.5]}""",
            now = """{"relative_humidity_2m":87}""",
        )
        val expected = (0L..5L).map { HourlyTemperature(midnight.plusHours(it), if (it == 5L) 3.5 else null) }
        assertEquals(CurrentWeather(null, null, 87, expected), result)
        assertEquals(1, server.requestCount)
    }

    @Test fun malformedHourlyDataNeverDiscardsCurrentOrReturnsMisalignedHours() = runBlocking {
        val cases = listOf(
            "null", "[]", "{}",
            """{"time":["2026-12-14T00:00"]}""",
            """{"time":"2026-12-14T00:00","temperature_2m":[1]}""",
            """{"time":["2026-12-14T00:00"],"temperature_2m":{}}""",
            """{"time":["2026-12-14T00:00"],"temperature_2m":[1,2]}""",
            """{"time":["2026-12-14T00:00","2026-12-14T01:00"],"temperature_2m":[1]}""",
            """{"time":["2026-12-14T00:00","2026-02-30T01:00"],"temperature_2m":[1,2]}""",
            """{"time":[null],"temperature_2m":[1]}""",
            """{"time":[{}],"temperature_2m":[1]}""",
        )
        for (bad in cases) assertEquals(bad, rain, fetch(bad))
        assertEquals(cases.size, server.requestCount)
    }

    @Test fun validForecastCannotMaskMissingCurrentForRetry() = runBlocking {
        val hourly = """{"time":["2026-12-14T00:00"],"temperature_2m":[10]}"""
        val missing = CurrentWeather(null, null, null)
        assertEquals(missing, fetch(hourly, now = "null"))
        assertEquals(missing, fetch(hourly, now = """{"temperature_2m":"10","relative_humidity_2m":101,"weather_code":0}"""))
        assertEquals(2, server.requestCount)
    }
}
