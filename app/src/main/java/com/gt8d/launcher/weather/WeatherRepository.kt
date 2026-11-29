package com.gt8d.launcher.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val missingCurrent = CurrentWeather(null, null, null)

data class WeatherState(
    val current: CurrentWeather = missingCurrent,
    val rain: RainOutlook = RainOutlook.Unknown,
)

private const val MINUTE = 60_000L

internal class WeatherRepository(
    private val location: () -> Location?,
    private val clientId: () -> String,
    private val fetchCurrent: suspend (Double, Double) -> CurrentWeather,
    private val fetchRain: suspend (Double, Double, String) -> RainOutlook,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val latest = MutableStateFlow(WeatherState())
    val state = latest.asStateFlow()
    private val poller = Mutex()
    private var lastLocation: Location? = null
    private var currentAt = 0L
    private var currentRetryAt: Long? = null
    private val currentDueAt get() = currentRetryAt ?: lastLocation?.let { currentAt + 30 * MINUTE } ?: 0L
    private var rainId: String? = null
    private var rainAt = 0L
    private var rainRetryAt: Long? = null
    private val rainDueAt get() = rainRetryAt ?: rainId?.let { rainAt + 10 * MINUTE } ?: 0L

    // 同時に見える画面があっても、最後に残った画面が一つの取得ループを引き継ぐ。
    suspend fun whileVisible() = withContext(io) {
        poller.withLock {
            while (true) {
                val started = clock()
                refresh(started)
                var next = started + MINUTE
                if (currentDueAt > started) next = minOf(next, currentDueAt)
                if (rainDueAt > started) next = minOf(next, rainDueAt)
                delay((next - clock()).coerceAtLeast(1L))
            }
        }
    }

    private suspend fun refresh(now: Long) {
        val here = location()
        if (here == null) {
            lastLocation = null
            rainId = null
            latest.value = WeatherState()
            return
        }
        val id = clientId()
        val previous = lastLocation
        coroutineScope {
            if (now >= currentDueAt || (currentRetryAt == null && previous != null && previous.distanceTo(here) >= 5_000f)) {
                launch {
                    val result = fetchOr(missingCurrent) { fetchCurrent(here.latitude, here.longitude) }
                    latest.update { it.copy(current = result) }
                    if (result == missingCurrent) {
                        currentRetryAt = now + MINUTE
                    } else {
                        currentRetryAt = null
                        lastLocation = here
                        currentAt = now
                    }
                }
            }
            if (id.isBlank()) {
                rainId = null
                latest.update { it.copy(rain = RainOutlook.Unknown) }
            } else if (now >= rainDueAt || (rainRetryAt == null && rainId != id)) {
                latest.update { it.copy(rain = RainOutlook.Unknown) }
                launch {
                    val result = fetchOr(RainOutlook.Unknown) { fetchRain(here.latitude, here.longitude, id) }
                    if (id == clientId()) {
                        latest.update { it.copy(rain = result) }
                        if (result == RainOutlook.Unknown) {
                            rainRetryAt = now + MINUTE
                        } else {
                            rainRetryAt = null
                            rainId = id
                            rainAt = now
                        }
                    }
                }
            }
        }
    }

    private suspend fun <T> fetchOr(missing: T, fetch: suspend () -> T): T {
        val result = try {
            fetch()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            missing
        }
        currentCoroutineContext().ensureActive()
        return result
    }
}

internal fun lastWeatherLocation(context: Context): Location? {
    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    return listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: IllegalArgumentException) {
                null // この端末にはないプロバイダー
            } catch (_: SecurityException) {
                null
            }
        }.maxByOrNull { it.elapsedRealtimeNanos }
}
