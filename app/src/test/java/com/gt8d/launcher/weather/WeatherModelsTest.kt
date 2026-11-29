package com.gt8d.launcher.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherModelsTest {
    @Test fun clearSkiesDistinguishDayAndNight() {
        assertEquals(WeatherIcon.CLEAR_DAY, weatherIconFor(0, true))
        assertEquals(WeatherIcon.CLEAR_NIGHT, weatherIconFor(0, false))
        assertEquals(WeatherIcon.MAINLY_CLEAR_DAY, weatherIconFor(1, true))
        assertEquals(WeatherIcon.MAINLY_CLEAR_NIGHT, weatherIconFor(1, false))
        assertEquals(WeatherIcon.PARTLY_CLOUDY_DAY, weatherIconFor(2, true))
        assertEquals(WeatherIcon.PARTLY_CLOUDY_NIGHT, weatherIconFor(2, false))
    }

    @Test fun otherWmoGroupsHaveTheSameIconDayAndNight() {
        val groups = mapOf(
            WeatherIcon.OVERCAST to listOf(3),
            WeatherIcon.FOG to listOf(45),
            WeatherIcon.FREEZING_FOG to listOf(48),
            WeatherIcon.DRIZZLE to listOf(51, 53, 55),
            WeatherIcon.FREEZING_DRIZZLE to listOf(56, 57),
            WeatherIcon.RAIN to listOf(61, 63, 65),
            WeatherIcon.FREEZING_RAIN to listOf(66, 67),
            WeatherIcon.SNOW to listOf(71, 73, 75),
            WeatherIcon.SNOW_GRAINS to listOf(77),
            WeatherIcon.RAIN_SHOWERS to listOf(80, 81, 82),
            WeatherIcon.SNOW_SHOWERS to listOf(85, 86),
            WeatherIcon.THUNDERSTORM to listOf(95),
            WeatherIcon.THUNDERSTORM_WITH_HAIL to listOf(96, 99),
        )
        for ((icon, codes) in groups) {
            for (code in codes) {
                assertEquals("day code $code", icon, weatherIconFor(code, true))
                assertEquals("night code $code", icon, weatherIconFor(code, false))
            }
        }
        assertNull(weatherIconFor(52, true))
        assertNull(weatherIconFor(-1, false))
    }

    @Test fun firstWetForecastStartsRain() {
        val forecast = listOf(0.0, 0.1, 0.8, 1.2, 0.4, 0.0)
        assertEquals(RainOutlook.StartsIn(20, forecast), rainOutlookOf(0.0, forecast))
    }

    @Test fun firstDryForecastStopsRain() {
        val forecast = listOf(0.6, 0.0, 0.0, 0.0, 0.0, 0.0)
        assertEquals(RainOutlook.StopsIn(20, forecast), rainOutlookOf(1.4, forecast))
    }

    @Test fun rainThresholdAppliesToObservationAndAllSixForecasts() {
        val dry = List(6) { 0.099 }
        val wet = List(6) { 0.1 }
        assertEquals(RainOutlook.None(dry), rainOutlookOf(0.0, dry))
        assertEquals(RainOutlook.AllHour(wet), rainOutlookOf(0.1, wet))
        assertEquals(RainOutlook.StopsIn(10, dry), rainOutlookOf(0.1, dry))
        val lastWet = dry.take(5) + 0.1
        assertEquals(RainOutlook.StartsIn(60, lastWet), rainOutlookOf(0.099, lastWet))
    }

    @Test fun invalidObservationOrForecastMakesTheWholeHourUnknown() {
        val wet = List(6) { 1.0 }
        for (bad in listOf(null, -0.01, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(RainOutlook.Unknown, rainOutlookOf(bad, wet))
            assertEquals(RainOutlook.Unknown, rainOutlookOf(0.0, wet.take(5) + bad))
        }
        assertEquals(RainOutlook.Unknown, rainOutlookOf(0.0, wet.dropLast(1)))
        assertEquals(RainOutlook.Unknown, rainOutlookOf(0.0, wet + 0.0))
        assertNull(RainOutlook.Unknown.nextMmH)
    }
}
