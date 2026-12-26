package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.RouteWeatherRepository
import com.example.data.SettingsStore
import com.example.domain.AppSettings
import com.example.domain.AutocompleteField
import com.example.domain.BannerType
import com.example.domain.LatLon
import com.example.domain.PaceConfig
import com.example.domain.PaceProfileType
import com.example.domain.PlaceSuggestion
import com.example.domain.RiskThresholds
import com.example.domain.RouteMath
import com.example.domain.SampleRoute
import com.example.domain.StatusBanner
import com.example.domain.ThemeMode
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.domain.VehicleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class RoadTripViewModel(
    private val repository: RouteWeatherRepository = RouteWeatherRepository(),
    private val settingsStore: SettingsStore? = null
) : ViewModel() {

    private val initialSettings = settingsStore?.loadSettings() ?: AppSettings()

    private val _uiState = MutableStateFlow(
        RoadTripUiState(settings = initialSettings)
    )
    val uiState: StateFlow<RoadTripUiState> = _uiState.asStateFlow()

    private var suggestionJob: Job? = null
    private var reverseGeocodeJob: Job? = null
    private var activeRouteGeneration: Int = 0
    private val coordRegex = Regex("^(-?\\d+(\\.\\d+)?)\\s*,\\s*(-?\\d+(\\.\\d+)?)$")

    class Factory(private val settingsStore: SettingsStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RoadTripViewModel(settingsStore = settingsStore) as T
        }
    }

    // =========================================================================
    // Settings & Cache Controls
    // =========================================================================

    fun openSettings() {
        dismissAutocomplete()
        _uiState.update { it.copy(isSettingsOpen = true, cacheStatusMessage = null) }
        refreshCacheStats()
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false, cacheStatusMessage = null) }
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            val searchCount = repository.autocompleteCacheCount()
            val tileBytes = withContext(Dispatchers.IO) {
                settingsStore?.getMapTileCacheBytes() ?: 0L
            }
            _uiState.update {
                it.copy(
                    autocompleteCacheCount = searchCount,
                    mapTileCacheBytes = tileBytes
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun setUnitSystem(unitSystem: UnitSystem) {
        updateSettings { it.copy(unitSystem = unitSystem) }
    }

    fun setTimeFormat(timeFormat: TimeFormat) {
        updateSettings { it.copy(timeFormat = timeFormat) }
    }

    fun setVehicleMode(mode: VehicleMode) {
        updateSettings(recalculate = true) { current ->
            val updatedThresholds = when (mode) {
                VehicleMode.STANDARD -> current.riskThresholds.copy(
                    vehicleMode = VehicleMode.STANDARD,
                    cautionGustMph = VehicleMode.STANDARD.cautionGustMph,
                    hazardGustMph = VehicleMode.STANDARD.hazardGustMph,
                    hazardPrecipInch = VehicleMode.STANDARD.hazardPrecipInch
                )
                VehicleMode.HIGH_PROFILE -> current.riskThresholds.copy(
                    vehicleMode = VehicleMode.HIGH_PROFILE,
                    cautionGustMph = VehicleMode.HIGH_PROFILE.cautionGustMph,
                    hazardGustMph = VehicleMode.HIGH_PROFILE.hazardGustMph,
                    hazardPrecipInch = VehicleMode.HIGH_PROFILE.hazardPrecipInch
                )
                VehicleMode.CUSTOM -> current.riskThresholds.copy(
                    vehicleMode = VehicleMode.CUSTOM
                )
            }
            current.copy(riskThresholds = updatedThresholds)
        }
    }

    fun setCautionGustMph(rawMph: Int) {
        updateSettings(recalculate = true) { current ->
            val clamped = rawMph.coerceIn(10, 60)
            val hazard = max(current.riskThresholds.hazardGustMph, clamped + 5).coerceAtMost(80)
            current.copy(
                riskThresholds = current.riskThresholds.copy(
                    vehicleMode = VehicleMode.CUSTOM,
                    cautionGustMph = clamped,
                    hazardGustMph = hazard
                )
            )
        }
    }

    fun setHazardGustMph(rawMph: Int) {
        updateSettings(recalculate = true) { current ->
            val minHazard = (current.riskThresholds.cautionGustMph + 5).coerceAtMost(80)
            val clamped = rawMph.coerceIn(minHazard, 80)
            current.copy(
                riskThresholds = current.riskThresholds.copy(
                    vehicleMode = VehicleMode.CUSTOM,
                    hazardGustMph = clamped
                )
            )
        }
    }

    fun setHazardPrecipInch(rawInch: Double) {
        val rounded = ((rawInch * 20.0).roundToInt() / 20.0).coerceIn(0.05, 1.0)
        updateSettings(recalculate = true) { current ->
            current.copy(
                riskThresholds = current.riskThresholds.copy(
                    vehicleMode = VehicleMode.CUSTOM,
                    hazardPrecipInch = rounded
                )
            )
        }
    }

    fun setLightSnowIsHazard(isHazard: Boolean) {
        updateSettings(recalculate = true) { current ->
            current.copy(
                riskThresholds = current.riskThresholds.copy(lightSnowIsHazard = isHazard)
            )
        }
    }

    fun setDryRoadLookbackHours(hours: Int) {
        updateSettings(recalculate = true) { current ->
            current.copy(
                riskThresholds = current.riskThresholds.copy(dryRoadLookbackHours = hours.coerceIn(0, 48))
            )
        }
    }

    fun setDefaultPaceProfile(profile: PaceProfileType) {
        updateSettings(recalculate = true) { it.copy(defaultPaceProfile = profile) }
    }

    fun setDefaultCustomFreqHrs(value: String) {
        updateSettings(recalculate = _uiState.value.settings.defaultPaceProfile == PaceProfileType.CUSTOM) {
            it.copy(defaultCustomFreqHrs = value)
        }
    }

    fun setDefaultCustomStopMin(value: String) {
        updateSettings(recalculate = _uiState.value.settings.defaultPaceProfile == PaceProfileType.CUSTOM) {
            it.copy(defaultCustomStopMin = value)
        }
    }

    fun setDefaultCustomMealMin(value: String) {
        updateSettings(recalculate = _uiState.value.settings.defaultPaceProfile == PaceProfileType.CUSTOM) {
            it.copy(defaultCustomMealMin = value)
        }
    }

    fun clearAutocompleteCache() {
        val cleared = repository.clearAutocompleteCache()
        _uiState.update {
            it.copy(
                autocompleteCacheCount = 0,
                cacheStatusMessage = if (cleared == 1) {
                    "Cleared 1 cached search."
                } else {
                    "Cleared $cleared cached searches."
                }
            )
        }
    }

    fun clearMapTileCache() {
        viewModelScope.launch {
            val freedBytes = withContext(Dispatchers.IO) {
                settingsStore?.clearMapTileCache() ?: 0L
            }
            val remainingBytes = withContext(Dispatchers.IO) {
                settingsStore?.getMapTileCacheBytes() ?: 0L
            }
            _uiState.update {
                it.copy(
                    mapTileCacheBytes = remainingBytes,
                    cacheStatusMessage = "Freed ${RouteMath.formatBytes(freedBytes)} of map tiles."
                )
            }
        }
    }

    private fun updateSettings(
        recalculate: Boolean = false,
        transform: (AppSettings) -> AppSettings
    ) {
        _uiState.update { current ->
            val updatedSettings = transform(current.settings)
            settingsStore?.saveSettings(updatedSettings)
            val updatedState = current.copy(settings = updatedSettings)
            if (recalculate) recalculateFromCache(updatedState) else updatedState
        }
    }

    // =========================================================================
    // Route Inputs & Autocomplete
    // =========================================================================

    fun onOriginChanged(value: String) {
        _uiState.update { it.copy(originInput = value, selectedOriginCoords = null) }
        scheduleAutocomplete(AutocompleteField.ORIGIN, value)
    }

    fun onDestChanged(value: String) {
        _uiState.update { it.copy(destInput = value, selectedDestCoords = null) }
        scheduleAutocomplete(AutocompleteField.DESTINATION, value)
    }

    fun selectSuggestion(field: AutocompleteField, suggestion: PlaceSuggestion) {
        suggestionJob?.cancel()
        _uiState.update { current ->
            when (field) {
                AutocompleteField.ORIGIN -> current.copy(
                    originInput = suggestion.displayLabel,
                    selectedOriginCoords = suggestion.location,
                    activeAutocompleteField = AutocompleteField.NONE,
                    originSuggestions = emptyList(),
                    destSuggestions = emptyList(),
                    isSearchingSuggestions = false
                )
                AutocompleteField.DESTINATION -> current.copy(
                    destInput = suggestion.displayLabel,
                    selectedDestCoords = suggestion.location,
                    activeAutocompleteField = AutocompleteField.NONE,
                    originSuggestions = emptyList(),
                    destSuggestions = emptyList(),
                    isSearchingSuggestions = false
                )
                AutocompleteField.NONE -> current
            }
        }
    }

    fun dismissAutocomplete() {
        suggestionJob?.cancel()
        _uiState.update {
            it.copy(
                activeAutocompleteField = AutocompleteField.NONE,
                originSuggestions = emptyList(),
                destSuggestions = emptyList(),
                isSearchingSuggestions = false
            )
        }
    }

    private fun scheduleAutocomplete(field: AutocompleteField, rawQuery: String) {
        suggestionJob?.cancel()
        val trimmed = rawQuery.trim()
        if (trimmed.length < 3 || coordRegex.matches(trimmed)) {
            _uiState.update {
                it.copy(
                    activeAutocompleteField = AutocompleteField.NONE,
                    originSuggestions = if (field == AutocompleteField.ORIGIN) emptyList() else it.originSuggestions,
                    destSuggestions = if (field == AutocompleteField.DESTINATION) emptyList() else it.destSuggestions,
                    isSearchingSuggestions = false
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                activeAutocompleteField = field,
                isSearchingSuggestions = false
            )
        }

        suggestionJob = viewModelScope.launch {
            delay(500L)
            if (!isActive) return@launch
            _uiState.update { current ->
                if (current.activeAutocompleteField == field) {
                    current.copy(isSearchingSuggestions = true)
                } else {
                    current
                }
            }

            val matches = repository.searchPlaceSuggestions(trimmed)
            if (!isActive) return@launch

            _uiState.update { current ->
                val expectedText = when (field) {
                    AutocompleteField.ORIGIN -> current.originInput.trim()
                    AutocompleteField.DESTINATION -> current.destInput.trim()
                    AutocompleteField.NONE -> ""
                }
                if (current.activeAutocompleteField != field || expectedText != trimmed) {
                    current
                } else {
                    current.copy(
                        originSuggestions = if (field == AutocompleteField.ORIGIN) matches else current.originSuggestions,
                        destSuggestions = if (field == AutocompleteField.DESTINATION) matches else current.destSuggestions,
                        isSearchingSuggestions = false
                    )
                }
            }
        }
    }

    fun onDepartureSelected(epochMs: Long) {
        _uiState.update { it.copy(departureEpochMs = epochMs) }
    }

    fun swapEndpoints() {
        suggestionJob?.cancel()
        _uiState.update {
            it.copy(
                originInput = it.destInput,
                destInput = it.originInput,
                selectedOriginCoords = it.selectedDestCoords,
                selectedDestCoords = it.selectedOriginCoords,
                activeAutocompleteField = AutocompleteField.NONE,
                originSuggestions = emptyList(),
                destSuggestions = emptyList(),
                isSearchingSuggestions = false
            )
        }
    }

    fun showStatus(message: String, type: BannerType = BannerType.INFO) {
        _uiState.update { it.copy(statusBanner = StatusBanner(message = message, type = type)) }
    }

    fun dismissStatus() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun onGpsLocationResolved(lat: Double, lon: Double) {
        suggestionJob?.cancel()
        val formatted = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        val label = String.format(Locale.US, "GPS (%.3f, %.3f)", lat, lon)
        _uiState.update {
            it.copy(
                originInput = formatted,
                selectedOriginCoords = LatLon(lat = lat, lon = lon, name = label),
                activeAutocompleteField = AutocompleteField.NONE,
                originSuggestions = emptyList(),
                destSuggestions = emptyList(),
                isSearchingSuggestions = false,
                statusBanner = null
            )
        }
    }

    fun applySampleRoute(sample: SampleRoute) {
        suggestionJob?.cancel()
        _uiState.update {
            it.copy(
                originInput = sample.origin,
                destInput = sample.destination,
                selectedOriginCoords = null,
                selectedDestCoords = null,
                activeAutocompleteField = AutocompleteField.NONE,
                originSuggestions = emptyList(),
                destSuggestions = emptyList(),
                isSearchingSuggestions = false
            )
        }
        planTrip()
    }

    // =========================================================================
    // Timeline Shifting
    // =========================================================================

    fun updateShiftMinutes(rawMinutes: Int) {
        val clamped = rawMinutes.coerceIn(-180, 1440)
        val snapped = (((clamped + if (clamped >= 0) 7 else -7) / 15) * 15).coerceIn(-180, 1440)
        if (_uiState.value.shiftMinutes == snapped) return
        _uiState.update { current ->
            recalculateFromCache(current.copy(shiftMinutes = snapped))
        }
    }

    fun addDelayMinutes(delta: Int) {
        _uiState.update { current ->
            val nextShift = min(1440, current.shiftMinutes + delta)
            recalculateFromCache(current.copy(shiftMinutes = nextShift))
        }
    }

    fun resetShift() {
        _uiState.update { current ->
            recalculateFromCache(current.copy(shiftMinutes = 0))
        }
    }

    fun applySuggestedShift() {
        val suggested = _uiState.value.smartInsight?.suggestedOffsetMin ?: return
        _uiState.update { current ->
            recalculateFromCache(current.copy(shiftMinutes = suggested))
        }
    }

    fun selectCheckpoint(index: Int, panMap: Boolean) {
        _uiState.update { current ->
            current.copy(
                selectedCheckpointIdx = index,
                isPopupVisible = true,
                panToSelectedNonce = if (panMap) current.panToSelectedNonce + 1 else current.panToSelectedNonce
            )
        }
    }

    fun dismissMapPopup() {
        _uiState.update { it.copy(isPopupVisible = false) }
    }

    // =========================================================================
    // Trip Planning
    // =========================================================================

    fun planTrip() {
        suggestionJob?.cancel()
        reverseGeocodeJob?.cancel()
        val generation = ++activeRouteGeneration
        val snapshot = _uiState.value
        if (snapshot.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    statusBanner = null,
                    activeAutocompleteField = AutocompleteField.NONE,
                    originSuggestions = emptyList(),
                    destSuggestions = emptyList(),
                    isSearchingSuggestions = false,
                    isLoading = true,
                    loadingMessage = "Finding locations…"
                )
            }

            try {
                val originDeferred = async {
                    snapshot.selectedOriginCoords ?: repository.geocodePlace(snapshot.originInput)
                }
                val destDeferred = async {
                    snapshot.selectedDestCoords ?: repository.geocodePlace(snapshot.destInput)
                }
                val origin = originDeferred.await()
                val dest = destDeferred.await()

                _uiState.update {
                    it.copy(
                        originName = origin.name,
                        destName = dest.name,
                        loadingMessage = "Calculating driving route…"
                    )
                }

                val route = repository.fetchRoute(origin, dest)

                _uiState.update {
                    it.copy(loadingMessage = "Fetching 72-hour route weather…")
                }

                val (sampled, renderedRoutePoints) = withContext(Dispatchers.Default) {
                    val cps = RouteMath.sampleCheckpoints(
                        routePoints = route.points,
                        totalDistanceMeters = route.distanceMeters,
                        totalDriveSeconds = route.durationSeconds
                    )
                    val capped = RouteMath.downsamplePoints(route.points, 1000)
                    cps to capped
                }
                val hydratedCheckpoints = repository.fetchBatchWeather(sampled)

                if (generation != activeRouteGeneration) return@launch

                _uiState.update { current ->
                    val baseUpdated = current.copy(
                        originName = origin.name,
                        destName = dest.name,
                        routePoints = renderedRoutePoints,
                        totalDistanceMeters = route.distanceMeters,
                        totalDriveSeconds = route.durationSeconds,
                        checkpoints = hydratedCheckpoints,
                        baseDepartureMs = current.departureEpochMs,
                        shiftMinutes = 0,
                        selectedCheckpointIdx = null,
                        isPopupVisible = false,
                        isLoading = false,
                        loadingMessage = "Get Route Weather Forecast",
                        routeFitNonce = current.routeFitNonce + 1
                    )
                    recalculateFromCache(baseUpdated)
                }

                startReverseGeocoding(generation, origin.name, dest.name, hydratedCheckpoints)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingMessage = "Get Route Weather Forecast",
                        statusBanner = StatusBanner(
                            message = e.message ?: "Something went wrong while planning your route.",
                            type = BannerType.ERROR
                        )
                    )
                }
            }
        }
    }

    private fun startReverseGeocoding(
        generation: Int,
        originName: String,
        destName: String,
        checkpoints: List<com.example.domain.RouteCheckpoint>
    ) {
        if (checkpoints.size <= 2) return
        reverseGeocodeJob?.cancel()
        reverseGeocodeJob = viewModelScope.launch {
            val semaphore = Semaphore(4)
            val resolvedNames = MutableList(checkpoints.size) { "" }
            val jobs = (1 until checkpoints.lastIndex).map { idx ->
                async {
                    val cp = checkpoints[idx]
                    val name = semaphore.withPermit {
                        repository.reverseGeocodePlace(cp.lat, cp.lon)
                    }
                    if (!isActive || generation != activeRouteGeneration) return@async
                    resolvedNames[idx] = name
                }
            }
            jobs.forEach { it.await() }
            if (!isActive || generation != activeRouteGeneration) return@launch

            // Clean duplicates against Start, Finish, and immediately adjacent resolved town
            val originKey = originName.substringBefore(",").trim().lowercase(Locale.US)
            val destKey = destName.substringBefore(",").trim().lowercase(Locale.US)
            var lastTownKey = originKey

            val finalNames = List(checkpoints.size) { idx ->
                if (idx == 0 || idx == checkpoints.lastIndex) {
                    ""
                } else {
                    val raw = resolvedNames[idx].trim()
                    val townKey = raw.substringBefore(",").trim().lowercase(Locale.US)
                    if (raw.isBlank() || townKey == originKey || townKey == destKey || townKey == lastTownKey) {
                        ""
                    } else {
                        lastTownKey = townKey
                        raw
                    }
                }
            }

            if (finalNames.any { it.isNotBlank() }) {
                _uiState.update { current ->
                    val updatedCheckpoints = current.checkpoints.mapIndexed { idx, cp ->
                        val name = finalNames.getOrNull(idx).orEmpty()
                        if (name.isNotBlank()) cp.copy(placeName = name) else cp
                    }
                    val updatedEval = current.evaluation?.let { eval ->
                        eval.copy(
                            checkpoints = eval.checkpoints.mapIndexed { idx, cp ->
                                val name = finalNames.getOrNull(idx).orEmpty()
                                if (name.isNotBlank()) cp.copy(placeName = name) else cp
                            }
                        )
                    }
                    current.copy(checkpoints = updatedCheckpoints, evaluation = updatedEval)
                }
            }
        }
    }

    private fun recalculateFromCache(state: RoadTripUiState): RoadTripUiState {
        if (state.checkpoints.isEmpty()) return state
        val pace = activePaceConfig(state)
        val thresholds: RiskThresholds = state.settings.riskThresholds
        val eval = RouteMath.evaluateRouteAtOffset(
            checkpoints = state.checkpoints,
            totalDriveSeconds = state.totalDriveSeconds,
            baseDepartureMs = state.baseDepartureMs,
            offsetMinutes = state.shiftMinutes,
            pace = pace,
            thresholds = thresholds
        )
        val insight = RouteMath.computeSmartInsight(
            currentEval = eval,
            checkpoints = state.checkpoints,
            totalDriveSeconds = state.totalDriveSeconds,
            baseDepartureMs = state.baseDepartureMs,
            currentShiftMin = state.shiftMinutes,
            pace = pace,
            thresholds = thresholds
        )
        return state.copy(evaluation = eval, smartInsight = insight)
    }

    private fun activePaceConfig(state: RoadTripUiState): PaceConfig {
        val s = state.settings
        val profile = s.defaultPaceProfile
        return if (profile == PaceProfileType.CUSTOM) {
            PaceConfig(
                freqHrs = max(0.5, s.defaultCustomFreqHrs.toDoubleOrNull() ?: 2.5),
                stopMin = max(0, s.defaultCustomStopMin.toIntOrNull() ?: 0),
                mealMin = max(0, s.defaultCustomMealMin.toIntOrNull() ?: 0),
                mealThresholdHrs = 3.5
            )
        } else {
            PaceConfig(
                freqHrs = profile.freqHrs,
                stopMin = profile.stopMin,
                mealMin = profile.mealMin,
                mealThresholdHrs = profile.mealThresholdHrs
            )
        }
    }
}
