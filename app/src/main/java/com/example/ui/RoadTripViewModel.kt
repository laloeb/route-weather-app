package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RouteWeatherRepository
import com.example.domain.BannerType
import com.example.domain.PaceConfig
import com.example.domain.PaceProfileType
import com.example.domain.RouteMath
import com.example.domain.SampleRoute
import com.example.domain.StatusBanner
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class RoadTripViewModel(
    private val repository: RouteWeatherRepository = RouteWeatherRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoadTripUiState())
    val uiState: StateFlow<RoadTripUiState> = _uiState.asStateFlow()

    fun onOriginChanged(value: String) {
        _uiState.update { it.copy(originInput = value) }
    }

    fun onDestChanged(value: String) {
        _uiState.update { it.copy(destInput = value) }
    }

    fun onDepartureSelected(epochMs: Long) {
        _uiState.update { it.copy(departureEpochMs = epochMs) }
    }

    fun swapEndpoints() {
        _uiState.update {
            it.copy(
                originInput = it.destInput,
                destInput = it.originInput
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
        val formatted = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        _uiState.update {
            it.copy(
                originInput = formatted,
                statusBanner = null
            )
        }
    }

    fun applySampleRoute(sample: SampleRoute) {
        _uiState.update {
            it.copy(
                originInput = sample.origin,
                destInput = sample.destination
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
        val snapshot = _uiState.value
        if (snapshot.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    statusBanner = null,
                    isLoading = true,
                    loadingMessage = "Finding locations…"
                )
            }

            try {
                val originDeferred = async { repository.geocodePlace(snapshot.originInput) }
                val destDeferred = async { repository.geocodePlace(snapshot.destInput) }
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
