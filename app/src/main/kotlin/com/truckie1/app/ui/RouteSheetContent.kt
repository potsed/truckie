@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.truckie1.app.ui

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.TruckieApp
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.NoOpAddressAutocomplete
import com.truckie1.app.trips.warmOnAddressFocus
import com.truckie1.trips.DefaultRouteName
import com.truckie1.trips.Route
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Route sheet presentation modules (ATNA-90 / P1-5).
 * Extracted from MapHomeScreen so the layout host stays thin.
 *
 * Pack download progress lives on the floating [DataPackDownloadPill], not here
 * (ATNA-169 / features/pack_download_badge.feature).
 *
 * Gherkin: features/map_home_orchestration.feature, features/route_sheet_polish.feature,
 * features/route_date_picker.feature
 */

@Composable
internal fun RouteSheetBody(
    route: Route?,
    sheetValue: RouteSheetValue,
    onCreateRoute: (CreateRouteInput) -> Unit,
    onAddStop: (addressLabel: String, kind: StopKind, suggestion: AddressSuggestion?) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateRoute: () -> Unit = {},
    autocomplete: AddressAutocomplete = NoOpAddressAutocomplete,
    requireVerifiedAddress: Boolean = false,
    requireStartEnd: Boolean = false,
    showNavigateAction: Boolean = false,
    /** ATNA-130: stop list view / delete when `ff_stop_crud` is on. */
    stopCrudEnabled: Boolean = false,
    onViewStop: (RouteStop) -> Unit = {},
    onDeleteStop: (RouteStop) -> Unit = {},
    /** ATNA-123: degraded stub notice; blank/null when live Valhalla is active. */
    routingGeometryNotice: String? = null,
    /** Existing routes on a calendar day for default name letter (A/B/C…). */
    existingRouteCountOnDate: (LocalDate) -> Int = { 0 },
) {
    Column(modifier = modifier.testTag("route_sheet_body")) {
        if (!routingGeometryNotice.isNullOrBlank()) {
            Text(
                text = routingGeometryNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag(com.truckie1.app.routing.ValhallaLiveCatalog.HOME_SHEET_ROUTING_STATUS_TAG),
            )
        }
        if (route == null && MapHomeCatalog.showsCreateRouteForm(sheetValue)) {
            CreateRouteForm(
                onCreateRoute = onCreateRoute,
                autocomplete = autocomplete,
                requireStartEnd = requireStartEnd,
                existingRouteCountOnDate = existingRouteCountOnDate,
            )
        } else if (route != null) {
            if (showNavigateAction && MapHomeCatalog.showsCreateRouteForm(sheetValue)) {
                NavigateRouteButton(
                    enabled = route.hasEndpoints,
                    onClick = onNavigateRoute,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (MapHomeCatalog.showsCreateRouteForm(sheetValue)) {
                if (route.hasEndpoints) {
                    RouteEndpointsSummary(route = route)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                AddFindStopsSection(
                    autocomplete = autocomplete,
                    onAddStop = onAddStop,
                    requireVerifiedAddress = requireVerifiedAddress,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (MapHomeCatalog.showsStopList(sheetValue)) {
                StopListSection(
                    stops = route.stops,
                    stopCrudEnabled = stopCrudEnabled,
                    onViewStop = onViewStop,
                    onDeleteStop = onDeleteStop,
                )
            }
        }
    }
}

@Composable
private fun NavigateRouteButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    if (LocalCabViewEnabled.current) {
        // CabView Active Route: amber high-visibility Navigate CTA (Stitch).
        CabViewPrimaryButton(
            text = stringResource(R.string.navigate_route),
            onClick = onClick,
            enabled = enabled,
            amber = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("navigate_route_button"),
        )
    } else {
        TruckiePrimaryButton(
            text = stringResource(R.string.navigate_route),
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("navigate_route_button"),
        )
    }
}

@Composable
private fun RouteEndpointsSummary(route: Route) {
    val start = route.start ?: return
    val end = route.end ?: return
    Text(
        text = if (route.isRoundTrip) {
            stringResource(R.string.route_round_trip)
        } else {
            "${start.addressLabel} → ${end.addressLabel}"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("route_endpoints_summary"),
    )
}

@Composable
private fun CreateRouteForm(
    onCreateRoute: (CreateRouteInput) -> Unit,
    autocomplete: AddressAutocomplete = NoOpAddressAutocomplete,
    requireStartEnd: Boolean = false,
    /** Routes already stored for a calendar day; drives A/B/C… letter in the default name. */
    existingRouteCountOnDate: (LocalDate) -> Int = { 0 },
) {
    var name by remember { mutableStateOf("") }
    var nameEditedByUser by remember { mutableStateOf(false) }
    var dateChoice by remember { mutableStateOf(RouteDateChoice.TODAY) }
    var customDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var startSuggestion by remember { mutableStateOf<AddressSuggestion?>(null) }
    var endSuggestion by remember { mutableStateOf<AddressSuggestion?>(null) }
    var roundTrip by remember { mutableStateOf(false) }
    var startQuery by remember { mutableStateOf("") }
    var endQuery by remember { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    val formatter = remember {
        DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
    }
    val resolvedDate = remember(dateChoice, today, customDate) {
        val chosen = RouteDatePickerCatalog.chosenOrNull(customDate)
        if (dateChoice == RouteDateChoice.CUSTOM && chosen != null) {
            DefaultRouteName.resolveDate(
                dateChoice = dateChoice,
                today = today,
                customDate = chosen,
            )
        } else if (dateChoice == RouteDateChoice.CUSTOM) {
            today
        } else {
            DefaultRouteName.resolveDate(
                dateChoice = dateChoice,
                today = today,
                customDate = null,
            )
        }
    }
    val existingCount = remember(resolvedDate) {
        existingRouteCountOnDate(resolvedDate).coerceAtLeast(0)
    }
    val defaultName = remember(resolvedDate, existingCount) {
        DefaultRouteName.format(date = resolvedDate, existingCountOnDate = existingCount)
    }
    LaunchedEffect(defaultName) {
        if (DefaultRouteName.shouldApplyDefault(nameEditedByUser)) {
            name = defaultName
        }
    }
    val sectionGap = RouteSheetPolishCatalog.sectionSpacingDp.dp
    val startSuggestions = AddressSuggestState.rememberSuggestions(
        query = startQuery,
        autocomplete = autocomplete,
        selected = startSuggestion,
    )
    val endSuggestions = AddressSuggestState.rememberSuggestions(
        query = endQuery,
        autocomplete = autocomplete,
        selected = endSuggestion,
    )
    val endpointsReady = !requireStartEnd || (
        startSuggestion?.isVerified == true &&
            (roundTrip || endSuggestion?.isVerified == true)
        )

    Text(
        text = stringResource(R.string.create_route_title),
        style = when {
            LocalCabViewEnabled.current -> MaterialTheme.typography.headlineMedium

            RouteSheetPolishCatalog.createRouteUsesHeadlineTitle ->
                MaterialTheme.typography.headlineSmall

            else -> MaterialTheme.typography.titleLarge
        },
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("create_route_title"),
    )
    Spacer(modifier = Modifier.height(sectionGap))
    Text(
        text = stringResource(
            if (LocalCabViewEnabled.current) {
                R.string.route_name_cabview
            } else {
                R.string.route_name_optional
            },
        ),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = name,
        onValueChange = {
            nameEditedByUser = true
            name = it
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("route_name_field"),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        placeholder = { Text(stringResource(R.string.route_name_hint)) },
        colors = highContrastFieldColors(),
    )
    if (requireStartEnd) {
        Spacer(modifier = Modifier.height(sectionGap))
        EndpointAddressField(
            label = stringResource(R.string.route_start_label),
            query = startQuery,
            onQueryChange = {
                startQuery = it
                startSuggestion = null
            },
            suggestions = startSuggestions,
            selected = startSuggestion,
            onSelect = {
                startSuggestion = it
                startQuery = it.label
                if (roundTrip) {
                    endSuggestion = it
                    endQuery = it.label
                }
            },
            onAddressFocus = { autocomplete.warmOnAddressFocus() },
            placeholder = stringResource(R.string.route_start_hint),
            fieldTestTag = "route_start_field",
            suggestionTestTag = "route_start_suggestion",
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("route_round_trip_row")
                .clickable {
                    roundTrip = !roundTrip
                    if (roundTrip && startSuggestion != null) {
                        endSuggestion = startSuggestion
                        endQuery = startSuggestion!!.label
                    }
                },
        ) {
            Checkbox(
                checked = roundTrip,
                onCheckedChange = { checked ->
                    roundTrip = checked
                    if (checked && startSuggestion != null) {
                        endSuggestion = startSuggestion
                        endQuery = startSuggestion!!.label
                    }
                },
                modifier = Modifier.testTag("route_round_trip_checkbox"),
            )
            Text(
                text = stringResource(R.string.route_round_trip),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (!roundTrip) {
            Spacer(modifier = Modifier.height(12.dp))
            EndpointAddressField(
                label = stringResource(R.string.route_end_label),
                query = endQuery,
                onQueryChange = {
                    endQuery = it
                    endSuggestion = null
                },
                suggestions = endSuggestions,
                selected = endSuggestion,
                onSelect = {
                    endSuggestion = it
                    endQuery = it.label
                },
                onAddressFocus = { autocomplete.warmOnAddressFocus() },
                placeholder = stringResource(R.string.route_end_hint),
                fieldTestTag = "route_end_field",
                suggestionTestTag = "route_end_suggestion",
            )
        }
    }
    Spacer(modifier = Modifier.height(sectionGap))
    Text(
        text = stringResource(R.string.select_date),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    DateChoiceRow(
        label = stringResource(R.string.date_today, today.format(formatter)),
        selected = dateChoice == RouteDateChoice.TODAY,
        onSelect = { dateChoice = RouteDateChoice.TODAY },
        testTag = "date_today",
        cardTestTag = "date_today_card",
    )
    DateChoiceRow(
        label = stringResource(R.string.date_tomorrow, today.plusDays(1).format(formatter)),
        selected = dateChoice == RouteDateChoice.TOMORROW,
        onSelect = { dateChoice = RouteDateChoice.TOMORROW },
        testTag = "date_tomorrow",
        cardTestTag = "date_tomorrow_card",
    )
    DateChoiceRow(
        label = customDate?.let { stringResource(R.string.date_pick) + " · " + it.format(formatter) }
            ?: stringResource(R.string.date_pick),
        selected = dateChoice == RouteDateChoice.CUSTOM,
        onSelect = { showDatePicker = true },
        testTag = "date_custom",
        cardTestTag = "date_custom_card",
    )
    if (showDatePicker) {
        CreateRouteDatePickerDialog(
            initialDate = customDate ?: today,
            onConfirm = { chosen ->
                customDate = chosen
                dateChoice = RouteDateChoice.CUSTOM
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
    Spacer(modifier = Modifier.height(sectionGap))
    TruckiePrimaryButton(
        text = stringResource(R.string.confirm_route),
        onClick = {
            if (!endpointsReady) return@TruckiePrimaryButton
            if (dateChoice == RouteDateChoice.CUSTOM &&
                !RouteDatePickerCatalog.canConfirmCustom(customDate)
            ) {
                return@TruckiePrimaryButton
            }
            val custom = if (dateChoice == RouteDateChoice.CUSTOM) customDate else null
            val end = if (roundTrip) startSuggestion else endSuggestion
            val resolvedName = when {
                nameEditedByUser -> name.ifBlank { null }
                else -> name.ifBlank { defaultName }
            }
            onCreateRoute(
                CreateRouteInput(
                    name = resolvedName,
                    dateChoice = dateChoice,
                    customDate = custom,
                    start = startSuggestion,
                    end = end,
                    roundTrip = roundTrip,
                ),
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("confirm_route_button"),
        enabled = endpointsReady,
    )
}

@Composable
private fun EndpointAddressField(
    label: String,
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<AddressSuggestion>,
    selected: AddressSuggestion?,
    onSelect: (AddressSuggestion) -> Unit,
    onAddressFocus: () -> Unit = {},
    placeholder: String,
    fieldTestTag: String,
    suggestionTestTag: String,
) {
    val app = LocalContext.current.applicationContext as? TruckieApp
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = query,
        onValueChange = {
            app?.noteUserInteraction()
            onQueryChange(it)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(fieldTestTag)
            .onFocusChanged { if (it.isFocused) onAddressFocus() },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = highContrastFieldColors(),
    )
    if (selected?.isVerified == true) {
        Text(
            text = selected.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 4.dp)
                .testTag("${fieldTestTag}_selected"),
        )
    }
    if (suggestions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        suggestions.forEach { suggestion ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .testTag(suggestionTestTag)
                    .clickable { onSelect(suggestion) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                tonalElevation = 1.dp,
            ) {
                Text(
                    text = suggestion.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun CreateRouteDatePickerDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = RouteDatePickerCatalog.pickerUtcMillis(initialDate),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis ?: return@TextButton
                    onConfirm(RouteDatePickerCatalog.localDateFromPickerUtcMillis(millis))
                },
                modifier = Modifier.testTag(RouteDatePickerCatalog.CONFIRM_TEST_TAG),
            ) {
                Text(stringResource(R.string.date_picker_ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(RouteDatePickerCatalog.DISMISS_TEST_TAG),
            ) {
                Text(stringResource(R.string.date_picker_cancel))
            }
        },
        modifier = Modifier.testTag(RouteDatePickerCatalog.DIALOG_TEST_TAG),
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun DateChoiceRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String,
    cardTestTag: String,
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    }
    val background = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .border(
                width = if (RouteSheetPolishCatalog.dateChoicesUseOutlinedCards) 1.5.dp else 0.dp,
                color = if (RouteSheetPolishCatalog.dateChoicesUseOutlinedCards) {
                    borderColor
                } else {
                    Color.Transparent
                },
                shape = shape,
            )
            .background(background)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            // Prefer the polished card tag; legacy tag kept as alias for older assertions.
            .testTag(cardTestTag)
            .semantics { contentDescription = testTag },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.CalendarToday,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        RadioButton(selected = selected, onClick = onSelect)
    }
}

@Composable
private fun AddFindStopsSection(
    autocomplete: AddressAutocomplete,
    onAddStop: (addressLabel: String, kind: StopKind, suggestion: AddressSuggestion?) -> Unit,
    requireVerifiedAddress: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(StopKind.PICKUP_LOAD) }
    var selectedSuggestion by remember { mutableStateOf<AddressSuggestion?>(null) }
    val suggestions = AddressSuggestState.rememberSuggestions(
        query = query,
        autocomplete = autocomplete,
    )
    val sectionGap = RouteSheetPolishCatalog.sectionSpacingDp.dp

    Text(
        text = stringResource(
            if (LocalCabViewEnabled.current) {
                R.string.add_or_find_stops_cabview
            } else {
                R.string.add_or_find_stops
            },
        ),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("add_find_stops_title"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    // Stable tag for polish tests (TextField decoration icons are unmerged / fragile).
    if (RouteSheetPolishCatalog.addFindUsesSearchLeadingIcon) {
        Spacer(modifier = Modifier.size(1.dp).testTag("add_find_search_icon"))
    }
    val app = LocalContext.current.applicationContext as? TruckieApp
    OutlinedTextField(
        value = query,
        onValueChange = {
            app?.noteUserInteraction()
            query = it
            selectedSuggestion = null
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_find_stops_field")
            .onFocusChanged { if (it.isFocused) autocomplete.warmOnAddressFocus() },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        placeholder = { Text(stringResource(R.string.hint_address)) },
        leadingIcon = if (RouteSheetPolishCatalog.addFindUsesSearchLeadingIcon) {
            {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.add_or_find_stops),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
        colors = highContrastFieldColors(),
    )
    if (suggestions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        suggestions.forEach { suggestion ->
            val suggestionShape = RoundedCornerShape(10.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .testTag("address_suggestion")
                    .clickable {
                        if (requireVerifiedAddress) {
                            if (suggestion.isVerified) {
                                onAddStop(suggestion.label, kind, suggestion)
                                query = ""
                                selectedSuggestion = null
                            }
                        } else {
                            query = suggestion.label
                            selectedSuggestion = suggestion
                            onAddStop(suggestion.label, kind, suggestion)
                            query = ""
                            selectedSuggestion = null
                        }
                    },
                shape = suggestionShape,
                color = if (RouteSheetPolishCatalog.suggestionsUseSurfaceRows) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                tonalElevation = 1.dp,
            ) {
                Text(
                    text = suggestion.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
    if (requireVerifiedAddress &&
        query.isNotBlank() &&
        suggestions.isEmpty() &&
        !LocalCabViewEnabled.current
    ) {
        Text(
            text = stringResource(R.string.verified_address_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag("verified_address_hint"),
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    val cabView = LocalCabViewEnabled.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("stop_kind_chip_row"),
    ) {
        StopKindChip(
            label = stringResource(
                if (cabView) R.string.stop_kind_pickup_cabview else R.string.stop_kind_pickup_load,
            ),
            selected = kind == StopKind.PICKUP_LOAD,
            onClick = { kind = StopKind.PICKUP_LOAD },
            testTag = "kind_pickup_load",
        )
        StopKindChip(
            label = stringResource(
                if (cabView) {
                    R.string.stop_kind_drop_off_cabview
                } else {
                    R.string.stop_kind_drop_off_unload
                },
            ),
            selected = kind == StopKind.DROP_OFF_UNLOAD,
            onClick = { kind = StopKind.DROP_OFF_UNLOAD },
            testTag = "kind_drop_off_unload",
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    val canAddFreeText = !requireVerifiedAddress && query.isNotBlank()
    TruckiePrimaryButton(
        text = stringResource(R.string.add_stop_to_route),
        onClick = {
            if (requireVerifiedAddress) return@TruckiePrimaryButton
            val label = query.trim()
            if (label.isNotEmpty()) {
                onAddStop(label, kind, selectedSuggestion)
                query = ""
                selectedSuggestion = null
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_stop_button"),
        enabled = canAddFreeText,
    )
    Spacer(modifier = Modifier.height(sectionGap))
}

@Composable
private fun StopKindChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    if (RouteSheetPolishCatalog.stopKindsUseFilterChips) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            modifier = Modifier.testTag(testTag),
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                selectedBorderColor = MaterialTheme.colorScheme.primary,
            ),
        )
    } else {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.testTag(testTag),
        ) {
            Text(
                text = label,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun StopListSection(
    stops: List<RouteStop>,
    stopCrudEnabled: Boolean = false,
    onViewStop: (RouteStop) -> Unit = {},
    onDeleteStop: (RouteStop) -> Unit = {},
) {
    Text(
        text = stringResource(R.string.stop_list_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("stop_list_title"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    if (stops.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stop_list_empty"),
        ) {
            Text(
                text = stringResource(
                    if (LocalCabViewEnabled.current) {
                        R.string.no_route_stops_yet_cabview
                    } else {
                        R.string.no_route_stops_yet
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            )
        }
    } else {
        stops.forEachIndexed { index, stop ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .testTag("stop_row_${stop.id}")
                    .then(
                        if (stopCrudEnabled) {
                            Modifier.clickable { onViewStop(stop) }
                        } else {
                            Modifier
                        },
                    ),
                verticalAlignment = Alignment.Top,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("stop_timeline_badge_${stop.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (stop.order + 1).toString().padStart(2, '0'),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (RouteSheetPolishCatalog.stopRowsUseTimelineBadge &&
                        index < stops.lastIndex
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .width(2.dp)
                                .height(28.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stop.addressLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("stop_kind_label_${stop.id}"),
                    ) {
                        Text(
                            text = when (stop.kind) {
                                StopKind.START ->
                                    stringResource(R.string.stop_kind_start)

                                StopKind.PICKUP_LOAD ->
                                    stringResource(R.string.stop_kind_pickup_load)

                                StopKind.DROP_OFF_UNLOAD ->
                                    stringResource(R.string.stop_kind_drop_off_unload)

                                StopKind.FUEL,
                                StopKind.REFUEL,
                                StopKind.BREAK,
                                StopKind.VEHICLE_MAINTENANCE,
                                -> stringResource(OtherStopCatalog.labelRes(stop.kind))

                                StopKind.END ->
                                    stringResource(R.string.stop_kind_end)
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (stopCrudEnabled) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.view),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .clickable { onViewStop(stop) }
                                .padding(4.dp)
                                .testTag("stop_view_${stop.id}"),
                        )
                        Text(
                            text = stringResource(R.string.delete),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .clickable { onDeleteStop(stop) }
                                .padding(4.dp)
                                .testTag("stop_delete_${stop.id}"),
                        )
                    }
                }
            }
            if (index < stops.lastIndex) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                )
            }
        }
    }
}

@Composable
private fun highContrastFieldColors() = TextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
    unfocusedIndicatorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
internal fun StopFirstNavigateButton(enabled: Boolean, onClick: () -> Unit) {
    NavigateRouteButton(enabled = enabled, onClick = onClick)
}

@Composable
internal fun StopFirstStopList(
    stops: List<RouteStop>,
    stopCrudEnabled: Boolean,
    onViewStop: (RouteStop) -> Unit,
    onDeleteStop: (RouteStop) -> Unit,
) {
    StopListSection(
        stops = stops,
        stopCrudEnabled = stopCrudEnabled,
        onViewStop = onViewStop,
        onDeleteStop = onDeleteStop,
    )
}

@Composable
internal fun StopFirstCreateRouteForm(
    onCreateRoute: (CreateRouteInput) -> Unit,
    autocomplete: AddressAutocomplete,
    requireStartEnd: Boolean,
    existingRouteCountOnDate: (LocalDate) -> Int,
) {
    CreateRouteForm(
        onCreateRoute = onCreateRoute,
        autocomplete = autocomplete,
        requireStartEnd = requireStartEnd,
        existingRouteCountOnDate = existingRouteCountOnDate,
    )
}

@Composable
internal fun stopFirstFieldColors() = highContrastFieldColors()
