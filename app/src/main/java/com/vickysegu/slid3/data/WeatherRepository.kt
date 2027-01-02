package com.vickysegu.slid3.data

import com.vickysegu.slid3.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/**
 * Lightweight zero-dependency live weather fetcher using Open-Meteo API.
 * Defaults to Padang, Indonesia (-0.9471, 100.4172) and gracefully falls back on offline.
 */
object WeatherRepository {
    suspend fun fetchCurrentWeather(
        lat: Double = -0.9471,
        lon: Double = 100.4172
    ): WeatherInfo = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code&timezone=auto"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6500
                readTimeout = 6500
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val current = JSONObject(body).getJSONObject("current")
                    val temp = current.optDouble("temperature_2m", 29.0).roundToInt()
                    val humidity = current.optInt("relative_humidity_2m", 75)
                    val code = current.optInt("weather_code", 1)
                    val (icon, label) = decodeWmo(code)
                    WeatherInfo(
                        tempC = temp,
                        humidity = humidity,
                        icon = icon,
                        condition = label,
                        isLive = true
                    )
                } else {
                    WeatherInfo(isLive = false)
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse {
            WeatherInfo(isLive = false)
        }
    }

    private fun decodeWmo(code: Int): Pair<String, String> = when (code) {
        0 -> "☀" to "Cerah"
        1, 2 -> "⛅" to "Cerah Berawan"
        3 -> "☁" to "Berawan"
        45, 48 -> "🌫" to "Berkabut"
        51, 53, 55, 56, 57 -> "🌦" to "Gerimis"
        61, 63, 65, 66, 67 -> "🌧" to "Hujan"
        71, 73, 75, 77 -> "❄" to "Salju"
        80, 81, 82 -> "🌧" to "Hujan Deras"
        95, 96, 99 -> "⛈" to "Badai Petir"
        else -> "⛅" to "Berawan"
    }
}
