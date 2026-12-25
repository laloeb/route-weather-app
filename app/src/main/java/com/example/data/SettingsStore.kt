package com.example.data

import android.content.Context
import com.example.domain.AppSettings
import com.example.domain.PaceProfileType
import com.example.domain.RiskThresholds
import com.example.domain.ThemeMode
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.domain.VehicleMode
import java.io.File

class SettingsStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val theme = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
            ?.let { raw -> ThemeMode.entries.firstOrNull { it.name == raw } }
            ?: ThemeMode.DARK
        val units = prefs.getString(KEY_UNIT_SYSTEM, UnitSystem.IMPERIAL.name)
            ?.let { raw -> UnitSystem.entries.firstOrNull { it.name == raw } }
            ?: UnitSystem.IMPERIAL
        val timeFmt = prefs.getString(KEY_TIME_FORMAT, TimeFormat.TWELVE_HOUR.name)
            ?.let { raw -> TimeFormat.entries.firstOrNull { it.name == raw } }
            ?: TimeFormat.TWELVE_HOUR
        val defaultPace = prefs.getString(KEY_DEFAULT_PACE, PaceProfileType.STANDARD.name)
            ?.let { raw -> PaceProfileType.entries.firstOrNull { it.name == raw } }
            ?: PaceProfileType.STANDARD
        val vehicleMode = prefs.getString(KEY_VEHICLE_MODE, VehicleMode.STANDARD.name)
            ?.let { raw -> VehicleMode.entries.firstOrNull { it.name == raw } }
            ?: VehicleMode.STANDARD

        val cautionGust = prefs.getInt(KEY_CAUTION_GUST_MPH, 25).coerceIn(10, 60)
        val hazardGust = prefs.getInt(KEY_HAZARD_GUST_MPH, 35).coerceIn(cautionGust + 5, 80)
        val hazardPrecip = prefs.getFloat(KEY_HAZARD_PRECIP_IN, 0.25f).toDouble().coerceIn(0.05, 1.0)
        val lightSnowHazard = prefs.getBoolean(KEY_LIGHT_SNOW_HAZARD, false)
        val lookbackHours = prefs.getInt(KEY_LOOKBACK_HOURS, 24).coerceIn(0, 48)

        return AppSettings(
            themeMode = theme,
            unitSystem = units,
            timeFormat = timeFmt,
            defaultPaceProfile = defaultPace,
            defaultCustomFreqHrs = prefs.getString(KEY_CUSTOM_FREQ_HRS, "2.5") ?: "2.5",
            defaultCustomStopMin = prefs.getString(KEY_CUSTOM_STOP_MIN, "15") ?: "15",
            defaultCustomMealMin = prefs.getString(KEY_CUSTOM_MEAL_MIN, "45") ?: "45",
            riskThresholds = RiskThresholds(
                vehicleMode = vehicleMode,
                cautionGustMph = cautionGust,
                hazardGustMph = hazardGust,
                hazardPrecipInch = hazardPrecip,
                lightSnowIsHazard = lightSnowHazard,
                dryRoadLookbackHours = lookbackHours
            )
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_UNIT_SYSTEM, settings.unitSystem.name)
            .putString(KEY_TIME_FORMAT, settings.timeFormat.name)
            .putString(KEY_DEFAULT_PACE, settings.defaultPaceProfile.name)
            .putString(KEY_CUSTOM_FREQ_HRS, settings.defaultCustomFreqHrs)
            .putString(KEY_CUSTOM_STOP_MIN, settings.defaultCustomStopMin)
            .putString(KEY_CUSTOM_MEAL_MIN, settings.defaultCustomMealMin)
            .putString(KEY_VEHICLE_MODE, settings.riskThresholds.vehicleMode.name)
            .putInt(KEY_CAUTION_GUST_MPH, settings.riskThresholds.cautionGustMph)
            .putInt(KEY_HAZARD_GUST_MPH, settings.riskThresholds.hazardGustMph)
            .putFloat(KEY_HAZARD_PRECIP_IN, settings.riskThresholds.hazardPrecipInch.toFloat())
            .putBoolean(KEY_LIGHT_SNOW_HAZARD, settings.riskThresholds.lightSnowIsHazard)
            .putInt(KEY_LOOKBACK_HOURS, settings.riskThresholds.dryRoadLookbackHours)
            .apply()
    }

    fun getMapTileCacheBytes(): Long {
        val dir = File(appContext.cacheDir, "osmdroid/tiles")
        return calculateDirSize(dir)
    }

    fun clearMapTileCache(): Long {
        val dir = File(appContext.cacheDir, "osmdroid/tiles")
        val before = calculateDirSize(dir)
        deleteChildren(dir)
        if (!dir.exists()) dir.mkdirs()
        return before
    }

    private fun calculateDirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { calculateDirSize(it) } ?: 0L
    }

    private fun deleteChildren(dir: File) {
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                child.deleteRecursively()
            } else {
                child.delete()
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "roadtrip_settings"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_UNIT_SYSTEM = "unit_system"
        const val KEY_TIME_FORMAT = "time_format"
        const val KEY_DEFAULT_PACE = "default_pace_profile"
        const val KEY_CUSTOM_FREQ_HRS = "default_custom_freq_hrs"
        const val KEY_CUSTOM_STOP_MIN = "default_custom_stop_min"
        const val KEY_CUSTOM_MEAL_MIN = "default_custom_meal_min"
        const val KEY_VEHICLE_MODE = "risk_vehicle_mode"
        const val KEY_CAUTION_GUST_MPH = "risk_caution_gust_mph"
        const val KEY_HAZARD_GUST_MPH = "risk_hazard_gust_mph"
        const val KEY_HAZARD_PRECIP_IN = "risk_hazard_precip_in"
        const val KEY_LIGHT_SNOW_HAZARD = "risk_light_snow_hazard"
        const val KEY_LOOKBACK_HOURS = "risk_lookback_hours"
    }
}
