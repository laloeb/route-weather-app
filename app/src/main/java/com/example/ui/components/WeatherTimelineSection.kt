package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.EvaluatedCheckpoint
import com.example.domain.RiskThresholds
import com.example.domain.RouteMath
import com.example.domain.TimeFormat
import com.example.domain.UnitSystem
import com.example.domain.WeatherRisk
import com.example.ui.theme.RoadTripTheme

@Composable
fun TimelineHeaderCard(modifier: Modifier = Modifier) {
    val colors = RoadTripTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.timeline_title),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.timeline_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
    }
}

@Composable
fun PitStopBadgeRow(
    addedStopMinutes: Int,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.infoBg)
            .border(1.dp, colors.infoBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(text = "⛽", fontSize = 16.sp)
        Column {
            Text(
                text = "Estimated Pit Stop (+$addedStopMinutes min)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.infoText
            )
            Text(
                text = "factored into downstream ETAs & weather",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.accentText.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun CheckpointTimelineCard(
    checkpoint: EvaluatedCheckpoint,
    totalCount: Int,
    originName: String,
    destName: String,
    isSelected: Boolean,
    unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR,
    thresholds: RiskThresholds = RiskThresholds(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    val weather = checkpoint.weather
    val risk = weather?.wmo?.risk ?: WeatherRisk.CLEAR
    val (riskText, riskBg, riskBorder) = when (risk) {
        WeatherRisk.HAZARD -> Triple(colors.hazardText, colors.hazardBg, colors.hazardBorder)
        WeatherRisk.CAUTION -> Triple(colors.cautionText, colors.cautionBg, colors.cautionBorder)
        WeatherRisk.CLEAR -> Triple(colors.clearText, colors.clearBg, colors.clearBorder)
    }

    val milestone = RouteMath.formatMilestone(checkpoint.distanceMiles, unitSystem)
    val isEndpoint = checkpoint.index == 0 || checkpoint.index == totalCount - 1
    val hasTownName = !isEndpoint && checkpoint.placeName.isNotBlank()
    val title = when (checkpoint.index) {
        0 -> "Start · $originName"
        totalCount - 1 -> "Destination · $destName"
        else -> checkpoint.placeName.ifBlank { milestone }
    }

    val cardBg = if (isSelected) colors.surfaceElevated else colors.surface
    val cardBorder = if (isSelected) colors.accentBorder else colors.border
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(borderWidth, cardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("checkpoint_card_${checkpoint.index}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(riskBg)
                        .border(1.dp, riskBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = weather?.wmo?.emoji ?: "🌤️",
                        fontSize = 22.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = risk.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = riskText,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(riskBg)
                                .border(1.dp, riskBorder, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val etaLine = if (hasTownName) {
                        "$milestone • ETA ${RouteMath.formatDayTime(checkpoint.etaMs, timeFormat)} • ${weather?.wmo?.label ?: "Forecast unavailable"}"
                    } else {
                        "ETA ${RouteMath.formatDayTime(checkpoint.etaMs, timeFormat)} • ${weather?.wmo?.label ?: "Forecast unavailable"}"
                    }
                    Text(
                        text = etaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (weather != null) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 56.dp, end = 4.dp)
                ) {
                    WeatherMetricColumn(
                        label = stringResource(R.string.metric_temp),
                        value = RouteMath.formatTemp(weather.tempF, unitSystem),
                        valueColor = colors.textPrimary,
                        bold = true
                    )
                    WeatherMetricColumn(
                        label = stringResource(R.string.metric_precip),
                        value = "${weather.precipProb}% (${RouteMath.formatPrecipInch(weather.precipInch, unitSystem)})",
                        valueColor = colors.textSecondary
                    )
                    WeatherMetricColumn(
                        label = stringResource(R.string.metric_gusts),
                        value = RouteMath.formatWindSpeed(weather.gustsMph, unitSystem),
                        valueColor = when {
                            weather.gustsMph >= thresholds.hazardGustMph -> colors.hazardText
                            weather.gustsMph >= thresholds.cautionGustMph -> colors.cautionText
                            else -> colors.textSecondary
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    val colors = RoadTripTheme.colors
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.4.sp
            ),
            color = colors.textFaint
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = valueColor
        )
    }
}
