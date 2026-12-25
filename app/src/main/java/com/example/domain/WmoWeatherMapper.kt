package com.example.domain

object WmoWeatherMapper {

    private data class BaseWmo(
        val label: String,
        val emoji: String,
        val baseRisk: WeatherRisk
    )

    private val LIGHT_SNOW_CODES = setOf(71, 77, 85)

    private val table = mapOf(
        0 to BaseWmo("Clear Sky", "☀️", WeatherRisk.CLEAR),
        1 to BaseWmo("Mainly Clear", "🌤️", WeatherRisk.CLEAR),
        2 to BaseWmo("Partly Cloudy", "⛅", WeatherRisk.CLEAR),
        3 to BaseWmo("Overcast", "☁️", WeatherRisk.CLEAR),
        45 to BaseWmo("Fog", "🌫️", WeatherRisk.CAUTION),
        48 to BaseWmo("Freezing Fog", "🌫️", WeatherRisk.HAZARD),
        51 to BaseWmo("Light Drizzle", "🌦️", WeatherRisk.CAUTION),
        53 to BaseWmo("Moderate Drizzle", "🌦️", WeatherRisk.CAUTION),
        55 to BaseWmo("Dense Drizzle", "🌧️", WeatherRisk.CAUTION),
        56 to BaseWmo("Light Freezing Drizzle", "🧊", WeatherRisk.HAZARD),
        57 to BaseWmo("Dense Freezing Drizzle", "🧊", WeatherRisk.HAZARD),
        61 to BaseWmo("Light Rain", "🌧️", WeatherRisk.CAUTION),
        63 to BaseWmo("Moderate Rain", "🌧️", WeatherRisk.CAUTION),
        65 to BaseWmo("Heavy Rain", "⛈️", WeatherRisk.HAZARD),
        66 to BaseWmo("Light Freezing Rain", "🧊", WeatherRisk.HAZARD),
        67 to BaseWmo("Heavy Freezing Rain", "🧊", WeatherRisk.HAZARD),
        71 to BaseWmo("Light Snow", "🌨️", WeatherRisk.CAUTION),
        73 to BaseWmo("Moderate Snow", "❄️", WeatherRisk.HAZARD),
        75 to BaseWmo("Heavy Snow", "❄️", WeatherRisk.HAZARD),
        77 to BaseWmo("Snow Grains", "🌨️", WeatherRisk.CAUTION),
        80 to BaseWmo("Light Rain Showers", "🌦️", WeatherRisk.CAUTION),
        81 to BaseWmo("Moderate Showers", "🌧️", WeatherRisk.CAUTION),
        82 to BaseWmo("Violent Rain Showers", "⛈️", WeatherRisk.HAZARD),
        85 to BaseWmo("Light Snow Showers", "🌨️", WeatherRisk.CAUTION),
        86 to BaseWmo("Heavy Snow Showers", "❄️", WeatherRisk.HAZARD),
        95 to BaseWmo("Thunderstorm", "⛈️", WeatherRisk.HAZARD),
        96 to BaseWmo("Thunderstorm w/ Hail", "⛈️", WeatherRisk.HAZARD),
        99 to BaseWmo("Severe Thunderstorm", "⛈️", WeatherRisk.HAZARD)
    )

    fun map(
        code: Int,
        windGustsMph: Int,
        precipInch: Double,
        tempF: Int,
        hasRecentNonClearWeather24h: Boolean = false,
        thresholds: RiskThresholds = RiskThresholds()
    ): WmoInfo {
        val info = table[code] ?: BaseWmo("Mixed Conditions", "🌤️", WeatherRisk.CLEAR)
        var risk = if (code in LIGHT_SNOW_CODES && thresholds.lightSnowIsHazard) {
            WeatherRisk.HAZARD
        } else {
            info.baseRisk
        }

        if (windGustsMph >= thresholds.hazardGustMph || precipInch >= thresholds.hazardPrecipInch) {
            risk = WeatherRisk.HAZARD
        } else if (
            risk == WeatherRisk.CLEAR &&
            (windGustsMph >= thresholds.cautionGustMph || (tempF <= 32 && hasRecentNonClearWeather24h))
        ) {
            risk = WeatherRisk.CAUTION
        }

        return WmoInfo(
            label = info.label,
            emoji = info.emoji,
            risk = risk
        )
    }
}
