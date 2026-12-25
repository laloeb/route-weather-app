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
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Sky400
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.White
import kotlin.math.roundToInt

@Composable
fun SummaryMetricsGrid(
    totalDistanceMeters: Double,
    totalDriveSeconds: Double,
    evaluation: RouteEvaluation,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val driveMins = (totalDriveSeconds / 60.0).roundToInt()
    val stopMins = evaluation.totalStopMin
    val totalMins = driveMins + stopMins

    val distanceText = RouteMath.formatMiles(totalDistanceMeters)
    val driveText = RouteMath.formatDuration(driveMins)
    val stopText = if (stopMins > 0) "+${RouteMath.formatDuration(stopMins)}" else "0m"
    val totalText = RouteMath.formatDuration(totalMins)
    val arrivalText = RouteMath.formatTimeShort(evaluation.arrivalMs)

    val (riskLabel, riskValueColor, riskBg, riskBorder) = when {
        evaluation.hazardCount > 0 -> RiskCardStyle(
            "High (${evaluation.hazardCount}⚠)",
            Rose400,
            Rose500.copy(alpha = 0.12f),
            Rose500.copy(alpha = 0.35f)
        )
        evaluation.cautionCount > 0 -> RiskCardStyle(
            "Moderate (${evaluation.cautionCount})",
            Amber300,
            Amber500.copy(alpha = 0.12f),
            Amber500.copy(alpha = 0.35f)
        )
        else -> RiskCardStyle(
            "Low (Clear)",
            Emerald400,
            Emerald500.copy(alpha = 0.12f),
            Emerald500.copy(alpha = 0.35f)
        )
    }

    val cards = listOf(
        MetricCardData(stringResource(R.string.stat_distance), distanceText, White),
        MetricCardData(stringResource(R.string.stat_driving_time), driveText, White),
        MetricCardData(stringResource(R.string.stat_pit_stops), stopText, Sky400),
        MetricCardData(stringResource(R.string.stat_total_trip), totalText, White),
        MetricCardData(stringResource(R.string.stat_arrival), arrivalText, White),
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
    val bgColor: Color = Slate900.copy(alpha = 0.9f),
    val borderColor: Color = Slate800
)

@Composable
private fun StatCard(
    data: MetricCardData,
    modifier: Modifier = Modifier
) {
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
            color = Slate400,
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
