package com.example.ui

import com.example.domain.AppSettings
import com.example.domain.AutocompleteField
import com.example.domain.LatLon
import com.example.domain.PaceProfileType
import com.example.domain.PlaceSuggestion
import com.example.domain.RouteCheckpoint
import com.example.domain.RouteEvaluation
import com.example.domain.SmartInsight
import com.example.domain.StatusBanner

data class RoadTripUiState(
    val settings: AppSettings = AppSettings(),
    val isSettingsOpen: Boolean = false,
    val autocompleteCacheCount: Int = 0,
    val mapTileCacheBytes: Long = 0L,
    val cacheStatusMessage: String? = null,
    val originInput: String = "",
    val destInput: String = "",
    val selectedOriginCoords: LatLon? = null,
    val selectedDestCoords: LatLon? = null,
    val activeAutocompleteField: AutocompleteField = AutocompleteField.NONE,
    val originSuggestions: List<PlaceSuggestion> = emptyList(),
    val destSuggestions: List<PlaceSuggestion> = emptyList(),
    val isSearchingSuggestions: Boolean = false,
    val originName: String = "",
    val destName: String = "",
    val departureEpochMs: Long = System.currentTimeMillis(),
    val paceProfile: PaceProfileType = PaceProfileType.STANDARD,
    val customFreqHrsText: String = "2.5",
    val customStopMinText: String = "15",
    val customMealMinText: String = "45",
    val isLoading: Boolean = false,
    val loadingMessage: String = "Get Route Weather Forecast",
    val statusBanner: StatusBanner? = null,
    val routePoints: List<LatLon> = emptyList(),
    val totalDistanceMeters: Double = 0.0,
    val totalDriveSeconds: Double = 0.0,
    val checkpoints: List<RouteCheckpoint> = emptyList(),
    val baseDepartureMs: Long = System.currentTimeMillis(),
    val shiftMinutes: Int = 0,
    val evaluation: RouteEvaluation? = null,
    val smartInsight: SmartInsight? = null,
    val selectedCheckpointIdx: Int? = null,
    val routeFitNonce: Int = 0,
    val panToSelectedNonce: Int = 0,
    val isPopupVisible: Boolean = false
) {
    val hasResults: Boolean get() = evaluation != null && checkpoints.isNotEmpty()
}
