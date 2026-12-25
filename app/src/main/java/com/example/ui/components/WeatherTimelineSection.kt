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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.domain.RouteMath
import com.example.domain.WeatherRisk
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber500
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Sky200
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky500
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.White
import kotlin.math.roundToInt

@Composable
fun TimelineHeaderCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.timeline_title),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Slate300
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.timeline_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400
        )
    }
}

@Composable
fun PitStopBadgeRow(
    addedStopMinutes: Int,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Sky500.copy(alpha = 0.12f))
            .border(1.dp, Sky500.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(text = "⛽", fontSize = 16.sp)
        Column {
            Text(
                text = "Estimated Pit Stop (+$addedStopMinutes min)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Sky200
            )
            Text(
                text = "factored into downstream ETAs & weather",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Sky300.copy(alpha = 0.75f)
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weather = checkpoint.weather
    val risk = weather?.wmo?.risk ?: WeatherRisk.CLEAR
    val (riskText, riskBg, riskBorder) = when (risk) {
        WeatherRisk.HAZARD -> Triple(Rose400, Rose500.copy(alpha = 0.15f), Rose500.copy(alpha = 0.42f))
        WeatherRisk.CAUTION -> Triple(Amber300, Amber500.copy(alpha = 0.15f), Amber500.copy(alpha = 0.42f))
        WeatherRisk.CLEAR -> Triple(Emerald400, Emerald500.copy(alpha = 0.15f), Emerald500.copy(alpha = 0.42f))
    }

    val title = when (checkpoint.index) {
        0 -> "Start · $originName"
        totalCount - 1 -> "Destination · $destName"
        else -> "Mile ${checkpoint.distanceMiles.roundToInt()}"
    }

    val cardBg = if (isSelected) Slate800.copy(alpha = 0.85f) else Slate950.copy(alpha = 0.75f)
    val cardBorder = if (isSelected) Sky500 else Slate800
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
                            color = White,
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
                    Text(
                        text = "ETA ${RouteMath.formatDayTime(checkpoint.etaMs)} • ${weather?.wmo?.label ?: "Forecast unavailable"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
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
                        value = "${weather.tempF}°F",
                        valueColor = White,
                        bold = true
                    )
                    WeatherMetricColumn(
                        label = stringResource(R.string.metric_precip),
                        value = "${weather.precipProb}% (${RouteMath.formatPrecipInch(weather.precipInch)})",
                        valueColor = Slate200
                    )
                    WeatherMetricColumn(
                        label = stringResource(R.string.metric_gusts),
                        value = "${weather.gustsMph} mph",
                        valueColor = when {
                            weather.gustsMph >= 35 -> Rose400
                            weather.gustsMph >= 25 -> Amber300
                            else -> Slate200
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
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.4.sp
            ),
            color = Slate500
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
