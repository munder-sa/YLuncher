package com.gt8d.launcher.weather

import android.content.Context

internal class WeatherSecrets(context: Context) {
    private val prefs = context.getSharedPreferences("weather_secrets", Context.MODE_PRIVATE)

    fun clientId(): String = prefs.getString("client_id", null).orEmpty()

    fun save(clientId: String) {
        prefs.edit().putString("client_id", clientId.trim()).apply()
    }

    fun clear() {
        prefs.edit().remove("client_id").apply()
    }
}
