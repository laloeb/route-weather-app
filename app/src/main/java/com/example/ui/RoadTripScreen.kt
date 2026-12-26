package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LocationHelper
import com.example.domain.BannerType
import com.example.ui.components.CheckpointTimelineCard
import com.example.ui.components.DepartureDateTimeDialog
import com.example.ui.components.DepartureShiftCard
import com.example.ui.components.PitStopBadgeRow
import com.example.ui.components.RouteMapCard
import com.example.ui.components.RoutePlannerCard
import com.example.ui.components.SmartInsightBanner
import com.example.ui.components.StatusBannerCard
import com.example.ui.components.SummaryMetricsGrid
import com.example.ui.components.TimelineHeaderCard
import com.example.ui.components.TopHeaderBar
import com.example.ui.theme.RoadTripTheme
import kotlinx.coroutines.launch

@Composable
fun RoadTripScreen(
    viewModel: RoadTripViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Crossfade(
        targetState = state.isSettingsOpen,
        label = "planner_settings_crossfade"
    ) { showSettings ->
        if (showSettings) {
            SettingsScreen(
                settings = state.settings,
                autocompleteCacheCount = state.autocompleteCacheCount,
                mapTileCacheBytes = state.mapTileCacheBytes,
                cacheStatusMessage = state.cacheStatusMessage,
                onSelectTheme = viewModel::setThemeMode,
                onSelectUnitSystem = viewModel::setUnitSystem,
                onSelectTimeFormat = viewModel::setTimeFormat,
                onSelectVehicleMode = viewModel::setVehicleMode,
                onCautionGustChanged = viewModel::setCautionGustMph,
                onHazardGustChanged = viewModel::setHazardGustMph,
                onHazardPrecipChanged = viewModel::setHazardPrecipInch,
                onLightSnowHazardToggled = viewModel::setLightSnowIsHazard,
                onLookbackHoursSelected = viewModel::setDryRoadLookbackHours,
                onSelectDefaultPace = viewModel::setDefaultPaceProfile,
                onDefaultCustomFreqChanged = viewModel::setDefaultCustomFreqHrs,
                onDefaultCustomStopChanged = viewModel::setDefaultCustomStopMin,
                onDefaultCustomMealChanged = viewModel::setDefaultCustomMealMin,
                onClearAutocompleteCache = viewModel::clearAutocompleteCache,
                onClearMapTileCache = viewModel::clearMapTileCache,
                onBackClick = viewModel::closeSettings
            )
        } else {
            PlannerMainContent(
                state = state,
                viewModel = viewModel
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlannerMainContent(
    state: RoadTripUiState,
    viewModel: RoadTripViewModel
) {
    val colors = RoadTripTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var showDateTimeDialog by remember { mutableStateOf(false) }

    val evaluation = state.evaluation
    val evaluatedCheckpoints = evaluation?.checkpoints.orEmpty()
    val mapBringIntoView = remember { BringIntoViewRequester() }
    val checkpointRequesters = remember(evaluatedCheckpoints.size) {
        List(evaluatedCheckpoints.size) { BringIntoViewRequester() }
    }

    val fetchingGpsMsg = stringResource(R.string.info_gps_fetching)
    val gpsPermissionMsg = stringResource(R.string.error_gps_permission)
    val gpsUnavailableMsg = stringResource(R.string.error_gps_unavailable)

    fun fetchDeviceLocation() {
        viewModel.showStatus(fetchingGpsMsg, BannerType.INFO)
        coroutineScope.launch {
            val location = LocationHelper.getCurrentLocation(context)
            if (location != null) {
                viewModel.onGpsLocationResolved(location.latitude, location.longitude)
            } else {
                viewModel.showStatus(gpsUnavailableMsg, BannerType.ERROR)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchDeviceLocation()
        } else {
            viewModel.showStatus(gpsPermissionMsg, BannerType.ERROR)
        }
    }

    fun requestGpsLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchDeviceLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 840.dp
            val isMediumOrWide = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxSize()) {
                TopHeaderBar(
                    showLiveApiBadge = isMediumOrWide,
                    onSettingsClick = viewModel::openSettings
                )

                // Use verticalScroll instead of LazyColumn so OSMDroid's MapView stays alive
                // during scrolling (only 10–16 timeline cards exist, avoiding detach/recreate ANRs).
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
                ) {
                    // Status banner
                    if (state.statusBanner != null) {
                        StatusBannerCard(
                            banner = state.statusBanner,
                            onDismiss = viewModel::dismissStatus,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1120.dp)
                        )
                    }

                    // Top controls + map (2-column on wide screens, stacked on phones)
                    val onMapMarkerClick: (Int) -> Unit = remember(checkpointRequesters) {
                        { idx ->
                            viewModel.selectCheckpoint(idx, panMap = false)
                            coroutineScope.launch {
                                checkpointRequesters.getOrNull(idx)?.bringIntoView()
                            }
                        }
                    }

                    if (isWideScreen) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1120.dp)
                        ) {
                            RoutePlannerCard(
                                state = state,
                                onOriginChanged = viewModel::onOriginChanged,
                                onDestChanged = viewModel::onDestChanged,
                                onSuggestionSelected = viewModel::selectSuggestion,
                                onDismissAutocomplete = viewModel::dismissAutocomplete,
                                onSwapClick = viewModel::swapEndpoints,
                                onGpsClick = { requestGpsLocation() },
                                onSampleClick = viewModel::applySampleRoute,
                                onDepartureClick = { showDateTimeDialog = true },
                                onChangePaceClick = viewModel::openSettings,
                                onPlanTripClick = viewModel::planTrip,
                                modifier = Modifier.weight(5f)
                            )
                            RouteMapCard(
                                routePoints = state.routePoints,
                                evaluatedCheckpoints = evaluatedCheckpoints,
                                checkpointCount = state.checkpoints.size,
                                originName = state.originName,
                                destName = state.destName,
                                selectedCheckpointIdx = state.selectedCheckpointIdx,
                                isPopupVisible = state.isPopupVisible,
                                routeFitNonce = state.routeFitNonce,
                                panToSelectedNonce = state.panToSelectedNonce,
                                unitSystem = state.settings.unitSystem,
                                timeFormat = state.settings.timeFormat,
                                onMarkerClick = onMapMarkerClick,
                                onDismissPopup = viewModel::dismissMapPopup,
                                mapHeightDp = 490,
                                modifier = Modifier
                                    .weight(7f)
                                    .bringIntoViewRequester(mapBringIntoView)
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            RoutePlannerCard(
                                state = state,
                                onOriginChanged = viewModel::onOriginChanged,
                                onDestChanged = viewModel::onDestChanged,
                                onSuggestionSelected = viewModel::selectSuggestion,
                                onDismissAutocomplete = viewModel::dismissAutocomplete,
                                onSwapClick = viewModel::swapEndpoints,
                                onGpsClick = { requestGpsLocation() },
                                onSampleClick = viewModel::applySampleRoute,
                                onDepartureClick = { showDateTimeDialog = true },
                                onChangePaceClick = viewModel::openSettings,
                                onPlanTripClick = viewModel::planTrip
                            )
                            RouteMapCard(
                                routePoints = state.routePoints,
                                evaluatedCheckpoints = evaluatedCheckpoints,
                                checkpointCount = state.checkpoints.size,
                                originName = state.originName,
                                destName = state.destName,
                                selectedCheckpointIdx = state.selectedCheckpointIdx,
                                isPopupVisible = state.isPopupVisible,
                                routeFitNonce = state.routeFitNonce,
                                panToSelectedNonce = state.panToSelectedNonce,
                                unitSystem = state.settings.unitSystem,
                                timeFormat = state.settings.timeFormat,
                                onMarkerClick = onMapMarkerClick,
                                onDismissPopup = viewModel::dismissMapPopup,
                                mapHeightDp = if (isMediumOrWide) 420 else 340,
                                modifier = Modifier.bringIntoViewRequester(mapBringIntoView)
                            )
                        }
                    }

                    // Results section
                    if (evaluation != null && evaluatedCheckpoints.isNotEmpty()) {
                        SummaryMetricsGrid(
                            totalDistanceMeters = state.totalDistanceMeters,
                            totalDriveSeconds = state.totalDriveSeconds,
                            evaluation = evaluation,
                            isWideScreen = isMediumOrWide,
                            unitSystem = state.settings.unitSystem,
                            timeFormat = state.settings.timeFormat,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1120.dp)
                        )

                        state.smartInsight?.let { insight ->
                            SmartInsightBanner(
                                insight = insight,
                                onApplyShift = viewModel::applySuggestedShift,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 1120.dp)
                            )
                        }

                        DepartureShiftCard(
                            shiftMinutes = state.shiftMinutes,
                            effectiveStartMs = evaluation.startMs,
                            timeFormat = state.settings.timeFormat,
                            onShiftChanged = viewModel::updateShiftMinutes,
                            onAddDelay = viewModel::addDelayMinutes,
                            onResetShift = viewModel::resetShift,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1120.dp)
                        )

                        Surface(
                            color = colors.surfaceTranslucent,
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1120.dp)
                                .border(
                                    1.dp,
                                    colors.border,
                                    RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            TimelineHeaderCard()
                        }

                        evaluatedCheckpoints.forEachIndexed { idx, cp ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 1120.dp)
                                    .bringIntoViewRequester(checkpointRequesters[idx])
                            ) {
                                if (cp.addedStopHere > 0) {
                                    PitStopBadgeRow(addedStopMinutes = cp.addedStopHere)
                                }
                                CheckpointTimelineCard(
                                    checkpoint = cp,
                                    totalCount = evaluatedCheckpoints.size,
                                    originName = state.originName,
                                    destName = state.destName,
                                    isSelected = state.selectedCheckpointIdx == cp.index,
                                    unitSystem = state.settings.unitSystem,
                                    timeFormat = state.settings.timeFormat,
                                    thresholds = state.settings.riskThresholds,
                                    onClick = {
                                        viewModel.selectCheckpoint(cp.index, panMap = true)
                                        coroutineScope.launch {
                                            mapBringIntoView.bringIntoView()
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Footer attribution
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.footer_attribution),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textFaint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 640.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    if (showDateTimeDialog) {
        DepartureDateTimeDialog(
            initialEpochMs = state.departureEpochMs,
            timeFormat = state.settings.timeFormat,
            onDismiss = { showDateTimeDialog = false },
            onConfirm = { epochMs ->
                viewModel.onDepartureSelected(epochMs)
                showDateTimeDialog = false
            }
        )
    }
}
