package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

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

@Composable
fun RoadTripWeatherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoadTripDarkColorScheme,
        typography = RoadTripTypography,
        shapes = RoadTripShapes,
        content = content
    )
}
