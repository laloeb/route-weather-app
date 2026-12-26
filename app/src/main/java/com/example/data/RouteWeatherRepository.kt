package com.example.data

import com.example.domain.HourlyForecast
import com.example.domain.LatLon
import com.example.domain.PlaceSuggestion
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class RouteWeatherRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    private val coordRegex = Regex("^(-?\\d+(\\.\\d+)?)\\s*,\\s*(-?\\d+(\\.\\d+)?)$")
    private val suggestionCache = ConcurrentHashMap<String, List<PlaceSuggestion>>()
    private val reverseGeocodeCache = ConcurrentHashMap<String, String>()

    private companion object {
        const val USER_AGENT = "RoadTripWeatherAndroid/1.0"
        const val NORTH_AMERICA_BBOX = "-170.0,14.5,-52.0,72.0"
        const val US_CENTER_LAT = "39.8283"
        const val US_CENTER_LON = "-98.5795"
        const val MAX_SUGGESTIONS = 5
        val NORTH_AMERICA_CODES = setOf("US", "CA", "MX", "PR")
        val US_CODES = setOf("US", "PR")
        val STATE_ABBREVS = mapOf(
            "alabama" to "AL", "alaska" to "AK", "arizona" to "AZ", "arkansas" to "AR",
            "california" to "CA", "colorado" to "CO", "connecticut" to "CT", "delaware" to "DE",
            "district of columbia" to "DC", "florida" to "FL", "georgia" to "GA", "hawaii" to "HI",
            "idaho" to "ID", "illinois" to "IL", "indiana" to "IN", "iowa" to "IA",
            "kansas" to "KS", "kentucky" to "KY", "louisiana" to "LA", "maine" to "ME",
            "maryland" to "MD", "massachusetts" to "MA", "michigan" to "MI", "minnesota" to "MN",
            "mississippi" to "MS", "missouri" to "MO", "montana" to "MT", "nebraska" to "NE",
            "nevada" to "NV", "new hampshire" to "NH", "new jersey" to "NJ", "new mexico" to "NM",
            "new york" to "NY", "north carolina" to "NC", "north dakota" to "ND", "ohio" to "OH",
            "oklahoma" to "OK", "oregon" to "OR", "pennsylvania" to "PA", "rhode island" to "RI",
            "south carolina" to "SC", "south dakota" to "SD", "tennessee" to "TN", "texas" to "TX",
            "utah" to "UT", "vermont" to "VT", "virginia" to "VA", "washington" to "WA",
            "west virginia" to "WV", "wisconsin" to "WI", "wyoming" to "WY",
            "puerto rico" to "PR",
            "alberta" to "AB", "british columbia" to "BC", "manitoba" to "MB", "new brunswick" to "NB",
            "newfoundland and labrador" to "NL", "nova scotia" to "NS", "ontario" to "ON",
            "prince edward island" to "PE", "quebec" to "QC", "québec" to "QC", "saskatchewan" to "SK",
            "northwest territories" to "NT", "nunavut" to "NU", "yukon" to "YT"
        )
    }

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
            .addQueryParameter("past_days", "2")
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

    fun autocompleteCacheCount(): Int = suggestionCache.size + reverseGeocodeCache.size

    fun clearAutocompleteCache(): Int {
        val count = suggestionCache.size + reverseGeocodeCache.size
        suggestionCache.clear()
        reverseGeocodeCache.clear()
        return count
    }

    suspend fun reverseGeocodePlace(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        val key = String.format(Locale.US, "%.2f,%.2f", lat, lon)
        reverseGeocodeCache[key]?.let { return@withContext it }

        val resolved = runCatching {
            val url = "https://photon.komoot.io/reverse".toHttpUrl().newBuilder()
                .addQueryParameter("lat", String.format(Locale.US, "%.4f", lat))
                .addQueryParameter("lon", String.format(Locale.US, "%.4f", lon))
                .addQueryParameter("lang", "en")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()

            val shortClient = client.newBuilder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .build()

            shortClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use ""
                parseReversePhotonTown(response.body?.string().orEmpty())
            }
        }.getOrDefault("")

        if (resolved.isNotBlank()) {
            reverseGeocodeCache[key] = resolved
        }
        resolved
    }

    private fun parseReversePhotonTown(body: String): String {
        if (body.isBlank()) return ""
        val features = JSONObject(body).optJSONArray("features") ?: return ""
        if (features.length() == 0) return ""

        val props = features.optJSONObject(0)?.optJSONObject("properties") ?: return ""
        val city = props.optString("city").trim()
        val town = props.optString("town").trim()
        val village = props.optString("village").trim()
        val municipality = props.optString("municipality").trim()
        val locality = props.optString("locality").trim()
        val county = props.optString("county").trim()
        val name = props.optString("name").trim()
        val stateRaw = props.optString("state").trim()

        val place = listOf(city, town, village, municipality, locality, county, name)
            .firstOrNull { it.isNotBlank() }
            ?: return ""

        val region = STATE_ABBREVS[stateRaw.lowercase(Locale.US)] ?: stateRaw
        return if (region.isNotBlank() && !region.equals(place, ignoreCase = true)) {
            "$place, $region"
        } else {
            place
        }
    }

    suspend fun searchPlaceSuggestions(query: String): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 3 || coordRegex.matches(trimmed)) {
            return@withContext emptyList()
        }

        val cacheKey = trimmed.lowercase(Locale.US)
        suggestionCache[cacheKey]?.let { return@withContext it }

        var anyRequestSucceeded = false

        // Primary: Photon (full addresses, landmarks, cities) restricted to North America bbox
        val photonResults = runCatching {
            val url = "https://photon.komoot.io/api".toHttpUrl().newBuilder()
                .addQueryParameter("q", trimmed)
                .addQueryParameter("limit", "10")
                .addQueryParameter("lang", "en")
                .addQueryParameter("bbox", NORTH_AMERICA_BBOX)
                .addQueryParameter("lat", US_CENTER_LAT)
                .addQueryParameter("lon", US_CENTER_LON)
                .addQueryParameter("zoom", "6")
                .addQueryParameter("location_bias_scale", "0.35")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    emptyList()
                } else {
                    anyRequestSucceeded = true
                    parsePhotonSuggestions(response.body?.string().orEmpty())
                }
            }
        }.getOrDefault(emptyList())

        val rawSuggestions = if (photonResults.isNotEmpty()) {
            photonResults
        } else {
            // Fallback: Open-Meteo Geocoding filtered strictly to North America
            runCatching {
                val cityQuery = trimmed.substringBefore(",").trim()
                val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
                    .addQueryParameter("name", cityQuery)
                    .addQueryParameter("count", "15")
                    .addQueryParameter("language", "en")
                    .addQueryParameter("format", "json")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        emptyList()
                    } else {
                        anyRequestSucceeded = true
                        parseOpenMeteoSuggestions(response.body?.string().orEmpty())
                    }
                }
            }.getOrDefault(emptyList())
        }

        val ranked = rankAndDeduplicateSuggestions(rawSuggestions)
        if (anyRequestSucceeded) {
            suggestionCache[cacheKey] = ranked
        }
        ranked
    }

    private fun parsePhotonSuggestions(body: String): List<PlaceSuggestion> {
        if (body.isBlank()) return emptyList()
        val features = JSONObject(body).optJSONArray("features") ?: return emptyList()
        val results = ArrayList<PlaceSuggestion>(features.length())

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val props = feature.optJSONObject("properties") ?: continue
            val coords = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
            if (coords.length() < 2) continue

            val countryCode = props.optString("countrycode").uppercase(Locale.US)
            if (countryCode !in NORTH_AMERICA_CODES) continue

            val lon = coords.optDouble(0, Double.NaN)
            val lat = coords.optDouble(1, Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val houseNumber = props.optString("housenumber").trim()
            val street = props.optString("street").trim()
            val name = props.optString("name").trim()
            val city = props.optString("city").trim()
            val state = props.optString("state").trim()
            val country = props.optString("country").trim()

            val primaryText = when {
                houseNumber.isNotEmpty() && street.isNotEmpty() -> "$houseNumber $street"
                street.isNotEmpty() && name.isEmpty() -> street
                name.isNotEmpty() -> name
                city.isNotEmpty() -> city
                else -> state
            }
            if (primaryText.isBlank()) continue

            val secondaryParts = buildList {
                if (city.isNotEmpty() && !city.equals(primaryText, ignoreCase = true)) {
                    add(city)
                }
                if (state.isNotEmpty() && !state.equals(primaryText, ignoreCase = true)) {
                    add(state)
                }
                if (country.isNotEmpty()) {
                    add(country)
                }
            }
            val secondaryText = secondaryParts.joinToString(", ")

            val displayParts = buildList {
                add(primaryText)
                if (city.isNotEmpty() && !city.equals(primaryText, ignoreCase = true)) add(city)
                if (state.isNotEmpty() && !state.equals(primaryText, ignoreCase = true)) add(state)
                if (countryCode !in US_CODES && country.isNotEmpty()) add(country)
            }
            val displayLabel = displayParts.joinToString(", ")
            val shortName = listOf(primaryText, state)
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase(Locale.US) }
                .joinToString(", ")
                .ifBlank { primaryText }

            results.add(
                PlaceSuggestion(
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    displayLabel = displayLabel,
                    countryCode = countryCode,
                    location = LatLon(lat = lat, lon = lon, name = shortName)
                )
            )
        }
        return results
    }

    private fun parseOpenMeteoSuggestions(body: String): List<PlaceSuggestion> {
        if (body.isBlank()) return emptyList()
        val items = JSONObject(body).optJSONArray("results") ?: return emptyList()
        val results = ArrayList<PlaceSuggestion>(items.length())

        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val countryCode = item.optString("country_code").uppercase(Locale.US)
            if (countryCode !in NORTH_AMERICA_CODES) continue

            val lat = item.optDouble("latitude", Double.NaN)
            val lon = item.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val name = item.optString("name").trim()
            val admin1 = item.optString("admin1").trim()
            val country = item.optString("country").trim()
            if (name.isBlank()) continue

            val secondaryText = listOf(admin1, country)
                .filter { it.isNotBlank() }
                .joinToString(", ")
            val displayLabel = buildList {
                add(name)
                if (admin1.isNotEmpty()) add(admin1)
                if (countryCode !in US_CODES && country.isNotEmpty()) add(country)
            }.joinToString(", ")

            results.add(
                PlaceSuggestion(
                    primaryText = name,
                    secondaryText = secondaryText,
                    displayLabel = displayLabel,
                    countryCode = countryCode,
                    location = LatLon(
                        lat = lat,
                        lon = lon,
                        name = listOf(name, admin1).filter { it.isNotBlank() }.joinToString(", ").ifBlank { name }
                    )
                )
            )
        }
        return results
    }

    private fun rankAndDeduplicateSuggestions(items: List<PlaceSuggestion>): List<PlaceSuggestion> {
        val seen = HashSet<String>()
        val unique = items.filter { item ->
            seen.add(item.displayLabel.lowercase(Locale.US))
        }
        // Stable sort puts US/PR matches first while preserving relevance order within each group
        return unique
            .sortedBy { if (it.countryCode in US_CODES) 0 else 1 }
            .take(MAX_SUGGESTIONS)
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
