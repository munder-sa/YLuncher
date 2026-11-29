package com.gt8d.launcher.weather

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class WeatherRepositoryTest {
    private val minute = 60_000L
    private val sunny = CurrentWeather(WeatherIcon.CLEAR_DAY, 16.0, 48)
    private val dry = RainOutlook.None(List(6) { 0.0 })
    private fun point(lon: Double) = Location("network").apply { latitude = 0.0; longitude = lon }
    private var here: Location? = point(0.0)
    private var id = "test-id"
    private val currentCalls = mutableListOf<Double>()
    private val rainCalls = mutableListOf<String>()

    private fun TestScope.repository(
        current: suspend () -> CurrentWeather = { sunny },
        rain: suspend () -> RainOutlook = { dry },
    ) = WeatherRepository(
        location = { here }, clientId = { id },
        fetchCurrent = { _, lon -> currentCalls.add(lon); current() },
        fetchRain = { _, _, key -> rainCalls.add(key); rain() },
        clock = { testScheduler.currentTime }, io = StandardTestDispatcher(testScheduler),
    )

    @Test fun visibleScreensShareIntervalsAndResumeAtTheOriginalDeadline() = runTest {
        val repo = repository()
        val home = backgroundScope.launch { repo.whileVisible() }
        val panel = backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(WeatherState(sunny, dry), repo.state.value)
        home.cancelAndJoin()
        advanceTimeBy(10 * minute - 1)
        assertEquals(1, rainCalls.size)
        panel.cancelAndJoin()
        val reopened = backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(1, rainCalls.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(2, rainCalls.size)
        advanceTimeBy(20 * minute - 1)
        assertEquals(1, currentCalls.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(2, currentCalls.size)
        assertEquals(4, rainCalls.size)
        reopened.cancelAndJoin()
        advanceTimeBy(60 * minute)
        assertEquals(2, currentCalls.size)
        assertEquals(4, rainCalls.size)
        backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(3, currentCalls.size)
        assertEquals(5, rainCalls.size)
    }

    @Test fun missingCurrentRetriesEveryMinuteAndTemperatureAloneLastsThirtyMinutes() = runTest {
        val missing = CurrentWeather(null, null, null)
        var current = missing
        val repo = repository(current = { current })
        val visible = backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(WeatherState(missing, dry), repo.state.value)
        advanceTimeBy(minute - 1)
        visible.cancelAndJoin()
        backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(1, currentCalls.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(2, currentCalls.size)

        current = CurrentWeather(null, 0.0, null)
        advanceTimeBy(minute)
        assertEquals(2, currentCalls.size)
        runCurrent()
        assertEquals(3, currentCalls.size)
        assertEquals(WeatherState(current, dry), repo.state.value)
        assertEquals(1, rainCalls.size)
        advanceTimeBy(30 * minute)
        assertEquals(3, currentCalls.size)
        runCurrent()
        assertEquals(4, currentCalls.size)
    }

    @Test fun unknownRainAtExpiryRetriesAfterOneMinuteThenWaitsTenMinutes() = runTest {
        var rain: RainOutlook = dry
        val repo = repository { rain }
        backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        rain = RainOutlook.Unknown
        advanceTimeBy(10 * minute)
        assertEquals(1, rainCalls.size)
        runCurrent()
        assertEquals(2, rainCalls.size)
        assertEquals(WeatherState(sunny, RainOutlook.Unknown), repo.state.value)

        rain = dry
        advanceTimeBy(minute)
        assertEquals(2, rainCalls.size)
        runCurrent()
        assertEquals(3, rainCalls.size)
        assertEquals(WeatherState(sunny, dry), repo.state.value)
        advanceTimeBy(10 * minute)
        assertEquals(3, rainCalls.size)
        runCurrent()
        assertEquals(4, rainCalls.size)
        assertEquals(1, currentCalls.size)
    }

    @Test fun comparesMovementWithTheLastFetchLocation() = runTest {
        val repo = repository()
        backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        here = point(.0449) // 赤道上で約 4,998 m
        advanceTimeBy(minute)
        runCurrent()
        assertEquals(listOf(0.0), currentCalls)
        here = point(.0450) // 約 5,009 m
        advanceTimeBy(minute)
        runCurrent()
        assertEquals(listOf(0.0, .0450), currentCalls)
        assertEquals(1, rainCalls.size)
    }

    @Test fun losingPositionClearsEverythingAndRestoringItRefreshesImmediately() = runTest {
        val repo = repository()
        val visible = backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(WeatherState(sunny, dry), repo.state.value)
        visible.cancelAndJoin()
        here = null
        backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(WeatherState(), repo.state.value)
        assertEquals(1, currentCalls.size)
        assertEquals(1, rainCalls.size)
        here = point(0.0)
        advanceTimeBy(minute)
        runCurrent()
        assertEquals(WeatherState(sunny, dry), repo.state.value)
        assertEquals(2, currentCalls.size)
        assertEquals(2, rainCalls.size)
    }

    @Test fun blankOrRemovedIdSkipsYahooAndKeepsOpenMeteo() = runTest {
        id = " "
        val repo = repository()
        backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(WeatherState(sunny, RainOutlook.Unknown), repo.state.value)
        assertTrue(rainCalls.isEmpty())
        id = "new-id"
        advanceTimeBy(minute)
        runCurrent()
        assertEquals(WeatherState(sunny, dry), repo.state.value)
        id = ""
        advanceTimeBy(minute)
        runCurrent()
        assertEquals(WeatherState(sunny, RainOutlook.Unknown), repo.state.value)
        assertEquals(listOf("new-id"), rainCalls)
        assertEquals(1, currentCalls.size)
    }

    @Test fun slowRainDoesNotHoldBackCurrentAndStoppingCancelsIt() = runTest {
        val response = CompletableDeferred<RainOutlook>()
        val repo = repository { response.await() }
        val visible = backgroundScope.launch { repo.whileVisible() }
        runCurrent()
        assertEquals(WeatherState(sunny, RainOutlook.Unknown), repo.state.value)
        visible.cancelAndJoin()
        response.complete(dry)
        runCurrent()
        assertEquals(WeatherState(sunny, RainOutlook.Unknown), repo.state.value)
    }

    @Test fun lastPositionRequiresCoarsePermissionAndUsesTheNewestAllowedProvider() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = app.getSystemService(LocationManager::class.java)!!
        for ((index, provider) in listOf("network", "passive", "fused", "gps").withIndex()) {
            shadowOf(manager).setLastKnownLocation(provider, Location(provider).apply {
                elapsedRealtimeNanos = index + 1L
                time = 100L - index
            })
        }
        shadowOf(app).denyPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertNull(lastWeatherLocation(app))
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertEquals("fused", lastWeatherLocation(app)?.provider)
    }
}
