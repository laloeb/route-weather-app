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
    bg = Carbon950,
    headerBg = Carbon950.copy(alpha = 0.96f),
    surface = Carbon900,
    surfaceTranslucent = Carbon900.copy(alpha = 0.94f),
    surfaceInput = Carbon925,
    surfaceElevated = Carbon800,
    border = Carbon750,
    borderStrong = Carbon650,
    textPrimary = Ivory50,
    textSecondary = Stone200,
    textMuted = Stone300,
    textFaint = Stone400,
    accent = Ivory200,
    accentText = Ivory100,
    accentSubtext = Ivory50,
    accentContainer = Ivory200.copy(alpha = 0.14f),
    accentBorder = Ivory200,
    accentOnSolid = Carbon950,
    clearText = Emerald400,
    clearBg = Emerald500.copy(alpha = 0.16f),
    clearBorder = Emerald500.copy(alpha = 0.48f),
    clearDot = Emerald400,
    cautionText = Amber300,
    cautionBg = Amber500.copy(alpha = 0.16f),
    cautionBorder = Amber500.copy(alpha = 0.48f),
    cautionDot = Amber400,
    hazardText = Rose400,
    hazardBg = Rose500.copy(alpha = 0.16f),
    hazardBorder = Rose500.copy(alpha = 0.48f),
    hazardDot = Rose500,
    infoText = Ivory100,
    infoBg = Ivory200.copy(alpha = 0.11f),
    infoBorder = Ivory200.copy(alpha = 0.34f),
    mapMarkerBorderHex = "#1C1E20",
    polylineColorHex = "#1F2429"
)

private val LightRoadTripPalette = RoadTripPalette(
    isDark = false,
    bg = Stone100,
    headerBg = White.copy(alpha = 0.96f),
    surface = White,
    surfaceTranslucent = White.copy(alpha = 0.97f),
    surfaceInput = Stone50,
    surfaceElevated = Stone150,
    border = Stone200,
    borderStrong = Stone350,
    textPrimary = Carbon950,
    textSecondary = Carbon800,
    textMuted = Stone600,
    textFaint = Stone500,
    accent = Carbon900,
    accentText = Carbon850,
    accentSubtext = Carbon950,
    accentContainer = Carbon900.copy(alpha = 0.09f),
    accentBorder = Carbon900,
    accentOnSolid = Ivory50,
    clearText = Emerald700,
    clearBg = Emerald500.copy(alpha = 0.12f),
    clearBorder = Emerald500.copy(alpha = 0.42f),
    clearDot = Emerald500,
    cautionText = Amber700,
    cautionBg = Amber500.copy(alpha = 0.14f),
    cautionBorder = Amber500.copy(alpha = 0.45f),
    cautionDot = Amber500,
    hazardText = Rose700,
    hazardBg = Rose500.copy(alpha = 0.12f),
    hazardBorder = Rose500.copy(alpha = 0.42f),
    hazardDot = Rose500,
    infoText = Carbon850,
    infoBg = Stone150.copy(alpha = 0.78f),
    infoBorder = Stone350,
    mapMarkerBorderHex = "#FFFFFF",
    polylineColorHex = "#1C1E20"
)

private val LocalRoadTripColors = staticCompositionLocalOf { DarkRoadTripPalette }

object RoadTripTheme {
    val colors: RoadTripPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalRoadTripColors.current
}

private val RoadTripDarkColorScheme = darkColorScheme(
    primary = Ivory200,
    onPrimary = Carbon950,
    primaryContainer = Ivory200.copy(alpha = 0.14f),
    onPrimaryContainer = Ivory50,
    secondary = Stone300,
    onSecondary = Carbon950,
    secondaryContainer = Carbon800,
    onSecondaryContainer = Stone200,
    tertiary = Emerald400,
    onTertiary = Carbon950,
    background = Carbon950,
    onBackground = Ivory50,
    surface = Carbon900,
    onSurface = Ivory50,
    surfaceVariant = Carbon800,
    onSurfaceVariant = Stone300,
    outline = Carbon650,
    outlineVariant = Carbon750,
    error = Rose500,
    onError = White,
    errorContainer = Rose500.copy(alpha = 0.16f),
    onErrorContainer = Rose200
)

private val RoadTripLightColorScheme = lightColorScheme(
    primary = Carbon900,
    onPrimary = Ivory50,
    primaryContainer = Carbon900.copy(alpha = 0.09f),
    onPrimaryContainer = Carbon950,
    secondary = Stone600,
    onSecondary = White,
    secondaryContainer = Stone150,
    onSecondaryContainer = Carbon950,
    tertiary = Emerald700,
    onTertiary = White,
    background = Stone100,
    onBackground = Carbon950,
    surface = White,
    onSurface = Carbon950,
    surfaceVariant = Stone150,
    onSurfaceVariant = Stone600,
    outline = Stone350,
    outlineVariant = Stone200,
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
