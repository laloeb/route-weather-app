package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.EvaluatedCheckpoint
import com.example.domain.LatLon
import com.example.domain.RouteMath
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.domain.WeatherRisk
import com.example.ui.theme.RoadTripTheme
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val MAX_RENDERED_POLYLINE_POINTS = 500

private data class MarkerIconKey(
    val risk: WeatherRisk,
    val isEndpoint: Boolean,
    val isSelected: Boolean,
    val isDark: Boolean
)

private class MapRenderCache {
    var lastIsDark: Boolean? = null
    var lastRoutePointsRef: List<LatLon>? = null
    var lastPolylineHex: String? = null
    var lastMarkerSignature: List<MarkerIconKey>? = null
    var lastMarkerCoords: List<Pair<Double, Double>>? = null
    var routePolyline: Polyline? = null
    val markers: MutableList<Marker> = mutableListOf()
    val iconCache: MutableMap<MarkerIconKey, BitmapDrawable> = mutableMapOf()
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun RouteMapCard(
    routePoints: List<LatLon>,
    evaluatedCheckpoints: List<EvaluatedCheckpoint>,
    checkpointCount: Int,
    originName: String,
    destName: String,
    selectedCheckpointIdx: Int?,
    isPopupVisible: Boolean,
    routeFitNonce: Int,
    panToSelectedNonce: Int,
    unitSystem: UnitSystem,
    timeFormat: TimeFormat,
    onMarkerClick: (Int) -> Unit,
    onDismissPopup: () -> Unit,
    mapHeightDp: Int = 380,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    val isDark = colors.isDark
    val markerBorderHex = colors.mapMarkerBorderHex
    val polylineHex = colors.polylineColorHex

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)

    var lastFittedNonce by remember { mutableIntStateOf(0) }
    var lastPannedNonce by remember { mutableIntStateOf(0) }
    val renderCache = remember { MapRenderCache() }

    val darkTileFilter = remember {
        val satMatrix = ColorMatrix().apply { setSaturation(0.85f) }
        val contrast = 1.06f
        val brightnessOffset = -18f
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightnessOffset,
                0f, contrast, 0f, 0f, brightnessOffset,
                0f, 0f, contrast, 0f, brightnessOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(bcMatrix)
        ColorMatrixColorFilter(satMatrix)
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            minZoomLevel = 3.0
            maxZoomLevel = 18.0
            controller.setZoom(4.2)
            controller.setCenter(GeoPoint(39.8283, -98.5795))

            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            renderCache.routePolyline = null
            renderCache.markers.clear()
            renderCache.iconCache.clear()
            mapView.overlays.clear()
            mapView.onDetach()
        }
    }

    // Fit bounding box when a new route is calculated
    LaunchedEffect(routeFitNonce) {
        if (routeFitNonce > lastFittedNonce && routePoints.isNotEmpty()) {
            lastFittedNonce = routeFitNonce
            val sampled = downsamplePoints(routePoints, 150)
            val geoPoints = sampled.map { GeoPoint(it.lat, it.lon) }
            val box = BoundingBox.fromGeoPointsSafe(geoPoints)
            mapView.post {
                runCatching {
                    mapView.zoomToBoundingBox(box, true, 90)
                }
            }
        }
    }

    // Smoothly pan to selected checkpoint when tapped from timeline
    LaunchedEffect(panToSelectedNonce) {
        if (panToSelectedNonce > lastPannedNonce) {
            lastPannedNonce = panToSelectedNonce
            val cp = evaluatedCheckpoints.getOrNull(selectedCheckpointIdx ?: -1)
            if (cp != null) {
                mapView.controller.animateTo(GeoPoint(cp.lat, cp.lon))
            }
        }
    }

    val selectedCp: EvaluatedCheckpoint? = if (isPopupVisible && selectedCheckpointIdx != null) {
        evaluatedCheckpoints.getOrNull(selectedCheckpointIdx)
    } else {
        null
    }

    Surface(
        color = colors.surfaceTranslucent,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
    ) {
        Column {
            // Map Header & Legend
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = stringResource(R.string.map_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    if (checkpointCount > 0) {
                        Text(
                            text = "($checkpointCount)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LegendDot(colors.clearDot, stringResource(R.string.legend_clear))
                    LegendDot(colors.cautionDot, stringResource(R.string.legend_caution))
                    LegendDot(colors.hazardDot, stringResource(R.string.legend_hazard))
                }
            }
            HorizontalDivider(color = colors.border)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mapHeightDp.dp)
                    .background(colors.surfaceInput)
                    .testTag("route_map_container")
            ) {
                AndroidView(
                    factory = { mapView },
                    update = { map ->
                        var needsInvalidate = false

                        // Update tile color filter only when theme actually changes
                        if (renderCache.lastIsDark != isDark) {
                            renderCache.lastIsDark = isDark
                            map.overlayManager.tilesOverlay.setColorFilter(
                                if (isDark) darkTileFilter else null
                            )
                            needsInvalidate = true
                        }

                        // Reuse a single Polyline overlay and update only when route or color changes
                        if (renderCache.lastRoutePointsRef !== routePoints ||
                            renderCache.lastPolylineHex != polylineHex
                        ) {
                            renderCache.lastRoutePointsRef = routePoints
                            renderCache.lastPolylineHex = polylineHex

                            if (routePoints.size >= 2) {
                                val simplifiedPoints = downsamplePoints(routePoints, MAX_RENDERED_POLYLINE_POINTS)
                                val line = renderCache.routePolyline ?: Polyline(map).apply {
                                    outlinePaint.strokeWidth = 10f
                                    outlinePaint.strokeCap = Paint.Cap.ROUND
                                    outlinePaint.strokeJoin = Paint.Join.ROUND
                                    outlinePaint.alpha = 225
                                    map.overlays.add(0, this)
                                    renderCache.routePolyline = this
                                }
                                line.outlinePaint.color = AndroidColor.parseColor(polylineHex)
                                line.setPoints(simplifiedPoints.map { GeoPoint(it.lat, it.lon) })
                            } else {
                                renderCache.routePolyline?.let {
                                    map.overlays.remove(it)
                                    renderCache.routePolyline = null
                                }
                            }
                            needsInvalidate = true
                        }

                        // Compute lightweight marker keys so we only touch markers when icons/positions change
                        val newSignature = evaluatedCheckpoints.mapIndexed { idx, cp ->
                            MarkerIconKey(
                                risk = cp.weather?.wmo?.risk ?: WeatherRisk.CLEAR,
                                isEndpoint = idx == 0 || idx == evaluatedCheckpoints.lastIndex,
                                isSelected = idx == selectedCheckpointIdx,
                                isDark = isDark
                            )
                        }
                        val newCoords = evaluatedCheckpoints.map { it.lat to it.lon }

                        if (renderCache.lastMarkerSignature != newSignature ||
                            renderCache.lastMarkerCoords != newCoords
                        ) {
                            val coordsChanged = renderCache.lastMarkerCoords != newCoords
                            renderCache.lastMarkerSignature = newSignature
                            renderCache.lastMarkerCoords = newCoords

                            val density = map.context.resources.displayMetrics.density

                            // Adjust marker pool size in place instead of clearing all overlays
                            while (renderCache.markers.size > evaluatedCheckpoints.size) {
                                val removed = renderCache.markers.removeAt(renderCache.markers.lastIndex)
                                map.overlays.remove(removed)
                            }
                            while (renderCache.markers.size < evaluatedCheckpoints.size) {
                                val idx = renderCache.markers.size
                                val marker = Marker(map).apply {
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    infoWindow = null
                                    setOnMarkerClickListener { _, _ ->
                                        currentOnMarkerClick(idx)
                                        true
                                    }
                                }
                                renderCache.markers.add(marker)
                                map.overlays.add(marker)
                            }

                            evaluatedCheckpoints.forEachIndexed { idx, cp ->
                                val marker = renderCache.markers[idx]
                                if (coordsChanged) {
                                    marker.position = GeoPoint(cp.lat, cp.lon)
                                }
                                val key = newSignature[idx]
                                val drawable = renderCache.iconCache.getOrPut(key) {
                                    val riskColorHex = when (key.risk) {
                                        WeatherRisk.HAZARD -> "#F43F5E"
                                        WeatherRisk.CAUTION -> if (key.isDark) "#FBBF24" else "#F59E0B"
                                        WeatherRisk.CLEAR -> if (key.isDark) "#34D399" else "#10B981"
                                    }
                                    val radiusDp = when {
                                        key.isSelected -> 11f
                                        key.isEndpoint -> 9f
                                        else -> 7f
                                    }
                                    val bmp = createCircleMarkerBitmap(
                                        fillHex = riskColorHex,
                                        borderHex = markerBorderHex,
                                        haloHex = polylineHex,
                                        radiusPx = radiusDp * density,
                                        borderPx = 2.5f * density,
                                        selected = key.isSelected,
                                        density = density
                                    )
                                    BitmapDrawable(map.context.resources, bmp)
                                }
                                marker.icon = drawable
                            }
                            needsInvalidate = true
                        }

                        if (needsInvalidate) {
                            map.invalidate()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Theme-aware popup card
                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedCp != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    if (selectedCp != null) {
                        val lastIdx = evaluatedCheckpoints.lastIndex.coerceAtLeast(0)
                        val title = when (selectedCp.index) {
                            0 -> "Start: $originName"
                            lastIdx -> "Finish: $destName"
                            else -> RouteMath.formatMilestone(selectedCp.distanceMiles, unitSystem)
                        }
                        MapCheckpointPopup(
                            title = title,
                            checkpoint = selectedCp,
                            unitSystem = unitSystem,
                            timeFormat = timeFormat,
                            onDismiss = onDismissPopup
                        )
                    }
                }
            }
        }
    }
}

private fun downsamplePoints(points: List<LatLon>, maxPoints: Int): List<LatLon> {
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

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = RoadTripTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun MapCheckpointPopup(
    title: String,
    checkpoint: EvaluatedCheckpoint,
    unitSystem: UnitSystem,
    timeFormat: TimeFormat,
    onDismiss: () -> Unit
) {
    val colors = RoadTripTheme.colors
    val weather = checkpoint.weather
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface.copy(alpha = 0.96f))
            .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
            .testTag("map_checkpoint_popup")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "ETA: ${RouteMath.formatDayTime(checkpoint.etaMs, timeFormat)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            if (weather != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(text = weather.wmo.emoji, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${RouteMath.formatTemp(weather.tempF, unitSystem)} · ${weather.wmo.label}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = "Rain: ${weather.precipProb}% (${RouteMath.formatPrecipInch(weather.precipInch, unitSystem)}) · Gusts: ${RouteMath.formatWindSpeed(weather.gustsMph, unitSystem)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("close_map_popup_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_close_popup),
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun createCircleMarkerBitmap(
    fillHex: String,
    borderHex: String,
    haloHex: String,
    radiusPx: Float,
    borderPx: Float,
    selected: Boolean,
    density: Float
): Bitmap {
    val haloPx = if (selected) 5f * density else 0f
    val totalRadius = radiusPx + borderPx + haloPx
    val size = (totalRadius * 2f).roundToInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = size / 2f

    if (selected) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor(haloHex)
            alpha = 115
            style = Paint.Style.FILL
        }
        canvas.drawCircle(center, center, totalRadius, haloPaint)
    }

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(borderHex)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radiusPx + borderPx, borderPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(fillHex)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radiusPx, fillPaint)

    return bitmap
}
