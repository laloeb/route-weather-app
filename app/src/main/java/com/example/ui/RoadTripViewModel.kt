package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RouteWeatherRepository
import com.example.domain.AutocompleteField
import com.example.domain.BannerType
import com.example.domain.LatLon
import com.example.domain.PaceConfig
import com.example.domain.PaceProfileType
import com.example.domain.PlaceSuggestion
import com.example.domain.RouteMath
import com.example.domain.SampleRoute
import com.example.domain.StatusBanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class RoadTripViewModel(
    private val repository: RouteWeatherRepository = RouteWeatherRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoadTripUiState())
    val uiState: StateFlow<RoadTripUiState> = _uiState.asStateFlow()

    private var suggestionJob: Job? = null
    private val coordRegex = Regex("^(-?\\d+(\\.\\d+)?)\\s*,\\s*(-?\\d+(\\.\\d+)?)$")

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

    fun selectPaceProfile(profile: PaceProfileType) {
        _uiState.update { current ->
            val updated = current.copy(paceProfile = profile)
            recalculateFromCache(updated)
        }
    }

    fun onCustomFreqHrsChanged(value: String) {
        _uiState.update { current ->
            val updated = current.copy(customFreqHrsText = value)
            if (current.paceProfile == PaceProfileType.CUSTOM) recalculateFromCache(updated) else updated
        }
    }

    fun onCustomStopMinChanged(value: String) {
        _uiState.update { current ->
            val updated = current.copy(customStopMinText = value)
            if (current.paceProfile == PaceProfileType.CUSTOM) recalculateFromCache(updated) else updated
        }
    }

    fun onCustomMealMinChanged(value: String) {
        _uiState.update { current ->
            val updated = current.copy(customMealMinText = value)
            if (current.paceProfile == PaceProfileType.CUSTOM) recalculateFromCache(updated) else updated
        }
    }

    fun updateShiftMinutes(rawMinutes: Int) {
        val clamped = rawMinutes.coerceIn(-180, 1440)
        val snapped = ((clamped + if (clamped >= 0) 7 else -7) / 15) * 15
        _uiState.update { current ->
            recalculateFromCache(current.copy(shiftMinutes = snapped.coerceIn(-180, 1440)))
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

    fun planTrip() {
        suggestionJob?.cancel()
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

                val sampled = RouteMath.sampleCheckpoints(
                    routePoints = route.points,
                    totalDistanceMeters = route.distanceMeters,
                    totalDriveSeconds = route.durationSeconds
                )
                val hydratedCheckpoints = repository.fetchBatchWeather(sampled)

                _uiState.update { current ->
                    val baseUpdated = current.copy(
                        originName = origin.name,
                        destName = dest.name,
                        routePoints = route.points,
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

    private fun recalculateFromCache(state: RoadTripUiState): RoadTripUiState {
        if (state.checkpoints.isEmpty()) return state
        val pace = activePaceConfig(state)
        val eval = RouteMath.evaluateRouteAtOffset(
            checkpoints = state.checkpoints,
            totalDriveSeconds = state.totalDriveSeconds,
            baseDepartureMs = state.baseDepartureMs,
            offsetMinutes = state.shiftMinutes,
            pace = pace
        )
        val insight = RouteMath.computeSmartInsight(
            currentEval = eval,
            checkpoints = state.checkpoints,
            totalDriveSeconds = state.totalDriveSeconds,
            baseDepartureMs = state.baseDepartureMs,
            currentShiftMin = state.shiftMinutes,
            pace = pace
        )
        return state.copy(evaluation = eval, smartInsight = insight)
    }

    private fun activePaceConfig(state: RoadTripUiState): PaceConfig {
        return if (state.paceProfile == PaceProfileType.CUSTOM) {
            PaceConfig(
                freqHrs = max(0.5, state.customFreqHrsText.toDoubleOrNull() ?: 2.5),
                stopMin = max(0, state.customStopMinText.toIntOrNull() ?: 0),
                mealMin = max(0, state.customMealMinText.toIntOrNull() ?: 0),
                mealThresholdHrs = 3.5
            )
        } else {
            PaceConfig(
                freqHrs = state.paceProfile.freqHrs,
                stopMin = state.paceProfile.stopMin,
                mealMin = state.paceProfile.mealMin,
                mealThresholdHrs = state.paceProfile.mealThresholdHrs
            )
        }
    }
}
