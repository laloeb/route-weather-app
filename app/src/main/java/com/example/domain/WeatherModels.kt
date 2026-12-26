package com.example.domain

enum class WeatherRisk(val label: String) {
    CLEAR("Clear"),
    CAUTION("Caution"),
    HAZARD("Hazard")
}

data class LatLon(
    val lat: Double,
    val lon: Double,
    val name: String = ""
)

data class RouteResult(
    val points: List<LatLon>,
    val distanceMeters: Double,
    val durationSeconds: Double
)

data class WmoInfo(
    val label: String,
    val emoji: String,
    val risk: WeatherRisk
)

data class HourlyForecast(
    val timesMs: LongArray,
    val tempF: DoubleArray,
    val precipProb: IntArray,
    val precipInch: DoubleArray,
    val weatherCode: IntArray,
    val windMph: DoubleArray,
    val gustsMph: DoubleArray
)

data class RouteCheckpoint(
    val index: Int,
    val lat: Double,
    val lon: Double,
    val distanceMiles: Double,
    val driveSeconds: Double,
    val forecast: HourlyForecast? = null,
    val placeName: String = ""
)

data class ResolvedWeather(
    val tempF: Int,
    val precipProb: Int,
    val precipInch: Double,
    val windMph: Int,
    val gustsMph: Int,
    val code: Int,
    val wmo: WmoInfo
)

data class EvaluatedCheckpoint(
    val index: Int,
    val lat: Double,
    val lon: Double,
    val distanceMiles: Double,
    val driveSeconds: Double,
    val etaMs: Long,
    val cumStopMin: Int,
    val addedStopHere: Int,
    val weather: ResolvedWeather?,
    val placeName: String = ""
)

data class RouteEvaluation(
    val checkpoints: List<EvaluatedCheckpoint>,
    val hazardCount: Int,
    val cautionCount: Int,
    val totalStopMin: Int,
    val startMs: Long,
    val arrivalMs: Long
)

enum class PaceProfileType(
    val displayTitle: String,
    val emoji: String,
    val subtitle: String,
    val freqHrs: Double,
    val stopMin: Int,
    val mealMin: Int,
    val mealThresholdHrs: Double,
    val hint: String
) {
    NONSTOP(
        displayTitle = "Nonstop",
        emoji = "⚡",
        subtitle = "0 min stops",
        freqHrs = 0.0,
        stopMin = 0,
        mealMin = 0,
        mealThresholdHrs = 999.0,
        hint = "0 min stops"
    ),
    SOLO(
        displayTitle = "Solo / Fast",
        emoji = "🚗",
        subtitle = "10m every 3h",
        freqHrs = 3.0,
        stopMin = 10,
        mealMin = 0,
        mealThresholdHrs = 999.0,
        hint = "10m every 3h"
    ),
    STANDARD(
        displayTitle = "Standard",
        emoji = "⛽",
        subtitle = "15m/2.5h + meal",
        freqHrs = 2.5,
        stopMin = 15,
        mealMin = 45,
        mealThresholdHrs = 4.0,
        hint = "15m / 2.5h + 45m meal"
    ),
    FAMILY(
        displayTitle = "Kids / Pets",
        emoji = "👨\u200D👩\u200D👧",
        subtitle = "25m/2h + meal",
        freqHrs = 2.0,
        stopMin = 25,
        mealMin = 45,
        mealThresholdHrs = 3.5,
        hint = "25m / 2h + 45m meal"
    ),
    CUSTOM(
        displayTitle = "Custom Pace",
        emoji = "⚙️",
        subtitle = "Set your own intervals & meal break",
        freqHrs = 2.5,
        stopMin = 15,
        mealMin = 45,
        mealThresholdHrs = 3.5,
        hint = "Custom intervals"
    )
}

data class PaceConfig(
    val freqHrs: Double,
    val stopMin: Int,
    val mealMin: Int,
    val mealThresholdHrs: Double
)

enum class InsightKind {
    CLEAR_WINDOW,
    WAIT_IT_OUT,
    BEST_BET
}

data class SmartInsight(
    val kind: InsightKind,
    val emoji: String,
    val title: String,
    val message: String,
    val suggestedOffsetMin: Int? = null,
    val waitDeltaMin: Int? = null
)

enum class BannerType {
    INFO,
    ERROR,
    SUCCESS
}

data class StatusBanner(
    val message: String,
    val type: BannerType
)

enum class SampleRoute(
    val origin: String,
    val destination: String
) {
    CHICAGO_MPLS("Chicago, IL", "Minneapolis, MN"),
    DENVER_SLC("Denver, CO", "Salt Lake City, UT")
}

enum class AutocompleteField {
    NONE,
    ORIGIN,
    DESTINATION
}

data class PlaceSuggestion(
    val primaryText: String,
    val secondaryText: String,
    val displayLabel: String,
    val countryCode: String,
    val location: LatLon
)

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class UnitSystem {
    IMPERIAL,
    METRIC
}

enum class TimeFormat {
    TWELVE_HOUR,
    TWENTY_FOUR_HOUR
}

enum class VehicleMode(
    val cautionGustMph: Int,
    val hazardGustMph: Int,
    val hazardPrecipInch: Double
) {
    STANDARD(cautionGustMph = 25, hazardGustMph = 35, hazardPrecipInch = 0.25),
    HIGH_PROFILE(cautionGustMph = 18, hazardGustMph = 28, hazardPrecipInch = 0.20),
    CUSTOM(cautionGustMph = 25, hazardGustMph = 35, hazardPrecipInch = 0.25)
}

data class RiskThresholds(
    val vehicleMode: VehicleMode = VehicleMode.STANDARD,
    val cautionGustMph: Int = 25,
    val hazardGustMph: Int = 35,
    val hazardPrecipInch: Double = 0.25,
    val lightSnowIsHazard: Boolean = false,
    val dryRoadLookbackHours: Int = 24
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR,
    val defaultPaceProfile: PaceProfileType = PaceProfileType.STANDARD,
    val defaultCustomFreqHrs: String = "2.5",
    val defaultCustomStopMin: String = "15",
    val defaultCustomMealMin: String = "45",
    val riskThresholds: RiskThresholds = RiskThresholds()
)
