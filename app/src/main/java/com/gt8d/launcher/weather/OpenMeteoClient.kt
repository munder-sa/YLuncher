package com.gt8d.launcher.weather

import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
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
            .addQueryParameter("hourly", "temperature_2m")
            .addQueryParameter("forecast_hours", "14")
            .addQueryParameter("timezone", "auto")
            .build()
        val response = fetchWeatherJson(url)
        val current = response?.get("current") as? JsonObject
        fun number(key: String) = (current?.get(key) as? JsonPrimitive)?.takeUnless { it.isString }
        val isDay = number("is_day")?.intOrNull
        val icon = number("weather_code")?.intOrNull
            ?.takeIf { it !in 0..2 || isDay == 0 || isDay == 1 }
            ?.let { weatherIconFor(it, isDay == 1) }
        val temperature = current?.get("temperature_2m").temperatureC()
        val humidity = number("relative_humidity_2m")?.intOrNull?.takeIf { it in 0..100 }
        // WeatherRepository は全項目が欠損した CurrentWeather との一致で再試行を決める。
        if (icon == null && temperature == null && humidity == null) return CurrentWeather(null, null, null)
        return CurrentWeather(icon, temperature, humidity, parseHourly(response?.get("hourly")))
    }

    private fun JsonElement?.temperatureC(): Double? =
        (this as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull?.takeIf { it.isFinite() }

    private fun parseHourly(hourly: JsonElement?): List<HourlyTemperature> {
        if (hourly !is JsonObject) return emptyList()
        val times = hourly["time"] as? JsonArray ?: return emptyList()
        val temperatures = hourly["temperature_2m"] as? JsonArray ?: return emptyList()
        if (times.size != temperatures.size) return emptyList()
        return try {
            times.mapIndexed { index, element ->
                if (element !is JsonPrimitive || !element.isString) return emptyList()
                HourlyTemperature(LocalDateTime.parse(element.content), temperatures[index].temperatureC())
            }
        } catch (_: DateTimeParseException) {
            emptyList()
        }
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
