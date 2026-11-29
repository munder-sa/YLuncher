package com.gt8d.launcher.weather

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class YahooRainClientTest {
    private val server = MockWebServer()
    private lateinit var client: YahooRainClient

    private fun row(type: String, date: String, rainfall: Double) =
        """{"Type":"$type","Date":"$date","Rainfall":$rainfall}"""

    private val rows = listOf(
        row("forecast", "202701010020", 1.2),
        row("forecast", "202612312350", 0.0),
        row("forecast", "202701010030", 0.4),
        row("observation", "202612312340", 0.0),
        row("forecast", "202701010000", 0.1),
        row("forecast", "202701010010", 0.8),
        row("forecast", "202701010040", 0.0),
    )

    private fun body(entries: List<String>) =
        """{"Feature":[{"Property":{"WeatherList":{"Weather":[${entries.joinToString(",")}]}}}]}"""

    @Before fun setUp() {
        server.start()
        client = YahooRainClient(server.url("/"))
    }

    @After fun tearDown() = server.close()

    @Test fun usesDatedSlotsAcrossMidnightAndSendsLongitudeFirst() = runBlocking {
        server.enqueue(MockResponse(body = body(rows)))
        val expected = RainOutlook.StartsIn(20, listOf(0.0, 0.1, 0.8, 1.2, 0.4, 0.0))
        assertEquals(expected, client.fetch(-35.125, 139.754, "test+id"))
        val url = server.takeRequest().url
        assertEquals("/weather/V1/place", url.encodedPath)
        assertEquals("139.75,-35.13", url.queryParameter("coordinates"))
        assertEquals("test+id", url.queryParameter("appid"))
        assertEquals("json", url.queryParameter("output"))
        assertEquals("10", url.queryParameter("interval"))
    }

    @Test fun blankClientIdSkipsRequest() = runBlocking {
        for (clientId in listOf("", "  ")) {
            server.enqueue(MockResponse(body = body(rows)))
            assertEquals(RainOutlook.Unknown, client.fetch(0.0, 0.0, clientId))
        }
        assertEquals(0, server.requestCount)
    }

    @Test fun httpErrorsReturnUnknownEvenAfterASuccessfulFetch() = runBlocking {
        server.enqueue(MockResponse(body = body(rows)))
        assertEquals(RainOutlook.StartsIn(20, listOf(0.0, 0.1, 0.8, 1.2, 0.4, 0.0)), client.fetch(0.0, 0.0, "test"))
        for (code in listOf(400, 503)) {
            server.enqueue(MockResponse.Builder().code(code).body(body(rows)).build())
            assertEquals(RainOutlook.Unknown, client.fetch(0.0, 0.0, "test"))
        }
        assertEquals(3, server.requestCount)
    }

    @Test fun brokenJsonReturnsUnknown() = runBlocking {
        server.enqueue(MockResponse(body = """{"Feature":["""))
        assertEquals(RainOutlook.Unknown, client.fetch(0.0, 0.0, "test"))
    }

    @Test fun incompleteForecastReturnsUnknown() = runBlocking {
        server.enqueue(MockResponse(body = body(rows.dropLast(1))))
        assertEquals(RainOutlook.Unknown, client.fetch(0.0, 0.0, "test"))
    }

    @Test fun wrongDateOrTypeCannotFillAMissingSlot() = runBlocking {
        for (replacement in listOf(rows.first(), row("forecast", "202701010041", 0.0), row("observation", "202701010040", 0.0))) {
            server.enqueue(MockResponse(body = body(rows.dropLast(1) + replacement)))
            assertEquals(RainOutlook.Unknown, client.fetch(0.0, 0.0, "test"))
        }
    }
}
