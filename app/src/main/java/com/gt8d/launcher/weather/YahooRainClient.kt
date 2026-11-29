package com.gt8d.launcher.weather

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl

private val yahooDate = DateTimeFormatter.ofPattern("uuuuMMddHHmm", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

class YahooRainClient(private val baseUrl: HttpUrl = "https://map.yahooapis.jp/".toHttpUrl()) {
    suspend fun fetch(lat: Double, lon: Double, clientId: String): RainOutlook {
        if (clientId.isBlank()) return RainOutlook.Unknown
        val url = baseUrl.newBuilder()
            .addPathSegments("weather/V1/place")
            .addQueryParameter("coordinates", "${roundedCoordinate(lon)},${roundedCoordinate(lat)}")
            .addQueryParameter("appid", clientId)
            .addQueryParameter("output", "json")
            .addQueryParameter("interval", "10")
            .build()
        val features = fetchWeatherJson(url)?.get("Feature") as? JsonArray
        val feature = features?.firstOrNull() as? JsonObject
        val property = feature?.get("Property") as? JsonObject
        val list = property?.get("WeatherList") as? JsonObject
        val weather = list?.get("Weather") as? JsonArray ?: return RainOutlook.Unknown
        if (weather.size != 7) return RainOutlook.Unknown

        val rows = weather.filterIsInstance<JsonObject>()
        val observed = rows.singleOrNull { it["Type"] == JsonPrimitive("observation") } ?: return RainOutlook.Unknown
        val date = (observed["Date"] as? JsonPrimitive)?.content ?: return RainOutlook.Unknown
        if (date.length != 12) return RainOutlook.Unknown
        val observedAt = try {
            LocalDateTime.parse(date, yahooDate)
        } catch (_: DateTimeParseException) {
            return RainOutlook.Unknown
        }
        val forecasts = rows.filter { it["Type"] == JsonPrimitive("forecast") }.associateBy { it["Date"] }
        val nextMmH = (1..6).map { step ->
            val forecastDate = observedAt.plusMinutes(step * 10L).format(yahooDate)
            forecasts[JsonPrimitive(forecastDate)]?.rainfall()
        }
        return rainOutlookOf(observed.rainfall(), nextMmH)
    }

    private fun JsonObject.rainfall() = (get("Rainfall") as? JsonPrimitive)?.doubleOrNull
}
