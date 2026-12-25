package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.PaceProfileType
import com.example.domain.ThemeMode
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.domain.VehicleMode
import com.example.ui.theme.RoadTripTheme

@Composable
fun SettingsScreen(
    settings: AppSettings,
    autocompleteCacheCount: Int,
    mapTileCacheBytes: Long,
    cacheStatusMessage: String?,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectUnitSystem: (UnitSystem) -> Unit,
    onSelectTimeFormat: (TimeFormat) -> Unit,
    onSelectVehicleMode: (VehicleMode) -> Unit,
    onCautionGustChanged: (Int) -> Unit,
    onHazardGustChanged: (Int) -> Unit,
    onHazardPrecipChanged: (Double) -> Unit,
    onLightSnowHazardToggled: (Boolean) -> Unit,
    onLookbackHoursSelected: (Int) -> Unit,
    onSelectDefaultPace: (PaceProfileType) -> Unit,
    onDefaultCustomFreqChanged: (String) -> Unit,
    onDefaultCustomStopChanged: (String) -> Unit,
    onDefaultCustomMealChanged: (String) -> Unit,
    onClearAutocompleteCache: () -> Unit,
    onClearMapTileCache: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors

    BackHandler(onBack = onBackClick)

    Scaffold(
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(innerPadding)
        ) {
            // Sticky top bar
            Surface(
                color = colors.headerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary
                        )
                    }
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                }
            }

            // Content
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    SettingsSectionCard(
                        title = stringResource(R.string.settings_section_appearance),
                        subtitle = stringResource(R.string.settings_appearance_subtitle)
                    ) {
                        ThemeOptionRow(
                            mode = ThemeMode.DARK,
                            title = stringResource(R.string.theme_dark_title),
                            subtitle = stringResource(R.string.theme_dark_subtitle),
                            icon = Icons.Rounded.DarkMode,
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { onSelectTheme(ThemeMode.DARK) }
                        )
                        ThemeOptionRow(
                            mode = ThemeMode.LIGHT,
                            title = stringResource(R.string.theme_light_title),
                            subtitle = stringResource(R.string.theme_light_subtitle),
                            icon = Icons.Rounded.LightMode,
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { onSelectTheme(ThemeMode.LIGHT) }
                        )
                        ThemeOptionRow(
                            mode = ThemeMode.SYSTEM,
                            title = stringResource(R.string.theme_system_title),
                            subtitle = stringResource(R.string.theme_system_subtitle),
                            icon = Icons.Rounded.SettingsBrightness,
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { onSelectTheme(ThemeMode.SYSTEM) }
                        )
                    }

                    UnitsAndClockSection(
                        unitSystem = settings.unitSystem,
                        timeFormat = settings.timeFormat,
                        onSelectUnitSystem = onSelectUnitSystem,
                        onSelectTimeFormat = onSelectTimeFormat
                    )

                    RiskThresholdsSection(
                        thresholds = settings.riskThresholds,
                        unitSystem = settings.unitSystem,
                        onSelectVehicleMode = onSelectVehicleMode,
                        onCautionGustChanged = onCautionGustChanged,
                        onHazardGustChanged = onHazardGustChanged,
                        onHazardPrecipChanged = onHazardPrecipChanged,
                        onLightSnowHazardToggled = onLightSnowHazardToggled,
                        onLookbackHoursSelected = onLookbackHoursSelected
                    )

                    DefaultTripPreferencesSection(
                        settings = settings,
                        onSelectDefaultPace = onSelectDefaultPace,
                        onCustomFreqChanged = onDefaultCustomFreqChanged,
                        onCustomStopChanged = onDefaultCustomStopChanged,
                        onCustomMealChanged = onDefaultCustomMealChanged
                    )

                    OfflineCacheSection(
                        autocompleteCacheCount = autocompleteCacheCount,
                        mapTileCacheBytes = mapTileCacheBytes,
                        cacheStatusMessage = cacheStatusMessage,
                        onClearAutocomplete = onClearAutocompleteCache,
                        onClearMapTiles = onClearMapTileCache
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionRow(
    mode: ThemeMode,
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = RoadTripTheme.colors
    val rowBg = if (selected) colors.accentContainer else colors.surfaceInput
    val rowBorder = if (selected) colors.accentBorder else colors.borderStrong

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .border(if (selected) 1.5.dp else 1.dp, rowBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("theme_option_${mode.name.lowercase()}")
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.accent else colors.textMuted,
            modifier = Modifier.size(22.dp)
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
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.accent,
                unselectedColor = colors.textFaint
            )
        )
    }
}
