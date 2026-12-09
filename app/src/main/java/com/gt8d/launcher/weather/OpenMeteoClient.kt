package com.gt8d.launcher.weather

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class OpenMeteoClient(private val baseUrl: HttpUrl = "https://api.open-meteo.com/".toHttpUrl()) {
    suspend fun fetch(lat: Double, lon: Double): CurrentWeather {
        val url = baseUrl.newBuilder()
            .addPathSegments("v1/forecast")
            .addQueryParameter("latitude", roundedCoordinate(lat))
            .addQueryParameter("longitude", roundedCoordinate(lon))
            .addQueryParameter("current", "temperature_2m,relative_humidity_2m,weather_code,is_day")
            .addQueryParameter("timezone", "auto")
            .build()
        val current = fetchWeatherJson(url)?.get("current") as? JsonObject
        fun number(key: String) = (current?.get(key) as? JsonPrimitive)?.takeUnless { it.isString }
        val isDay = number("is_day")?.intOrNull
        val icon = number("weather_code")?.intOrNull
            ?.takeIf { it !in 0..2 || isDay == 0 || isDay == 1 }
            ?.let { weatherIconFor(it, isDay == 1) }
        return CurrentWeather(
            icon,
            number("temperature_2m")?.doubleOrNull?.takeIf { it.isFinite() },
            number("relative_humidity_2m")?.intOrNull?.takeIf { it in 0..100 },
        )
    }
}

private val weatherHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(10, TimeUnit.SECONDS)
    .build()

internal suspend fun fetchWeatherJson(url: HttpUrl, client: OkHttpClient = weatherHttpClient): JsonObject? = withContext(Dispatchers.IO) {
    val request = Request.Builder().url(url).header("Cache-Control", "no-cache, no-store").build()
    suspendCancellableCoroutine { continuation ->
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        val result = try {
            call.execute().use { response ->
                if (response.isSuccessful) Json.parseToJsonElement(response.body.string()) as? JsonObject else null
            }
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }
        continuation.resume(result)
    }
}
