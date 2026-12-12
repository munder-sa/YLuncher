package com.gt8d.launcher.weather

import java.time.LocalDateTime

data class HourlyTemperature(
    val time: LocalDateTime,
    val temperatureC: Double?,
    val icon: WeatherIcon? = null,
)

data class CurrentWeather(
    val icon: WeatherIcon?,
    val temperatureC: Double?,
    val humidityPercent: Int?,
    val hourly: List<HourlyTemperature> = emptyList(),
)

enum class WeatherIcon {
    CLEAR_DAY, CLEAR_NIGHT,
    MAINLY_CLEAR_DAY, MAINLY_CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY, PARTLY_CLOUDY_NIGHT,
    OVERCAST, FOG, FREEZING_FOG, DRIZZLE, FREEZING_DRIZZLE, RAIN, FREEZING_RAIN,
    SNOW, SNOW_GRAINS, RAIN_SHOWERS, SNOW_SHOWERS, THUNDERSTORM, THUNDERSTORM_WITH_HAIL,
}

fun weatherIconFor(wmoCode: Int, isDay: Boolean): WeatherIcon? = when (wmoCode) {
    0 -> if (isDay) WeatherIcon.CLEAR_DAY else WeatherIcon.CLEAR_NIGHT
    1 -> if (isDay) WeatherIcon.MAINLY_CLEAR_DAY else WeatherIcon.MAINLY_CLEAR_NIGHT
    2 -> if (isDay) WeatherIcon.PARTLY_CLOUDY_DAY else WeatherIcon.PARTLY_CLOUDY_NIGHT
    3 -> WeatherIcon.OVERCAST
    45 -> WeatherIcon.FOG
    48 -> WeatherIcon.FREEZING_FOG
    51, 53, 55 -> WeatherIcon.DRIZZLE
    56, 57 -> WeatherIcon.FREEZING_DRIZZLE
    61, 63, 65 -> WeatherIcon.RAIN
    66, 67 -> WeatherIcon.FREEZING_RAIN
    71, 73, 75 -> WeatherIcon.SNOW
    77 -> WeatherIcon.SNOW_GRAINS
    80, 81, 82 -> WeatherIcon.RAIN_SHOWERS
    85, 86 -> WeatherIcon.SNOW_SHOWERS
    95 -> WeatherIcon.THUNDERSTORM
    96, 99 -> WeatherIcon.THUNDERSTORM_WITH_HAIL
    else -> null
}

sealed interface RainOutlook {
    val nextMmH: List<Double>?

    data class StartsIn(val minutes: Int, override val nextMmH: List<Double>) : RainOutlook
    data class StopsIn(val minutes: Int, override val nextMmH: List<Double>) : RainOutlook
    data class AllHour(override val nextMmH: List<Double>) : RainOutlook
    data class None(override val nextMmH: List<Double>) : RainOutlook
    data object Unknown : RainOutlook {
        override val nextMmH: List<Double>? = null
    }
}

private const val RAIN_THRESHOLD_MM_H = 0.1
private fun Double?.validRainfall() = this?.takeIf { it.isFinite() && it >= 0.0 }

fun rainOutlookOf(nowMmH: Double?, nextMmH: List<Double?>): RainOutlook {
    val now = nowMmH.validRainfall() ?: return RainOutlook.Unknown
    if (nextMmH.size != 6) return RainOutlook.Unknown
    val forecast = nextMmH.map { it.validRainfall() ?: return RainOutlook.Unknown }
    val raining = now >= RAIN_THRESHOLD_MM_H
    val change = forecast.indexOfFirst { (it >= RAIN_THRESHOLD_MM_H) != raining }
    if (change == -1) return if (raining) RainOutlook.AllHour(forecast) else RainOutlook.None(forecast)
    val minutes = (change + 1) * 10
    return if (raining) RainOutlook.StopsIn(minutes, forecast) else RainOutlook.StartsIn(minutes, forecast)
}
