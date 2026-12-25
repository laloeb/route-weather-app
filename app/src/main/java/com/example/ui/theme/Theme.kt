package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.domain.ThemeMode

@Immutable
data class RoadTripPalette(
    val isDark: Boolean,
    val bg: Color,
    val headerBg: Color,
    val surface: Color,
    val surfaceTranslucent: Color,
    val surfaceInput: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textFaint: Color,
    val accent: Color,
    val accentText: Color,
    val accentSubtext: Color,
    val accentContainer: Color,
    val accentBorder: Color,
    val accentOnSolid: Color,
    val clearText: Color,
    val clearBg: Color,
    val clearBorder: Color,
    val clearDot: Color,
    val cautionText: Color,
    val cautionBg: Color,
    val cautionBorder: Color,
    val cautionDot: Color,
    val hazardText: Color,
    val hazardBg: Color,
    val hazardBorder: Color,
    val hazardDot: Color,
    val infoText: Color,
    val infoBg: Color,
    val infoBorder: Color,
    val mapMarkerBorderHex: String,
    val polylineColorHex: String
)

private val DarkRoadTripPalette = RoadTripPalette(
    isDark = true,
    bg = Slate950,
    headerBg = Slate950.copy(alpha = 0.94f),
    surface = Slate900,
    surfaceTranslucent = Slate900.copy(alpha = 0.85f),
    surfaceInput = Slate950,
    surfaceElevated = Slate800,
    border = Slate800,
    borderStrong = Slate700,
    textPrimary = White,
    textSecondary = Slate200,
    textMuted = Slate400,
    textFaint = Slate500,
    accent = Sky400,
    accentText = Sky300,
    accentSubtext = Sky200,
    accentContainer = Sky500.copy(alpha = 0.16f),
    accentBorder = Sky500,
    accentOnSolid = Slate950,
    clearText = Emerald400,
    clearBg = Emerald500.copy(alpha = 0.15f),
    clearBorder = Emerald500.copy(alpha = 0.42f),
    clearDot = Emerald400,
    cautionText = Amber300,
    cautionBg = Amber500.copy(alpha = 0.15f),
    cautionBorder = Amber500.copy(alpha = 0.42f),
    cautionDot = Amber400,
    hazardText = Rose400,
    hazardBg = Rose500.copy(alpha = 0.15f),
    hazardBorder = Rose500.copy(alpha = 0.42f),
    hazardDot = Rose500,
    infoText = Sky200,
    infoBg = Sky500.copy(alpha = 0.12f),
    infoBorder = Sky500.copy(alpha = 0.35f),
    mapMarkerBorderHex = "#0F172A",
    polylineColorHex = "#38BDF8"
)

private val LightRoadTripPalette = RoadTripPalette(
    isDark = false,
    bg = Slate100,
    headerBg = White.copy(alpha = 0.96f),
    surface = White,
    surfaceTranslucent = White.copy(alpha = 0.96f),
    surfaceInput = Slate50,
    surfaceElevated = Slate200.copy(alpha = 0.65f),
    border = Slate200,
    borderStrong = Slate300,
    textPrimary = Slate900,
    textSecondary = Slate700,
    textMuted = Slate600,
    textFaint = Slate500,
    accent = Sky600,
    accentText = Sky700,
    accentSubtext = Sky700,
    accentContainer = Sky500.copy(alpha = 0.12f),
    accentBorder = Sky600,
    accentOnSolid = White,
    clearText = Emerald700,
    clearBg = Emerald500.copy(alpha = 0.12f),
    clearBorder = Emerald500.copy(alpha = 0.38f),
    clearDot = Emerald500,
    cautionText = Amber700,
    cautionBg = Amber500.copy(alpha = 0.14f),
    cautionBorder = Amber500.copy(alpha = 0.42f),
    cautionDot = Amber500,
    hazardText = Rose700,
    hazardBg = Rose500.copy(alpha = 0.12f),
    hazardBorder = Rose500.copy(alpha = 0.38f),
    hazardDot = Rose500,
    infoText = Sky700,
    infoBg = Sky50,
    infoBorder = Sky500.copy(alpha = 0.38f),
    mapMarkerBorderHex = "#FFFFFF",
    polylineColorHex = "#0284C7"
)

private val LocalRoadTripColors = staticCompositionLocalOf { DarkRoadTripPalette }

object RoadTripTheme {
    val colors: RoadTripPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalRoadTripColors.current
}

private val RoadTripDarkColorScheme = darkColorScheme(
    primary = Sky400,
    onPrimary = Slate950,
    primaryContainer = Sky500.copy(alpha = 0.16f),
    onPrimaryContainer = Sky200,
    secondary = Indigo500,
    onSecondary = White,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate200,
    tertiary = Emerald400,
    onTertiary = Slate950,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    outline = Slate700,
    outlineVariant = Slate800,
    error = Rose500,
    onError = White,
    errorContainer = Rose500.copy(alpha = 0.12f),
    onErrorContainer = Rose200
)

private val RoadTripLightColorScheme = lightColorScheme(
    primary = Sky600,
    onPrimary = White,
    primaryContainer = Sky500.copy(alpha = 0.12f),
    onPrimaryContainer = Sky700,
    secondary = Indigo600,
    onSecondary = White,
    secondaryContainer = Slate200,
    onSecondaryContainer = Slate900,
    tertiary = Emerald700,
    onTertiary = White,
    background = Slate100,
    onBackground = Slate900,
    surface = White,
    onSurface = Slate900,
    surfaceVariant = Slate200,
    onSurfaceVariant = Slate600,
    outline = Slate300,
    outlineVariant = Slate200,
    error = Rose700,
    onError = White,
    errorContainer = Rose500.copy(alpha = 0.12f),
    onErrorContainer = Rose700
)

@Composable
fun RoadTripWeatherTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) RoadTripDarkColorScheme else RoadTripLightColorScheme
    val palette = if (isDark) DarkRoadTripPalette else LightRoadTripPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalRoadTripColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RoadTripTypography,
            shapes = RoadTripShapes,
            content = content
        )
    }
}
