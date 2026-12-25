package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.RouteEvaluation
import com.example.domain.RouteMath
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.ui.theme.RoadTripTheme
import kotlin.math.roundToInt

@Composable
fun SummaryMetricsGrid(
    totalDistanceMeters: Double,
    totalDriveSeconds: Double,
    evaluation: RouteEvaluation,
    isWideScreen: Boolean,
    unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    val driveMins = (totalDriveSeconds / 60.0).roundToInt()
    val stopMins = evaluation.totalStopMin
    val totalMins = driveMins + stopMins

    val distanceText = RouteMath.formatDistance(totalDistanceMeters, unitSystem)
    val driveText = RouteMath.formatDuration(driveMins)
    val stopText = if (stopMins > 0) "+${RouteMath.formatDuration(stopMins)}" else "0m"
    val totalText = RouteMath.formatDuration(totalMins)
    val arrivalText = RouteMath.formatTimeShort(evaluation.arrivalMs, timeFormat)

    val (riskLabel, riskValueColor, riskBg, riskBorder) = when {
        evaluation.hazardCount > 0 -> RiskCardStyle(
            "High (${evaluation.hazardCount}⚠)",
            colors.hazardText,
            colors.hazardBg,
            colors.hazardBorder
        )
        evaluation.cautionCount > 0 -> RiskCardStyle(
            "Moderate (${evaluation.cautionCount})",
            colors.cautionText,
            colors.cautionBg,
            colors.cautionBorder
        )
        else -> RiskCardStyle(
            "Low (Clear)",
            colors.clearText,
            colors.clearBg,
            colors.clearBorder
        )
    }

    val cards = listOf(
        MetricCardData(stringResource(R.string.stat_distance), distanceText, colors.textPrimary, colors.surface, colors.border),
        MetricCardData(stringResource(R.string.stat_driving_time), driveText, colors.textPrimary, colors.surface, colors.border),
        MetricCardData(stringResource(R.string.stat_pit_stops), stopText, colors.accent, colors.surface, colors.border),
        MetricCardData(stringResource(R.string.stat_total_trip), totalText, colors.textPrimary, colors.surface, colors.border),
        MetricCardData(stringResource(R.string.stat_arrival), arrivalText, colors.textPrimary, colors.surface, colors.border),
        MetricCardData(
            stringResource(R.string.stat_weather_risk),
            riskLabel,
            riskValueColor,
            riskBg,
            riskBorder
        )
    )

    val columns = if (isWideScreen) 3 else 2
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        cards.chunked(columns).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { item ->
                    StatCard(data = item, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private data class RiskCardStyle(
    val label: String,
    val textColor: Color,
    val bgColor: Color,
    val borderColor: Color
)

private data class MetricCardData(
    val title: String,
    val value: String,
    val valueColor: Color,
    val bgColor: Color,
    val borderColor: Color
)

@Composable
private fun StatCard(
    data: MetricCardData,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(data.bgColor)
            .border(1.dp, data.borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(
            text = data.title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.6.sp
            ),
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = data.value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            ),
            color = data.valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
