package com.aioperatingsys.adi.data.weather

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class WeatherSnapshot(
  val tempC: Double,
  val condition: String,
  val symbol: String,
  val city: String,
  val fetchedAtMs: Long,
) {
  fun formatCompact(celsius: Boolean): String {
    val temp = if (celsius) tempC else (tempC * 9.0 / 5.0) + 32.0
    val unit = if (celsius) "°C" else "°F"
    return "$symbol ${temp.roundToInt()}$unit"
  }
}

/**
 * Lightweight, zero-key, battery-friendly weather client backed by Open-Meteo.
 * Caches results in SharedPreferences for 30 minutes so Home resumes don't
 * wake the network radio unnecessarily.
 */
object AdiWeatherRepository {

  private const val PREFS_NAME = "adi_secure_prefs"
  private const val KEY_TEMP_C = "weather_temp_c"
  private const val KEY_CONDITION = "weather_condition"
  private const val KEY_SYMBOL = "weather_symbol"
  private const val KEY_CITY_CACHED = "weather_city_cached"
  private const val KEY_FETCHED_AT = "weather_fetched_at_ms"
  private const val CACHE_TTL_MS = 30 * 60 * 1000L // 30 minutes

  fun loadCached(context: Context): WeatherSnapshot? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
    if (fetchedAt == 0L) return null
    return WeatherSnapshot(
      tempC = prefs.getFloat(KEY_TEMP_C, 0f).toDouble(),
      condition = prefs.getString(KEY_CONDITION, "").orEmpty(),
      symbol = prefs.getString(KEY_SYMBOL, "🌤").orEmpty(),
      city = prefs.getString(KEY_CITY_CACHED, "").orEmpty(),
      fetchedAtMs = fetchedAt,
    )
  }

  suspend fun fetchIfStale(
    context: Context,
    cityQuery: String,
    forceRefresh: Boolean = false,
  ): WeatherSnapshot? = withContext(Dispatchers.IO) {
    val targetCity = cityQuery.trim().ifEmpty { "New Delhi" }
    val cached = loadCached(context)
    val now = System.currentTimeMillis()
    if (!forceRefresh && cached != null &&
      cached.city.equals(targetCity, ignoreCase = true) &&
      now - cached.fetchedAtMs < CACHE_TTL_MS
    ) {
      return@withContext cached
    }

    runCatching {
      // 1. Resolve city -> lat/lon using free Open-Meteo Geocoding API
      val encoded = URLEncoder.encode(targetCity, "UTF-8")
      val geoRaw = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&format=json")
      val results = JSONObject(geoRaw).optJSONArray("results") ?: return@runCatching cached
      if (results.length() == 0) return@runCatching cached
      val first = results.getJSONObject(0)
      val lat = first.getDouble("latitude")
      val lon = first.getDouble("longitude")
      val resolvedName = first.optString("name", targetCity)

      // 2. Fetch current temperature & WMO weather code
      val wxRaw = httpGet(
        "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto",
      )
      val current = JSONObject(wxRaw).getJSONObject("current")
      val tempC = current.getDouble("temperature_2m")
      val code = current.optInt("weather_code", 0)
      val (symbol, condition) = mapWmoCode(code)

      val snap = WeatherSnapshot(
        tempC = tempC,
        condition = condition,
        symbol = symbol,
        city = resolvedName,
        fetchedAtMs = now,
      )
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putFloat(KEY_TEMP_C, tempC.toFloat())
        .putString(KEY_CONDITION, condition)
        .putString(KEY_SYMBOL, symbol)
        .putString(KEY_CITY_CACHED, targetCity)
        .putLong(KEY_FETCHED_AT, now)
        .apply()
      snap
    }.getOrDefault(cached)
  }

  private fun httpGet(url: String): String {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 8_000
      readTimeout = 10_000
    }
    val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    conn.disconnect()
    return text
  }

  internal fun mapWmoCode(code: Int): Pair<String, String> = when (code) {
    0 -> "☀️" to "Clear"
    1, 2 -> "🌤" to "Partly cloudy"
    3 -> "☁️" to "Cloudy"
    45, 48 -> "🌫" to "Fog"
    51, 53, 55, 56, 57 -> "🌦" to "Drizzle"
    61, 63, 65, 66, 67, 80, 81, 82 -> "🌧" to "Rain"
    71, 73, 75, 77, 85, 86 -> "❄️" to "Snow"
    95, 96, 99 -> "⛈" to "Storm"
    else -> "🌤" to "Fair"
  }
}
