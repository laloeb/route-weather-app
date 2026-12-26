package com.example.domain

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object RouteMath {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val METERS_PER_MILE = 1_609.344
    private const val METERS_PER_KM = 1_000.0
    private const val MAX_SHIFT_MINUTES = 1440
    private val CANDIDATE_DELTAS_MIN = listOf(15, 30, 60, 120, 180, 240, 360)

    private val shortTime12Formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val shortTime24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dayTime12Formatter = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.getDefault())
    private val dayTime24Formatter = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault())

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val sinHalfLat = sin(dLat / 2.0)
        val sinHalfLon = sin(dLon / 2.0)
        val a = sinHalfLat * sinHalfLat + cos(rLat1) * cos(rLat2) * sinHalfLon * sinHalfLon
        return EARTH_RADIUS_METERS * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }

    fun sampleCheckpoints(
        routePoints: List<LatLon>,
        totalDistanceMeters: Double,
        totalDriveSeconds: Double
    ): List<RouteCheckpoint> {
        if (routePoints.isEmpty()) return emptyList()
        if (routePoints.size == 1) {
            return listOf(
                RouteCheckpoint(
                    index = 0,
                    lat = routePoints.first().lat,
                    lon = routePoints.first().lon,
                    distanceMiles = 0.0,
                    driveSeconds = 0.0
                )
            )
        }

        val targetCount = min(16, max(10, (totalDistanceMeters / 80_000.0).roundToInt() + 2))
        val cumulativeDistances = DoubleArray(routePoints.size)
        for (i in 1 until routePoints.size) {
            val prev = routePoints[i - 1]
            val curr = routePoints[i]
            cumulativeDistances[i] = cumulativeDistances[i - 1] +
                haversineMeters(prev.lat, prev.lon, curr.lat, curr.lon)
        }

        val polylineTotal = cumulativeDistances.last().takeIf { it > 0.0 } ?: totalDistanceMeters
        val checkpoints = ArrayList<RouteCheckpoint>(targetCount)

        for (k in 0 until targetCount) {
            val fraction = k.toDouble() / (targetCount - 1).toDouble()
            val targetDist = fraction * polylineTotal

            val (lat, lon) = when {
                k == 0 -> routePoints.first().lat to routePoints.first().lon
                k == targetCount - 1 -> routePoints.last().lat to routePoints.last().lon
                else -> interpolateAlongPolyline(routePoints, cumulativeDistances, targetDist)
            }

            checkpoints.add(
                RouteCheckpoint(
                    index = k,
                    lat = lat,
                    lon = lon,
                    distanceMiles = (fraction * totalDistanceMeters) / METERS_PER_MILE,
                    driveSeconds = fraction * totalDriveSeconds
                )
            )
        }
        return checkpoints
    }

    private fun interpolateAlongPolyline(
        routePoints: List<LatLon>,
        cumulativeDistances: DoubleArray,
        targetDist: Double
    ): Pair<Double, Double> {
        var idx = 1
        while (idx < cumulativeDistances.lastIndex && cumulativeDistances[idx] < targetDist) {
            idx++
        }
        val prevDist = cumulativeDistances[idx - 1]
        val currDist = cumulativeDistances[idx]
        val segLen = currDist - prevDist
        val prevPt = routePoints[idx - 1]
        val currPt = routePoints[idx]
        if (segLen <= 0.0) {
            return currPt.lat to currPt.lon
        }
        val t = ((targetDist - prevDist) / segLen).coerceIn(0.0, 1.0)
        val lat = prevPt.lat + (currPt.lat - prevPt.lat) * t
        val lon = prevPt.lon + (currPt.lon - prevPt.lon) * t
        return lat to lon
    }

    fun downsamplePoints(points: List<LatLon>, maxPoints: Int): List<LatLon> {
        if (points.size <= maxPoints || maxPoints < 2) return points
        val step = ceil((points.size - 1).toDouble() / (maxPoints - 1).toDouble()).toInt().coerceAtLeast(1)
        val result = ArrayList<LatLon>(maxPoints + 1)
        var i = 0
        while (i < points.size) {
            result.add(points[i])
            i += step
        }
        if (result.last() != points.last()) {
            result.add(points.last())
        }
        return result
    }

    fun computePitStopsUpTo(
        driveSeconds: Double,
        totalDriveSeconds: Double,
        pace: PaceConfig
    ): Int {
        val driveHrs = driveSeconds / 3600.0
        val totalDriveHrs = totalDriveSeconds / 3600.0
        var stopMin = 0

        if (pace.freqHrs > 0.0 && pace.stopMin > 0) {
            val numStops = floor((driveHrs - 0.15) / pace.freqHrs).toInt()
            if (numStops > 0) {
                stopMin += numStops * pace.stopMin
            }
        }

        if (pace.mealMin > 0 && totalDriveHrs >= pace.mealThresholdHrs) {
            if (driveHrs >= totalDriveHrs * 0.5) {
                stopMin += pace.mealMin
            }
        }

        return stopMin
    }

    fun lookupCachedWeather(
        forecast: HourlyForecast?,
        targetMs: Long,
        thresholds: RiskThresholds = RiskThresholds()
    ): ResolvedWeather? {
        if (forecast == null || forecast.timesMs.isEmpty()) return null
        val times = forecast.timesMs
        var bestIdx = 0
        var minDiff = abs(times[0] - targetMs)

        for (i in 1 until times.size) {
            val diff = abs(times[i] - targetMs)
            if (diff < minDiff) {
                minDiff = diff
                bestIdx = i
            }
        }

        val tempF = forecast.tempF.getOrElse(bestIdx) { 0.0 }.roundToInt()
        val precipProb = forecast.precipProb.getOrElse(bestIdx) { 0 }
        val precipRaw = forecast.precipInch.getOrElse(bestIdx) { 0.0 }
        val precipInch = (precipRaw * 100.0).roundToInt() / 100.0
        val windMph = forecast.windMph.getOrElse(bestIdx) { 0.0 }.roundToInt()
        val gustsMph = forecast.gustsMph.getOrElse(bestIdx) { 0.0 }.roundToInt()
        val code = forecast.weatherCode.getOrElse(bestIdx) { 0 }

        var hasRecentNonClearWeather = false
        if (thresholds.dryRoadLookbackHours > 0) {
            val lookbackStartMs = targetMs - thresholds.dryRoadLookbackHours * 3_600_000L
            for (i in times.indices) {
                val t = times[i]
                if (t in lookbackStartMs..targetMs) {
                    val pastPrecip = forecast.precipInch.getOrElse(i) { 0.0 }
                    val pastCode = forecast.weatherCode.getOrElse(i) { 0 }
                    if (pastPrecip > 0.0 || pastCode !in 0..3) {
                        hasRecentNonClearWeather = true
                        break
                    }
                }
            }
        }

        val wmo = WmoWeatherMapper.map(
            code = code,
            windGustsMph = gustsMph,
            precipInch = precipInch,
            tempF = tempF,
            hasRecentNonClearWeather24h = hasRecentNonClearWeather,
            thresholds = thresholds
        )

        return ResolvedWeather(
            tempF = tempF,
            precipProb = precipProb,
            precipInch = precipInch,
            windMph = windMph,
            gustsMph = gustsMph,
            code = code,
            wmo = wmo
        )
    }

    fun evaluateRouteAtOffset(
        checkpoints: List<RouteCheckpoint>,
        totalDriveSeconds: Double,
        baseDepartureMs: Long,
        offsetMinutes: Int,
        pace: PaceConfig,
        thresholds: RiskThresholds = RiskThresholds()
    ): RouteEvaluation {
        val startMs = baseDepartureMs + offsetMinutes * 60_000L
        var hazardCount = 0
        var cautionCount = 0
        var prevStopMin = 0

        val evaluated = checkpoints.map { cp ->
            val cumStopMin = computePitStopsUpTo(cp.driveSeconds, totalDriveSeconds, pace)
            val addedStopHere = cumStopMin - prevStopMin
            prevStopMin = cumStopMin

            val etaMs = startMs + (cp.driveSeconds * 1000.0).toLong() + cumStopMin * 60_000L
            val weather = lookupCachedWeather(cp.forecast, etaMs, thresholds)
            when (weather?.wmo?.risk) {
                WeatherRisk.HAZARD -> hazardCount++
                WeatherRisk.CAUTION -> cautionCount++
                else -> Unit
            }

            EvaluatedCheckpoint(
                index = cp.index,
                lat = cp.lat,
                lon = cp.lon,
                distanceMiles = cp.distanceMiles,
                driveSeconds = cp.driveSeconds,
                etaMs = etaMs,
                cumStopMin = cumStopMin,
                addedStopHere = addedStopHere,
                weather = weather,
                placeName = cp.placeName
            )
        }

        val arrivalMs = evaluated.lastOrNull()?.etaMs ?: startMs
        return RouteEvaluation(
            checkpoints = evaluated,
            hazardCount = hazardCount,
            cautionCount = cautionCount,
            totalStopMin = prevStopMin,
            startMs = startMs,
            arrivalMs = arrivalMs
        )
    }

    fun computeSmartInsight(
        currentEval: RouteEvaluation,
        checkpoints: List<RouteCheckpoint>,
        totalDriveSeconds: Double,
        baseDepartureMs: Long,
        currentShiftMin: Int,
        pace: PaceConfig,
        thresholds: RiskThresholds = RiskThresholds()
    ): SmartInsight {
        val currentScore = currentEval.hazardCount * 3 + currentEval.cautionCount
        var bestOffset: Int? = null
        var bestScore = currentScore
        var bestEval: RouteEvaluation? = null

        for (delta in CANDIDATE_DELTAS_MIN) {
            val testOffset = currentShiftMin + delta
            if (testOffset > MAX_SHIFT_MINUTES) continue
            val candidate = evaluateRouteAtOffset(
                checkpoints = checkpoints,
                totalDriveSeconds = totalDriveSeconds,
                baseDepartureMs = baseDepartureMs,
                offsetMinutes = testOffset,
                pace = pace,
                thresholds = thresholds
            )
            val score = candidate.hazardCount * 3 + candidate.cautionCount
            if (score < bestScore) {
                bestScore = score
                bestOffset = testOffset
                bestEval = candidate
            }
        }

        return when {
            currentScore == 0 -> SmartInsight(
                kind = InsightKind.CLEAR_WINDOW,
                emoji = "✨",
                title = "Clear Window Confirmed",
                message = "Your current departure time avoids all rain, snow, and high-wind hazards along the route."
            )

            bestOffset != null && bestEval != null -> {
                val waitDelta = bestOffset - currentShiftMin
                val formattedWait = formatDuration(waitDelta)
                val currentRiskTotal = currentEval.hazardCount + currentEval.cautionCount
                val bestRiskTotal = bestEval.hazardCount + bestEval.cautionCount
                SmartInsight(
                    kind = InsightKind.WAIT_IT_OUT,
                    emoji = "⏱️",
                    title = "Wait-It-Out Tip: Leave $formattedWait Later",
                    message = "Shifting departure by +$formattedWait reduces hazardous/caution checkpoints from $currentRiskTotal down to $bestRiskTotal.",
                    suggestedOffsetMin = bestOffset,
                    waitDeltaMin = waitDelta
                )
            }

            else -> SmartInsight(
                kind = InsightKind.BEST_BET,
                emoji = "🧭",
                title = "Current Window Is Already Your Best Bet",
                message = "There are ${currentEval.hazardCount} hazard and ${currentEval.cautionCount} caution checkpoints ahead, and delaying up to 6 hours doesn't significantly clear the route."
            )
        }
    }

    fun formatDuration(totalMinutes: Int): String {
        val mins = abs(totalMinutes)
        val h = mins / 60
        val m = mins % 60
        return when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun formatShiftBadge(shiftMinutes: Int): String {
        if (shiftMinutes == 0) return "On Time (0m)"
        val sign = if (shiftMinutes > 0) "+" else "-"
        return "$sign${formatDuration(shiftMinutes)}"
    }

    fun formatDistance(distanceMeters: Double, unitSystem: UnitSystem = UnitSystem.IMPERIAL): String {
        val intFmt = NumberFormat.getIntegerInstance(Locale.getDefault())
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> "${intFmt.format((distanceMeters / METERS_PER_MILE).roundToInt())} mi"
            UnitSystem.METRIC -> "${intFmt.format((distanceMeters / METERS_PER_KM).roundToInt())} km"
        }
    }

    fun formatMilestone(distanceMiles: Double, unitSystem: UnitSystem = UnitSystem.IMPERIAL): String {
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> "Mile ${distanceMiles.roundToInt()}"
            UnitSystem.METRIC -> "Km ${(distanceMiles * 1.609344).roundToInt()}"
        }
    }

    fun formatTemp(tempF: Int, unitSystem: UnitSystem = UnitSystem.IMPERIAL): String {
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> "$tempF°F"
            UnitSystem.METRIC -> "${fahrenheitToCelsius(tempF)}°C"
        }
    }

    fun formatWindSpeed(mph: Int, unitSystem: UnitSystem = UnitSystem.IMPERIAL): String {
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> "$mph mph"
            UnitSystem.METRIC -> "${mphToKmh(mph)} km/h"
        }
    }

    fun formatPrecipInch(value: Double, unitSystem: UnitSystem = UnitSystem.IMPERIAL): String {
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> {
                if (value == 0.0) "0\""
                else String.format(Locale.US, "%.2f\"", value).trimEnd('0').trimEnd('.') + "\""
            }
            UnitSystem.METRIC -> {
                val mm = inchToMm(value)
                if (mm == 0.0) "0 mm"
                else String.format(Locale.US, "%.1f mm", mm).replace(".0 mm", " mm")
            }
        }
    }

    fun formatTimeShort(epochMs: Long, timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR): String {
        val formatter = if (timeFormat == TimeFormat.TWENTY_FOUR_HOUR) {
            shortTime24Formatter
        } else {
            shortTime12Formatter
        }
        return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(formatter)
    }

    fun formatDayTime(epochMs: Long, timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR): String {
        val formatter = if (timeFormat == TimeFormat.TWENTY_FOUR_HOUR) {
            dayTime24Formatter
        } else {
            dayTime12Formatter
        }
        return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(formatter)
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes <= 0L -> "0 KB"
            bytes < 1024L * 1024L -> "${max(1L, bytes / 1024L)} KB"
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun fahrenheitToCelsius(tempF: Int): Int = ((tempF - 32) * 5.0 / 9.0).roundToInt()

    fun mphToKmh(mph: Int): Int = (mph * 1.609344).roundToInt()

    fun inchToMm(inch: Double): Double = ((inch * 25.4) * 10.0).roundToInt() / 10.0
}
