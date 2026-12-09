package com.gt8d.launcher.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenMeteoClientTest {
    private val server = MockWebServer()
    private lateinit var client: OpenMeteoClient

    @Before fun setUp() {
        server.start()
        client = OpenMeteoClient(server.url("/"))
    }

    @After fun tearDown() = server.close()

    @Test fun cancellationStopsCallWhileReadingBody() = runBlocking {
        val reading = CompletableDeferred<Call>()
        val http = OkHttpClient.Builder().eventListener(object : EventListener() {
            override fun responseBodyStart(call: Call) { reading.complete(call) }
        }).build()
        // Keep the second byte pending on the open HTTP/1.1 connection.
        server.enqueue(MockResponse.Builder().body("{").setHeader("Content-Length", "2").build())
        var cancelled: CancellationException? = null
        val fetch = launch {
            try {
                fetchWeatherJson(server.url("/"), http)
                error("cancelled fetch returned")
            } catch (e: CancellationException) {
                cancelled = e
                throw e
            }
        }
        withTimeout(5_000) {
            val call = reading.await()
            fetch.cancelAndJoin()
            assertTrue(call.isCanceled())
            assertNotNull(cancelled)
        }
    }

    @Test fun requestsCurrentWeatherWithRoundedCoordinates() = runBlocking {
        server.enqueue(MockResponse(body = """{"current":{"temperature_2m":-1.6,"relative_humidity_2m":76,"weather_code":2,"is_day":0}}"""))
        assertEquals(CurrentWeather(WeatherIcon.PARTLY_CLOUDY_NIGHT, -1.6, 76), client.fetch(35.125, -139.756))
        val url = server.takeRequest().url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("35.13", url.queryParameter("latitude"))
        assertEquals("-139.76", url.queryParameter("longitude"))
        assertEquals("temperature_2m,relative_humidity_2m,weather_code,is_day", url.queryParameter("current"))
        assertEquals("auto", url.queryParameter("timezone"))
    }

    @Test fun keepsAvailableFieldsWhenOtherFieldsAreMissingOrMalformed() = runBlocking {
        server.enqueue(MockResponse(body = """{"current":{"weather_code":61,"temperature_2m":{}}}"""))
        assertEquals(CurrentWeather(WeatherIcon.RAIN, null, null), client.fetch(0.0, 0.0))
        server.enqueue(MockResponse(body = """{"current":{"weather_code":1,"temperature_2m":12.5,"relative_humidity_2m":80}}"""))
        assertEquals(CurrentWeather(null, 12.5, 80), client.fetch(0.0, 0.0))
        server.enqueue(MockResponse(body = """{"current":{"relative_humidity_2m":46}}"""))
        assertEquals(CurrentWeather(null, null, 46), client.fetch(0.0, 0.0))
    }

    @Test fun httpErrorMakesAllFieldsMissing() = runBlocking {
        server.enqueue(MockResponse.Builder().code(500).body("""{"current":{"temperature_2m":13}}""").build())
        assertEquals(CurrentWeather(null, null, null), client.fetch(0.0, 0.0))
    }

    @Test fun brokenJsonMakesAllFieldsMissing() = runBlocking {
        server.enqueue(MockResponse(body = """{"current":{"""))
        assertEquals(CurrentWeather(null, null, null), client.fetch(0.0, 0.0))
    }
}
