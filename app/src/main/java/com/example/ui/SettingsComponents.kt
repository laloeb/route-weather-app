package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.PaceProfileType
import com.example.domain.RiskThresholds
import com.example.domain.RouteMath
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.domain.VehicleMode
import com.example.ui.theme.RoadTripTheme
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private val LOOKBACK_OPTIONS = listOf(0, 6, 12, 24, 36, 48)

@Composable
internal fun SettingsSectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val colors = RoadTripTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = colors.textSecondary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }

        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun UnitsAndClockSection(
    unitSystem: UnitSystem,
    timeFormat: TimeFormat,
    onSelectUnitSystem: (UnitSystem) -> Unit,
    onSelectTimeFormat: (TimeFormat) -> Unit
) {
    val colors = RoadTripTheme.colors
    SettingsSectionCard(
        title = stringResource(R.string.settings_section_units),
        subtitle = stringResource(R.string.settings_units_subtitle)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SelectableOptionTile(
                title = stringResource(R.string.unit_imperial_title),
                subtitle = stringResource(R.string.unit_imperial_sub),
                selected = unitSystem == UnitSystem.IMPERIAL,
                testTag = "unit_imperial_button",
                onClick = { onSelectUnitSystem(UnitSystem.IMPERIAL) },
                modifier = Modifier.weight(1f)
            )
            SelectableOptionTile(
                title = stringResource(R.string.unit_metric_title),
                subtitle = stringResource(R.string.unit_metric_sub),
                selected = unitSystem == UnitSystem.METRIC,
                testTag = "unit_metric_button",
                onClick = { onSelectUnitSystem(UnitSystem.METRIC) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.label_time_format),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SelectableOptionTile(
                title = stringResource(R.string.time_12h),
                subtitle = null,
                selected = timeFormat == TimeFormat.TWELVE_HOUR,
                testTag = "time_format_12h_button",
                onClick = { onSelectTimeFormat(TimeFormat.TWELVE_HOUR) },
                modifier = Modifier.weight(1f)
            )
            SelectableOptionTile(
                title = stringResource(R.string.time_24h),
                subtitle = null,
                selected = timeFormat == TimeFormat.TWENTY_FOUR_HOUR,
                testTag = "time_format_24h_button",
                onClick = { onSelectTimeFormat(TimeFormat.TWENTY_FOUR_HOUR) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RiskThresholdsSection(
    thresholds: RiskThresholds,
    unitSystem: UnitSystem,
    onSelectVehicleMode: (VehicleMode) -> Unit,
    onCautionGustChanged: (Int) -> Unit,
    onHazardGustChanged: (Int) -> Unit,
    onHazardPrecipChanged: (Double) -> Unit,
    onLightSnowHazardToggled: (Boolean) -> Unit,
    onLookbackHoursSelected: (Int) -> Unit
) {
    val colors = RoadTripTheme.colors
    val minHazardGust = max(thresholds.cautionGustMph + 5, 15).coerceAtMost(80)

    val standardWindLabel = "${formatGustValue(VehicleMode.STANDARD.cautionGustMph, unitSystem)} / ${RouteMath.formatWindSpeed(VehicleMode.STANDARD.hazardGustMph, unitSystem)}"
    val rvWindLabel = "${formatGustValue(VehicleMode.HIGH_PROFILE.cautionGustMph, unitSystem)} / ${RouteMath.formatWindSpeed(VehicleMode.HIGH_PROFILE.hazardGustMph, unitSystem)}"

    SettingsSectionCard(
        title = stringResource(R.string.settings_section_risk),
        subtitle = stringResource(R.string.settings_risk_subtitle)
    ) {
        // Vehicle mode presets
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            VehiclePresetTile(
                icon = Icons.Rounded.DirectionsCar,
                title = stringResource(R.string.vehicle_standard_title),
                subtitle = standardWindLabel,
                selected = thresholds.vehicleMode == VehicleMode.STANDARD,
                testTag = "vehicle_standard_button",
                onClick = { onSelectVehicleMode(VehicleMode.STANDARD) },
                modifier = Modifier.weight(1f)
            )
            VehiclePresetTile(
                icon = Icons.Rounded.LocalShipping,
                title = stringResource(R.string.vehicle_rv_title),
                subtitle = rvWindLabel,
                selected = thresholds.vehicleMode == VehicleMode.HIGH_PROFILE,
                testTag = "vehicle_rv_button",
                onClick = { onSelectVehicleMode(VehicleMode.HIGH_PROFILE) },
                modifier = Modifier.weight(1f)
            )
            VehiclePresetTile(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.vehicle_custom_title),
                subtitle = stringResource(R.string.vehicle_custom_sub),
                selected = thresholds.vehicleMode == VehicleMode.CUSTOM,
                testTag = "vehicle_custom_button",
                onClick = { onSelectVehicleMode(VehicleMode.CUSTOM) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

        // Light snow severity toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onLightSnowHazardToggled(!thresholds.lightSnowIsHazard) }
                .padding(vertical = 4.dp)
                .testTag("light_snow_hazard_row")
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.label_light_snow_hazard),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.label_light_snow_hazard_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
            Switch(
                checked = thresholds.lightSnowIsHazard,
                onCheckedChange = onLightSnowHazardToggled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.accentOnSolid,
                    checkedTrackColor = colors.hazardDot,
                    uncheckedThumbColor = colors.cautionDot,
                    uncheckedTrackColor = colors.surfaceElevated,
                    uncheckedBorderColor = colors.borderStrong
                ),
                modifier = Modifier.testTag("light_snow_hazard_switch")
            )
        }

        HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

        // Caution Wind Gusts Slider
        ThresholdSliderBlock(
            label = stringResource(R.string.label_caution_gust),
            valueText = RouteMath.formatWindSpeed(thresholds.cautionGustMph, unitSystem),
            valueColor = colors.cautionText,
            value = thresholds.cautionGustMph.toFloat(),
            valueRange = 10f..60f,
            steps = 0,
            onValueChange = { onCautionGustChanged(it.roundToInt()) },
            testTag = "caution_gust_slider"
        )

        // Hazard Wind Gusts Slider
        ThresholdSliderBlock(
            label = stringResource(R.string.label_hazard_gust),
            valueText = RouteMath.formatWindSpeed(thresholds.hazardGustMph, unitSystem),
            valueColor = colors.hazardText,
            value = thresholds.hazardGustMph.coerceIn(minHazardGust, 80).toFloat(),
            valueRange = minHazardGust.toFloat()..80f,
            steps = 0,
            onValueChange = { onHazardGustChanged(it.roundToInt()) },
            testTag = "hazard_gust_slider"
        )

        // Hazard Rain Rate Slider
        ThresholdSliderBlock(
            label = stringResource(R.string.label_hazard_precip),
            valueText = formatPrecipRate(thresholds.hazardPrecipInch, unitSystem),
            valueColor = colors.hazardText,
            value = thresholds.hazardPrecipInch.toFloat().coerceIn(0.05f, 1.0f),
            valueRange = 0.05f..1.0f,
            steps = 18,
            onValueChange = { onHazardPrecipChanged(it.toDouble()) },
            testTag = "hazard_precip_slider"
        )

        HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

        // Dry-Road Freezing Lookback chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.label_dry_lookback),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = stringResource(R.string.label_dry_lookback_sub),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LOOKBACK_OPTIONS.forEach { hrs ->
                    val selected = thresholds.dryRoadLookbackHours == hrs
                    val label = if (hrs == 0) "Off" else "${hrs}h"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.accentContainer else colors.surfaceInput)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.accentBorder else colors.borderStrong,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onLookbackHoursSelected(hrs) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("lookback_chip_${hrs}h")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) colors.accentSubtext else colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DefaultTripPreferencesSection(
    settings: AppSettings,
    onSelectDefaultPace: (PaceProfileType) -> Unit,
    onCustomFreqChanged: (String) -> Unit,
    onCustomStopChanged: (String) -> Unit,
    onCustomMealChanged: (String) -> Unit
) {
    val colors = RoadTripTheme.colors
    SettingsSectionCard(
        title = stringResource(R.string.settings_section_defaults),
        subtitle = stringResource(R.string.settings_defaults_subtitle)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DefaultPaceTile(
                    profile = PaceProfileType.NONSTOP,
                    selected = settings.defaultPaceProfile == PaceProfileType.NONSTOP,
                    onClick = { onSelectDefaultPace(PaceProfileType.NONSTOP) },
                    modifier = Modifier.weight(1f)
                )
                DefaultPaceTile(
                    profile = PaceProfileType.SOLO,
                    selected = settings.defaultPaceProfile == PaceProfileType.SOLO,
                    onClick = { onSelectDefaultPace(PaceProfileType.SOLO) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DefaultPaceTile(
                    profile = PaceProfileType.STANDARD,
                    selected = settings.defaultPaceProfile == PaceProfileType.STANDARD,
                    onClick = { onSelectDefaultPace(PaceProfileType.STANDARD) },
                    modifier = Modifier.weight(1f)
                )
                DefaultPaceTile(
                    profile = PaceProfileType.FAMILY,
                    selected = settings.defaultPaceProfile == PaceProfileType.FAMILY,
                    onClick = { onSelectDefaultPace(PaceProfileType.FAMILY) },
                    modifier = Modifier.weight(1f)
                )
            }
            DefaultPaceTile(
                profile = PaceProfileType.CUSTOM,
                selected = settings.defaultPaceProfile == PaceProfileType.CUSTOM,
                onClick = { onSelectDefaultPace(PaceProfileType.CUSTOM) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(visible = settings.defaultPaceProfile == PaceProfileType.CUSTOM) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceInput)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                SettingsNumberField(
                    label = stringResource(R.string.label_custom_every_hrs),
                    value = settings.defaultCustomFreqHrs,
                    onValueChange = onCustomFreqChanged,
                    keyboardType = KeyboardType.Decimal,
                    tag = "default_custom_freq_input",
                    modifier = Modifier.weight(1f)
                )
                SettingsNumberField(
                    label = stringResource(R.string.label_custom_stop_min),
                    value = settings.defaultCustomStopMin,
                    onValueChange = onCustomStopChanged,
                    keyboardType = KeyboardType.Number,
                    tag = "default_custom_stop_input",
                    modifier = Modifier.weight(1f)
                )
                SettingsNumberField(
                    label = stringResource(R.string.label_custom_meal_min),
                    value = settings.defaultCustomMealMin,
                    onValueChange = onCustomMealChanged,
                    keyboardType = KeyboardType.Number,
                    tag = "default_custom_meal_input",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun OfflineCacheSection(
    autocompleteCacheCount: Int,
    mapTileCacheBytes: Long,
    cacheStatusMessage: String?,
    onClearAutocomplete: () -> Unit,
    onClearMapTiles: () -> Unit
) {
    val colors = RoadTripTheme.colors
    SettingsSectionCard(
        title = stringResource(R.string.settings_section_cache),
        subtitle = stringResource(R.string.settings_cache_subtitle)
    ) {
        CacheActionRow(
            icon = Icons.Rounded.Search,
            title = stringResource(R.string.cache_autocomplete_title),
            subtitle = if (autocompleteCacheCount == 1) "1 saved search" else "$autocompleteCacheCount saved searches",
            enabled = autocompleteCacheCount > 0,
            testTag = "clear_autocomplete_cache_button",
            onClick = onClearAutocomplete
        )

        HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

        CacheActionRow(
            icon = Icons.Rounded.Map,
            title = stringResource(R.string.cache_map_tiles_title),
            subtitle = RouteMath.formatBytes(mapTileCacheBytes),
            enabled = mapTileCacheBytes > 0L,
            testTag = "clear_map_tiles_cache_button",
            onClick = onClearMapTiles
        )

        AnimatedVisibility(visible = cacheStatusMessage != null) {
            if (cacheStatusMessage != null) {
                Text(
                    text = cacheStatusMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.clearText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.clearBg)
                        .border(1.dp, colors.clearBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("cache_status_message")
                )
            }
        }
    }
}

@Composable
private fun SelectableOptionTile(
    title: String,
    subtitle: String?,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accentContainer else colors.surfaceInput)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accentBorder else colors.borderStrong,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.accentSubtext else colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (selected) colors.accentText else colors.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VehiclePresetTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accentContainer else colors.surfaceInput)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accentBorder else colors.borderStrong,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.accent else colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.accentSubtext else colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) colors.accentText else colors.textMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ThresholdSliderBlock(
    label: String,
    valueText: String,
    valueColor: androidx.compose.ui.graphics.Color,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val colors = RoadTripTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = valueColor,
                activeTrackColor = valueColor,
                inactiveTrackColor = colors.surfaceElevated,
                activeTickColor = valueColor,
                inactiveTickColor = colors.borderStrong
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun DefaultPaceTile(
    profile: PaceProfileType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accentContainer else colors.surfaceInput)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accentBorder else colors.borderStrong,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("default_pace_${profile.name.lowercase()}")
    ) {
        Text(
            text = "${profile.emoji} ${profile.displayTitle}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.accentSubtext else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = profile.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) colors.accentText else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    tag: String,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.accentBorder,
                unfocusedBorderColor = colors.borderStrong,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
        )
    }
}

@Composable
private fun CacheActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = RoadTripTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (enabled) colors.surfaceElevated else colors.surfaceInput)
                .border(
                    width = 1.dp,
                    color = if (enabled) colors.borderStrong else colors.border,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = if (enabled) colors.hazardText else colors.textFaint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.action_clear),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) colors.textPrimary else colors.textFaint
                )
            }
        }
    }
}

private fun formatGustValue(mph: Int, unitSystem: UnitSystem): String {
    return when (unitSystem) {
        UnitSystem.IMPERIAL -> mph.toString()
        UnitSystem.METRIC -> RouteMath.mphToKmh(mph).toString()
    }
}

private fun formatPrecipRate(inch: Double, unitSystem: UnitSystem): String {
    return when (unitSystem) {
        UnitSystem.IMPERIAL -> String.format(Locale.US, "%.2f in/hr", inch)
        UnitSystem.METRIC -> {
            val mm = RouteMath.inchToMm(inch)
            String.format(Locale.US, "%.1f mm/hr", mm).replace(".0 mm/hr", " mm/hr")
        }
    }
}
