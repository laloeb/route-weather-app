package com.example.ui.components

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
import com.example.ui.theme.Sky400
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.theme.White
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartureDateTimeDialog(
    initialEpochMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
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
        is24Hour = false
    )

    if (step == 0) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            colors = DatePickerDefaults.colors(containerColor = Slate900),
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
                    Text(stringResource(R.string.action_next), color = Sky400)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = Slate400)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                title = {
                    Text(
                        text = stringResource(R.string.dialog_pick_date_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = Slate200,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                colors = DatePickerDefaults.colors(
                    containerColor = Slate900,
                    titleContentColor = White,
                    headlineContentColor = White,
                    weekdayContentColor = Slate400,
                    subheadContentColor = Slate200,
                    yearContentColor = Slate200,
                    currentYearContentColor = Sky400,
                    selectedYearContentColor = Slate950,
                    selectedYearContainerColor = Sky400,
                    dayContentColor = Slate200,
                    selectedDayContentColor = Slate950,
                    selectedDayContainerColor = Sky400,
                    todayContentColor = Sky400,
                    todayDateBorderColor = Sky400
                )
            )
        }
    } else {
        Dialog(onDismissRequest = onDismiss) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Slate900)
                    .border(1.dp, Slate700, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_pick_time_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = White,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Slate950,
                        selectorColor = Sky400,
                        containerColor = Slate900,
                        periodSelectorBorderColor = Slate700,
                        periodSelectorSelectedContainerColor = Sky400.copy(alpha = 0.2f),
                        periodSelectorSelectedContentColor = Sky400,
                        periodSelectorUnselectedContentColor = Slate400,
                        timeSelectorSelectedContainerColor = Sky400.copy(alpha = 0.2f),
                        timeSelectorUnselectedContainerColor = Slate800,
                        timeSelectorSelectedContentColor = Sky400,
                        timeSelectorUnselectedContentColor = Slate200,
                        clockDialSelectedContentColor = Slate950,
                        clockDialUnselectedContentColor = Slate200
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = Slate400)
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
                        Text(stringResource(R.string.action_apply), color = Sky400)
                    }
                }
            }
        }
    }
}
