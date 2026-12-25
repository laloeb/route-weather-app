package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
    onPaceSelected: (PaceProfileType) -> Unit,
    onCustomFreqChanged: (String) -> Unit,
    onCustomStopChanged: (String) -> Unit,
    onCustomMealChanged: (String) -> Unit,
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

            // 2. Pit-Stop Pace Profile
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.section_pace_profile),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.textSecondary
                    )
                    Text(
                        text = state.paceProfile.hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Row 1: Nonstop & Solo / Fast
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaceProfileButton(
                        profile = PaceProfileType.NONSTOP,
                        selected = state.paceProfile == PaceProfileType.NONSTOP,
                        onClick = {
                            onDismissAutocomplete()
                            onPaceSelected(PaceProfileType.NONSTOP)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PaceProfileButton(
                        profile = PaceProfileType.SOLO,
                        selected = state.paceProfile == PaceProfileType.SOLO,
                        onClick = {
                            onDismissAutocomplete()
                            onPaceSelected(PaceProfileType.SOLO)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: Standard & Kids / Pets
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaceProfileButton(
                        profile = PaceProfileType.STANDARD,
                        selected = state.paceProfile == PaceProfileType.STANDARD,
                        onClick = {
                            onDismissAutocomplete()
                            onPaceSelected(PaceProfileType.STANDARD)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PaceProfileButton(
                        profile = PaceProfileType.FAMILY,
                        selected = state.paceProfile == PaceProfileType.FAMILY,
                        onClick = {
                            onDismissAutocomplete()
                            onPaceSelected(PaceProfileType.FAMILY)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: Custom Pace (full width)
                PaceProfileButton(
                    profile = PaceProfileType.CUSTOM,
                    selected = state.paceProfile == PaceProfileType.CUSTOM,
                    onClick = {
                        onDismissAutocomplete()
                        onPaceSelected(PaceProfileType.CUSTOM)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Custom Pace numeric inputs
                AnimatedVisibility(visible = state.paceProfile == PaceProfileType.CUSTOM) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceInput)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        CustomPaceField(
                            label = stringResource(R.string.label_custom_every_hrs),
                            value = state.customFreqHrsText,
                            onValueChange = onCustomFreqChanged,
                            keyboardType = KeyboardType.Decimal,
                            tag = "custom_freq_input",
                            modifier = Modifier.weight(1f)
                        )
                        CustomPaceField(
                            label = stringResource(R.string.label_custom_stop_min),
                            value = state.customStopMinText,
                            onValueChange = onCustomStopChanged,
                            keyboardType = KeyboardType.Number,
                            tag = "custom_stop_input",
                            modifier = Modifier.weight(1f)
                        )
                        CustomPaceField(
                            label = stringResource(R.string.label_custom_meal_min),
                            value = state.customMealMinText,
                            onValueChange = onCustomMealChanged,
                            keyboardType = KeyboardType.Number,
                            tag = "custom_meal_input",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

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
private fun PaceProfileButton(
    profile: PaceProfileType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    val bgColor = if (selected) colors.accentContainer else colors.surfaceInput
    val borderColor = if (selected) colors.accentBorder else colors.borderStrong
    val titleColor = if (selected) colors.accentSubtext else colors.textPrimary
    val subColor = if (selected) colors.accentText else colors.textMuted

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("pace_${profile.name.lowercase()}")
    ) {
        Text(
            text = "${profile.emoji} ${profile.displayTitle}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = profile.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CustomPaceField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    tag: String,
    modifier: Modifier = Modifier
) {
    val colors = RoadTripTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.accentBorder,
                unfocusedBorderColor = colors.borderStrong,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
        )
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
