package com.example.data

import com.example.domain.HourlyForecast
import com.example.domain.LatLon
import com.example.domain.RouteCheckpoint
import com.example.domain.RouteResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit

class RouteWeatherRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    private val coordRegex = Regex("^(-?\\d+(\\.\\d+)?)\\s*,\\s*(-?\\d+(\\.\\d+)?)$")

    suspend fun geocodePlace(query: String): LatLon = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            throw IOException("Please enter both a starting point and a destination.")
        }

        // Direct "lat, lon" input (e.g., from GPS button)
        val match = coordRegex.matchEntire(trimmed)
        if (match != null) {
            val lat = match.groupValues[1].toDouble()
            val lon = match.groupValues[3].toDouble()
            return@withContext LatLon(
                lat = lat,
                lon = lon,
                name = String.format(Locale.US, "GPS (%.3f, %.3f)", lat, lon)
            )
        }

        // Primary: Nominatim OpenStreetMap
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val request = Request.Builder()
                .url("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded")
                .header("Accept", "application/json")
                .header("User-Agent", "RoadTripWeatherAndroid/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val arr = JSONArray(body)
                    if (arr.length() > 0) {
                        val first = arr.getJSONObject(0)
                        val displayName = first.optString("display_name", trimmed)
                            .split(",")
                            .take(2)
                            .joinToString(",")
                            .trim()
                        return@withContext LatLon(
                            lat = first.getString("lat").toDouble(),
                            lon = first.getString("lon").toDouble(),
                            name = displayName.ifEmpty { trimmed }
                        )
                    }
                }
            }
        }

        // Fallback: Open-Meteo Geocoding API
        val cityOnly = trimmed.substringBefore(",").trim()
        val omUrl = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
            .addQueryParameter("name", cityOnly)
            .addQueryParameter("count", "1")
            .addQueryParameter("language", "en")
            .addQueryParameter("format", "json")
            .build()
        val omRequest = Request.Builder()
            .url(omUrl)
            .header("Accept", "application/json")
            .build()
        client.newCall(omRequest).execute().use { response ->
            if (response.isSuccessful) {
                val root = JSONObject(response.body?.string().orEmpty())
                val results = root.optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val first = results.getJSONObject(0)
                    val name = listOf(first.optString("name"), first.optString("admin1"))
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    return@withContext LatLon(
                        lat = first.getDouble("latitude"),
                        lon = first.getDouble("longitude"),
                        name = name.ifEmpty { trimmed }
                    )
                }
            }
        }

        throw IOException("Could not find location: \"$trimmed\". Try a city and state like \"Chicago, IL\".")
    }

    suspend fun fetchRoute(origin: LatLon, dest: LatLon): RouteResult = withContext(Dispatchers.IO) {
        val url = String.format(
            Locale.US,
            "https://router.project-osrm.org/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson",
            origin.lon,
            origin.lat,
            dest.lon,
            dest.lat
        )
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "RoadTripWeatherAndroid/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Routing service is temporarily busy. Please try again in a moment.")
            }
            val root = JSONObject(response.body?.string().orEmpty())
            val code = root.optString("code")
            val routes = root.optJSONArray("routes")
            if (code != "Ok" || routes == null || routes.length() == 0) {
                throw IOException("No driving route found between these two locations.")
            }

            val route = routes.getJSONObject(0)
            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val points = ArrayList<LatLon>(coords.length())
            for (i in 0 until coords.length()) {
                val pair = coords.getJSONArray(i)
                points.add(LatLon(lat = pair.getDouble(1), lon = pair.getDouble(0)))
            }

            RouteResult(
                points = points,
                distanceMeters = route.getDouble("distance"),
                durationSeconds = route.getDouble("duration")
            )
        }
    }

    suspend fun fetchBatchWeather(
        checkpoints: List<RouteCheckpoint>
    ): List<RouteCheckpoint> = withContext(Dispatchers.IO) {
        if (checkpoints.isEmpty()) return@withContext emptyList()

        val lats = checkpoints.joinToString(",") { String.format(Locale.US, "%.4f", it.lat) }
        val lons = checkpoints.joinToString(",") { String.format(Locale.US, "%.4f", it.lon) }

        val url = "https://api.open-meteo.com/v1/forecast".toHttpUrl().newBuilder()
            .addQueryParameter("latitude", lats)
            .addQueryParameter("longitude", lons)
            .addQueryParameter(
                "hourly",
                "temperature_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,wind_gusts_10m"
            )
            .addQueryParameter("temperature_unit", "fahrenheit")
            .addQueryParameter("wind_speed_unit", "mph")
            .addQueryParameter("precipitation_unit", "inch")
            .addQueryParameter("timezone", "GMT")
            .addQueryParameter("forecast_days", "3")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Weather service request failed. Please try again.")
            }
            val body = response.body?.string().orEmpty().trim()
            val list: List<JSONObject> = if (body.startsWith("[")) {
                val arr = JSONArray(body)
                List(arr.length()) { arr.getJSONObject(it) }
            } else {
                listOf(JSONObject(body))
            }

            checkpoints.mapIndexed { idx, cp ->
                val hourly = list.getOrNull(idx)?.optJSONObject("hourly")
                val forecast = hourly?.let(::parseHourlyForecast)
                cp.copy(forecast = forecast)
            }
        }
    }

    private fun parseHourlyForecast(hourly: JSONObject): HourlyForecast? {
        val timesArr = hourly.optJSONArray("time") ?: return null
        val n = timesArr.length()
        if (n == 0) return null

        val timesMs = LongArray(n) { i ->
            parseGmtTimestampMs(timesArr.getString(i))
        }
        val tempArr = hourly.optJSONArray("temperature_2m")
        val probArr = hourly.optJSONArray("precipitation_probability")
        val precipArr = hourly.optJSONArray("precipitation")
        val codeArr = hourly.optJSONArray("weather_code")
        val windArr = hourly.optJSONArray("wind_speed_10m")
        val gustArr = hourly.optJSONArray("wind_gusts_10m")

        return HourlyForecast(
            timesMs = timesMs,
            tempF = DoubleArray(n) { i -> tempArr?.optDoubleOrZero(i) ?: 0.0 },
            precipProb = IntArray(n) { i -> probArr?.optIntOrZero(i) ?: 0 },
            precipInch = DoubleArray(n) { i -> precipArr?.optDoubleOrZero(i) ?: 0.0 },
            weatherCode = IntArray(n) { i -> codeArr?.optIntOrZero(i) ?: 0 },
            windMph = DoubleArray(n) { i -> windArr?.optDoubleOrZero(i) ?: 0.0 },
            gustsMph = DoubleArray(n) { i -> gustArr?.optDoubleOrZero(i) ?: 0.0 }
        )
    }

    private fun parseGmtTimestampMs(raw: String): Long {
        val iso = when {
            raw.endsWith("Z") -> raw
            raw.length == 16 -> "$raw:00Z"
            else -> "${raw}Z"
        }
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(0L)
    }

    private fun JSONArray.optDoubleOrZero(index: Int): Double {
        if (index >= length() || isNull(index)) return 0.0
        val v = optDouble(index, 0.0)
        return if (v.isNaN() || v.isInfinite()) 0.0 else v
    }

    private fun JSONArray.optIntOrZero(index: Int): Int {
        if (index >= length() || isNull(index)) return 0
        return optInt(index, 0)
    }
}
