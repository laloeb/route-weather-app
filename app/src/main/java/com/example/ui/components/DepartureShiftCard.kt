package com.example.ui.components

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.RouteMath
import com.example.domain.TimeFormat
import com.example.ui.theme.RoadTripTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepartureShiftCard(
    shiftMinutes: Int,
    effectiveStartMs: Long,
    timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR,
    onShiftChanged: (Int) -> Unit,
    onAddDelay: (Int) -> Unit,
    onResetShift: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors

    Surface(
        color = colors.surfaceTranslucent,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.shift_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.shift_badge_offline),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.clearText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.clearBg)
                            .border(1.dp, colors.clearBorder, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.shift_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            // Effective Departure readout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceInput)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.shift_effective_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                Text(
                    text = RouteMath.formatDayTime(effectiveStartMs, timeFormat),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.accent,
                    modifier = Modifier.testTag("effective_departure_label")
                )
            }

            // Slider header & control (-3h to +24h, step 15m)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.shift_min_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    Text(
                        text = RouteMath.formatShiftBadge(shiftMinutes),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("slider_shift_badge")
                    )
                    Text(
                        text = stringResource(R.string.shift_max_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }

                Slider(
                    value = shiftMinutes.toFloat(),
                    onValueChange = { onShiftChanged(it.roundToInt()) },
                    valueRange = -180f..1440f,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.surfaceElevated,
                        activeTickColor = colors.accent,
                        inactiveTickColor = colors.borderStrong
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("departure_shift_slider")
                )
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

            // Mid-Trip Stoppage / Delay buttons
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = stringResource(R.string.delay_section_title),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.delay_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DelayActionButton("+15m", "delay_15_button", Modifier.weight(1f)) { onAddDelay(15) }
                    DelayActionButton("+30m", "delay_30_button", Modifier.weight(1f)) { onAddDelay(30) }
                    DelayActionButton("+45m", "delay_45_button", Modifier.weight(1f)) { onAddDelay(45) }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceInput)
                            .border(1.dp, colors.borderStrong, RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetShift)
                            .padding(vertical = 10.dp)
                            .testTag("reset_delay_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_reset),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DelayActionButton(
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = RoadTripTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderStrong, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accentText
        )
    }
}
