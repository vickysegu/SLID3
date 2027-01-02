package com.vickysegu.slid3.data

import com.vickysegu.slid3.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * Lightweight zero-dependency live weather fetcher using Open-Meteo Geocoding + Forecast API.
 * Supports any city name typed by the user and gracefully falls back on offline.
 */
object WeatherRepository {
    suspend fun fetchWeatherForCity(cityQuery: String): WeatherInfo = withContext(Dispatchers.IO) {
        val cleanCity = cityQuery.trim().ifEmpty { "Padang" }
        var resolvedName = cleanCity
        var lat = -0.9471
        var lon = 100.4172

        // 1) Resolve city coordinates via Open-Meteo Geocoding API (no API key needed)
        runCatching {
            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=id&format=json"
            val geoBody = httpGet(geoUrl)
            if (geoBody != null) {
                val results = JSONObject(geoBody).optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val first = results.getJSONObject(0)
                    resolvedName = first.optString("name", cleanCity)
                    lat = first.optDouble("latitude", lat)
                    lon = first.optDouble("longitude", lon)
                }
            }
        }

        // 2) Fetch live weather for resolved coordinates
        runCatching {
            val endpoint =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code&timezone=auto"
            val body = httpGet(endpoint) ?: return@withContext WeatherInfo(cityName = resolvedName, isLive = false)
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.optDouble("temperature_2m", 29.0).roundToInt()
            val humidity = current.optInt("relative_humidity_2m", 75)
            val code = current.optInt("weather_code", 1)
            val (icon, label) = decodeWmo(code)
            WeatherInfo(
                cityName = resolvedName,
                tempC = temp,
                humidity = humidity,
                icon = icon,
                condition = label,
                isLive = true
            )
        }.getOrElse {
            WeatherInfo(cityName = resolvedName, isLive = false)
        }
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6500
            readTimeout = 6500
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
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
