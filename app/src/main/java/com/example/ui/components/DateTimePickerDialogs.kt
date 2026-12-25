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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.TimeFormat
import com.example.ui.theme.RoadTripTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartureDateTimeDialog(
    initialEpochMs: Long,
    timeFormat: TimeFormat = TimeFormat.TWELVE_HOUR,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val colors = RoadTripTheme.colors
    val zone = remember { ZoneId.systemDefault() }
    val initialZoned = remember(initialEpochMs) {
        Instant.ofEpochMilli(initialEpochMs).atZone(zone)
    }

    var step by remember { mutableStateOf(0) } // 0 = date, 1 = time
    var pickedDate by remember { mutableStateOf<LocalDate>(initialZoned.toLocalDate()) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialZoned.toLocalDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    )
    val timePickerState = rememberTimePickerState(
        initialHour = initialZoned.hour,
        initialMinute = initialZoned.minute,
        is24Hour = timeFormat == TimeFormat.TWENTY_FOUR_HOUR
    )

    if (step == 0) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            colors = DatePickerDefaults.colors(containerColor = colors.surface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            pickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        step = 1
                    }
                ) {
                    Text(stringResource(R.string.action_next), color = colors.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textMuted)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = stringResource(R.string.dialog_pick_date_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                colors = DatePickerDefaults.colors(
                    containerColor = colors.surface,
                    titleContentColor = colors.textPrimary,
                    headlineContentColor = colors.textPrimary,
                    weekdayContentColor = colors.textMuted,
                    subheadContentColor = colors.textSecondary,
                    yearContentColor = colors.textSecondary,
                    currentYearContentColor = colors.accent,
                    selectedYearContentColor = colors.accentOnSolid,
                    selectedYearContainerColor = colors.accent,
                    dayContentColor = colors.textSecondary,
                    selectedDayContentColor = colors.accentOnSolid,
                    selectedDayContainerColor = colors.accent,
                    todayContentColor = colors.accent,
                    todayDateBorderColor = colors.accent
                )
            )
        }
    } else {
        Dialog(onDismissRequest = onDismiss) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_pick_time_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surfaceInput,
                        selectorColor = colors.accent,
                        containerColor = colors.surface,
                        periodSelectorBorderColor = colors.borderStrong,
                        periodSelectorSelectedContainerColor = colors.accentContainer,
                        periodSelectorSelectedContentColor = colors.accent,
                        periodSelectorUnselectedContentColor = colors.textMuted,
                        timeSelectorSelectedContainerColor = colors.accentContainer,
                        timeSelectorUnselectedContainerColor = colors.surfaceElevated,
                        timeSelectorSelectedContentColor = colors.accent,
                        timeSelectorUnselectedContentColor = colors.textSecondary,
                        clockDialSelectedContentColor = colors.accentOnSolid,
                        clockDialUnselectedContentColor = colors.textSecondary
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = colors.textMuted)
                    }
                    TextButton(
                        onClick = {
                            val combined = pickedDate
                                .atTime(LocalTime.of(timePickerState.hour, timePickerState.minute))
                                .atZone(zone)
                                .toInstant()
                                .toEpochMilli()
                            onConfirm(combined)
                        }
                    ) {
                        Text(stringResource(R.string.action_apply), color = colors.accent)
                    }
                }
            }
        }
    }
}
