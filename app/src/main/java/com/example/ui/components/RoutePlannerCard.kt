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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AutocompleteField
import com.example.domain.PaceProfileType
import com.example.domain.PlaceSuggestion
import com.example.domain.RouteMath
import com.example.domain.SampleRoute
import com.example.ui.RoadTripUiState
import com.example.ui.theme.Indigo500
import com.example.ui.theme.RoadTripTheme
import com.example.ui.theme.Sky500
import com.example.ui.theme.White

@Composable
fun RoutePlannerCard(
    state: RoadTripUiState,
    onOriginChanged: (String) -> Unit,
    onDestChanged: (String) -> Unit,
    onSuggestionSelected: (AutocompleteField, PlaceSuggestion) -> Unit,
    onDismissAutocomplete: () -> Unit,
    onSwapClick: () -> Unit,
    onGpsClick: () -> Unit,
    onSampleClick: (SampleRoute) -> Unit,
    onDepartureClick: () -> Unit,
    onChangePaceClick: () -> Unit,
    onPlanTripClick: () -> Unit,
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
            // Section header + sample route buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.section_plan_route),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SampleRouteChip(
                        text = stringResource(R.string.sample_chicago),
                        tag = "sample_chicago_button",
                        onClick = { onSampleClick(SampleRoute.CHICAGO_MPLS) }
                    )
                    SampleRouteChip(
                        text = stringResource(R.string.sample_denver),
                        tag = "sample_denver_button",
                        onClick = { onSampleClick(SampleRoute.DENVER_SLC) }
                    )
                }
            }

            // Origin & Destination Inputs with centered swap button
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.label_starting_point),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = {
                                onDismissAutocomplete()
                                onGpsClick()
                            })
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("use_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = stringResource(R.string.action_use_gps),
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_use_gps),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }

                OutlinedTextField(
                    value = state.originInput,
                    onValueChange = onOriginChanged,
                    placeholder = {
                        Text(
                            stringResource(R.string.hint_origin),
                            color = colors.textFaint,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    trailingIcon = if (
                        state.isSearchingSuggestions &&
                        state.activeAutocompleteField == AutocompleteField.ORIGIN
                    ) {
                        {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { onDismissAutocomplete() }),
                    colors = themedInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("origin_input")
                )

                AutocompleteDropdown(
                    visible = state.activeAutocompleteField == AutocompleteField.ORIGIN,
                    suggestions = state.originSuggestions,
                    tagPrefix = "origin",
                    onSelect = { suggestion ->
                        onSuggestionSelected(AutocompleteField.ORIGIN, suggestion)
                    }
                )

                // Swap button (48dp touch target around 34dp visual circle)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = onSwapClick,
                        modifier = Modifier.testTag("swap_endpoints_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.borderStrong, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.cd_swap_endpoints),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.label_destination),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = state.destInput,
                    onValueChange = onDestChanged,
                    placeholder = {
                        Text(
                            stringResource(R.string.hint_dest),
                            color = colors.textFaint,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    trailingIcon = if (
                        state.isSearchingSuggestions &&
                        state.activeAutocompleteField == AutocompleteField.DESTINATION
                    ) {
                        {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onDismissAutocomplete()
                            onPlanTripClick()
                        }
                    ),
                    colors = themedInputColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("destination_input")
                )

                AutocompleteDropdown(
                    visible = state.activeAutocompleteField == AutocompleteField.DESTINATION,
                    suggestions = state.destSuggestions,
                    tagPrefix = "dest",
                    onSelect = { suggestion ->
                        onSuggestionSelected(AutocompleteField.DESTINATION, suggestion)
                    }
                )
            }

            // Planned Departure Date/Time trigger
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.label_planned_departure),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceInput)
                        .border(1.dp, colors.borderStrong.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                        .clickable(onClick = {
                            onDismissAutocomplete()
                            onDepartureClick()
                        })
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("departure_picker_button")
                ) {
                    Text(
                        text = RouteMath.formatDayTime(state.departureEpochMs, state.settings.timeFormat),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary
                    )
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = stringResource(R.string.cd_pick_departure),
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.8f))

            // Compact Active Pit-Stop Pace summary row (edit in Settings)
            ActivePaceSummaryRow(
                profile = state.settings.defaultPaceProfile,
                customFreqHrs = state.settings.defaultCustomFreqHrs,
                customStopMin = state.settings.defaultCustomStopMin,
                customMealMin = state.settings.defaultCustomMealMin,
                onClick = {
                    onDismissAutocomplete()
                    onChangePaceClick()
                }
            )

            // Primary Action CTA button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = if (state.isLoading) {
                                listOf(Sky500.copy(alpha = 0.6f), Indigo500.copy(alpha = 0.6f))
                            } else {
                                listOf(Sky500, Indigo500)
                            }
                        )
                    )
                    .clickable(enabled = !state.isLoading, onClick = onPlanTripClick)
                    .testTag("plan_trip_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            color = White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = if (state.isLoading) state.loadingMessage else stringResource(R.string.action_get_forecast),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = White
                    )
                }
            }
        }
    }
}

@Composable
private fun SampleRouteChip(
    text: String,
    tag: String,
    onClick: () -> Unit
) {
    val colors = RoadTripTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderStrong.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.accentText
        )
    }
}

@Composable
private fun ActivePaceSummaryRow(
    profile: PaceProfileType,
    customFreqHrs: String,
    customStopMin: String,
    customMealMin: String,
    onClick: () -> Unit
) {
    val colors = RoadTripTheme.colors
    val paceCadence = if (profile == PaceProfileType.CUSTOM) {
        formatCustomPaceHint(customFreqHrs, customStopMin, customMealMin)
    } else {
        profile.hint
    }
    val cdChangePace = stringResource(R.string.cd_change_pace)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceInput)
            .border(1.dp, colors.borderStrong.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$cdChangePace. ${profile.displayTitle}, $paceCadence" }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("active_pace_summary_row")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = stringResource(R.string.label_pit_stop_pace),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = colors.textMuted
            )
            Text(
                text = "${profile.emoji} ${profile.displayTitle} · $paceCadence",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.action_change),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun formatCustomPaceHint(
    freqHrsText: String,
    stopMinText: String,
    mealMinText: String
): String {
    val freq = (freqHrsText.toDoubleOrNull() ?: 2.5).coerceAtLeast(0.5)
    val stopMin = (stopMinText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val mealMin = (mealMinText.toIntOrNull() ?: 0).coerceAtLeast(0)
    val freqLabel = if (freq % 1.0 == 0.0) freq.toInt().toString() else freq.toString()
    return when {
        stopMin > 0 && mealMin > 0 -> "${stopMin}m / ${freqLabel}h + ${mealMin}m meal"
        stopMin > 0 -> "${stopMin}m / ${freqLabel}h"
        mealMin > 0 -> "${mealMin}m meal"
        else -> "0 min stops"
    }
}

@Composable
private fun themedInputColors() = RoadTripTheme.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceInput,
        unfocusedContainerColor = colors.surfaceInput,
        focusedBorderColor = colors.accentBorder,
        unfocusedBorderColor = colors.borderStrong.copy(alpha = 0.9f),
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accent
    )
}
