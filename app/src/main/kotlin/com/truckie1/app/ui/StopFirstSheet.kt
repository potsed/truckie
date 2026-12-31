package com.truckie1.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.TruckieApp
import com.truckie1.app.routing.AsyncRoutingIoCatalog
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.warmOnAddressFocus
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

/** State and actions for the stop-first home pull-up. */
internal data class StopFirstSheetActions(
    val onAddStop: (AddressSuggestion, StopKind) -> Boolean,
    val onSetStart: (AddressSuggestion) -> Boolean,
    val onSetEnd: (AddressSuggestion) -> Boolean,
    val onUseCurrentLocation: () -> Boolean,
    val onRoundTrip: (Boolean) -> Unit,
)

internal data class StopFirstSheetState(
    val start: RouteEndpoint?,
    val end: RouteEndpoint?,
    val roundTrip: Boolean,
    val canUseCurrentLocation: Boolean,
    val showDailyEndpoints: Boolean = false,
    val actions: StopFirstSheetActions,
    val readOnly: Boolean = false,
    val notice: String? = null,
    val optimizing: Boolean = false,
    val stopActions: StopFirstListActions = StopFirstListActions(),
)

internal data class StopFirstListActions(
    val enabled: Boolean = false,
    val onView: (RouteStop) -> Unit = {},
    val onDelete: (RouteStop) -> Unit = {},
)

internal val LocalStopFirstSheet = staticCompositionLocalOf<StopFirstSheetState?> { null }

/** Gherkin: features/stop_first_pullup.feature */
@Composable
internal fun StopFirstSheet(
    state: StopFirstSheetState,
    route: Route?,
    autocomplete: AddressAutocomplete,
    onNavigateRoute: (() -> Unit)?,
    modifier: Modifier = Modifier,
    routingNotice: String? = null,
) {
    Column(modifier = modifier.testTag("route_sheet_body")) {
        listOfNotNull(routingNotice, state.notice).distinct().filter { it.isNotBlank() }.forEach { notice ->
            Text(
                text = notice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
        val savedRoute = route != null && !com.truckie1.trips.DayTripCatalog.isDayTrip(route)
        if (!state.readOnly) {
            StopFirstAddStop(
                autocomplete = autocomplete,
                onAddStop = state.actions.onAddStop,
                showDailyStops = state.showDailyEndpoints && !savedRoute,
                roundTrip = state.roundTrip,
                onRoundTrip = state.actions.onRoundTrip,
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
        val stops = route?.stops.orEmpty()
        if (stops.isNotEmpty()) {
            StopFirstStopList(
                stops = stops,
                stopCrudEnabled = state.stopActions.enabled,
                onViewStop = state.stopActions.onView,
                onDeleteStop = state.stopActions.onDelete,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (savedRoute) {
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.runtime.key(route.id) {
                StopFirstEndpoints(state = state, autocomplete = autocomplete)
            }
        }
        if (onNavigateRoute != null && stops.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            val canNavigate = route != null && ((savedRoute && route.hasEndpoints) || !savedRoute)
            StopFirstNavigateButton(
                enabled = canNavigate && !state.optimizing,
                onClick = onNavigateRoute,
            )
        }
    }
}

@Composable
private fun StopFirstAddStop(
    autocomplete: AddressAutocomplete,
    onAddStop: (AddressSuggestion, StopKind) -> Boolean,
    showDailyStops: Boolean,
    roundTrip: Boolean,
    onRoundTrip: (Boolean) -> Unit,
) {
    var kind by remember { mutableStateOf(StopKind.PICKUP_LOAD) }
    var query by remember { mutableStateOf("") }
    if (!showDailyStops && (kind == StopKind.START || kind == StopKind.END)) {
        kind = StopKind.PICKUP_LOAD
    }

    if (showDailyStops) {
        StopFirstDailyTerminals(
            kind = kind,
            roundTrip = roundTrip,
            onKind = { kind = it },
            onRoundTrip = onRoundTrip,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    StopFirstWorkKinds(kind = kind, onKind = { kind = it })
    Spacer(modifier = Modifier.height(8.dp))
    StopFirstAddressField(
        query = query,
        onQueryChange = { query = it },
        autocomplete = autocomplete,
        placeholder = stringResource(R.string.hint_address),
        fieldTag = "add_find_stops_field",
        suggestionTag = "address_suggestion",
        onSelect = { suggestion ->
            if (onAddStop(suggestion, kind)) query = ""
        },
    )
}

@Composable
private fun StopFirstDailyTerminals(
    kind: StopKind,
    roundTrip: Boolean,
    onKind: (StopKind) -> Unit,
    onRoundTrip: (Boolean) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("daily_start_end_chip_row"),
    ) {
        StopFirstKindChip(
            label = stringResource(R.string.stop_first_start),
            selected = kind == StopKind.START,
            onClick = { onKind(StopKind.START) },
            modifier = Modifier.weight(1f).testTag("kind_start"),
        )
        StopFirstKindChip(
            label = stringResource(R.string.stop_first_end),
            selected = kind == StopKind.END,
            onClick = { onKind(StopKind.END) },
            modifier = Modifier.weight(1f).testTag("kind_end"),
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    StopFirstRoundTripRow(roundTrip = roundTrip, onRoundTrip = onRoundTrip)
}

@Composable
private fun StopFirstRoundTripRow(
    roundTrip: Boolean,
    onRoundTrip: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = roundTrip,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onRoundTrip,
            )
            .testTag("route_round_trip_row"),
    ) {
        Checkbox(
            checked = roundTrip,
            onCheckedChange = null,
            enabled = enabled,
            modifier = Modifier.testTag("route_round_trip_checkbox"),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.stop_first_round_trip),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StopFirstWorkKinds(
    kind: StopKind,
    onKind: (StopKind) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("stop_kind_chip_row"),
    ) {
        StopFirstKindChip(
            label = stringResource(R.string.stop_first_pickup),
            selected = kind == StopKind.PICKUP_LOAD,
            onClick = { onKind(StopKind.PICKUP_LOAD) },
            modifier = Modifier.weight(1f).testTag("kind_pickup_load"),
        )
        StopFirstKindChip(
            label = stringResource(R.string.stop_first_drop_off),
            selected = kind == StopKind.DROP_OFF_UNLOAD,
            onClick = { onKind(StopKind.DROP_OFF_UNLOAD) },
            modifier = Modifier.weight(1f).testTag("kind_drop_off_unload"),
        )
        StopFirstKindChip(
            label = stringResource(R.string.stop_first_fuel),
            selected = kind == StopKind.FUEL,
            onClick = { onKind(StopKind.FUEL) },
            modifier = Modifier.weight(1f).testTag("kind_fuel"),
        )
    }
}

@Composable
private fun StopFirstKindChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        modifier = modifier.heightIn(min = 48.dp),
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
}

@Composable
private fun StopFirstEndpoints(
    state: StopFirstSheetState,
    autocomplete: AddressAutocomplete,
) {
    StopFirstEndpoint(
        label = stringResource(R.string.route_start_label),
        endpoint = state.start,
        autocomplete = autocomplete,
        tag = "route_start",
        readOnly = state.readOnly,
        onSelect = state.actions.onSetStart,
        onUseCurrentLocation = if (state.canUseCurrentLocation) state.actions.onUseCurrentLocation else null,
    )
    StopFirstRoundTripRow(
        roundTrip = state.roundTrip,
        onRoundTrip = state.actions.onRoundTrip,
        enabled = !state.readOnly,
    )
    if (!state.roundTrip) {
        StopFirstEndpoint(
            label = stringResource(R.string.route_end_label),
            endpoint = state.end,
            autocomplete = autocomplete,
            tag = "route_end",
            readOnly = state.readOnly,
            onSelect = state.actions.onSetEnd,
        )
    }
}

@Composable
private fun StopFirstEndpoint(
    label: String,
    endpoint: RouteEndpoint?,
    autocomplete: AddressAutocomplete,
    tag: String,
    readOnly: Boolean,
    onSelect: (AddressSuggestion) -> Boolean,
    onUseCurrentLocation: (() -> Boolean)? = null,
) {
    var editing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val showField = !readOnly && (editing || endpoint == null)

    if (!showField) {
        StopFirstEndpointSummary(
            label = label,
            address = endpoint?.addressLabel.orEmpty(),
            tag = tag,
            readOnly = readOnly,
            onChange = {
                query = ""
                editing = true
            },
        )
        return
    }

    StopFirstEndpointEditor(
        label = label,
        query = query,
        tag = tag,
        autocomplete = autocomplete,
        canCancel = endpoint != null,
        edits = StopFirstEndpointEdits(
            onQueryChange = {
                query = it
                editing = true
            },
            onSelect = { suggestion ->
                if (onSelect(suggestion)) {
                    query = ""
                    editing = false
                }
            },
            onUseCurrentLocation = onUseCurrentLocation?.let { use ->
                {
                    if (use()) {
                        query = ""
                        editing = false
                    }
                }
            },
            onCancel = {
                query = ""
                editing = false
            },
        ),
    )
}

private data class StopFirstEndpointEdits(
    val onQueryChange: (String) -> Unit,
    val onSelect: (AddressSuggestion) -> Unit,
    val onUseCurrentLocation: (() -> Unit)?,
    val onCancel: () -> Unit,
)

@Composable
private fun StopFirstEndpointSummary(
    label: String,
    address: String,
    tag: String,
    readOnly: Boolean,
    onChange: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = !readOnly, onClick = onChange)
            .padding(vertical = 8.dp)
            .testTag("${tag}_summary"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp),
        )
        Text(
            text = address,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (!readOnly) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.stop_first_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun StopFirstEndpointEditor(
    label: String,
    query: String,
    tag: String,
    autocomplete: AddressAutocomplete,
    canCancel: Boolean,
    edits: StopFirstEndpointEdits,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        StopFirstAddressField(
            query = query,
            onQueryChange = edits.onQueryChange,
            autocomplete = autocomplete,
            placeholder = stringResource(
                if (tag == "route_start") R.string.route_start_hint else R.string.route_end_hint,
            ),
            fieldTag = "${tag}_field",
            suggestionTag = "${tag}_suggestion",
            onSelect = edits.onSelect,
        )
        Row {
            if (edits.onUseCurrentLocation != null) {
                TextButton(
                    onClick = edits.onUseCurrentLocation,
                    modifier = Modifier.testTag("${tag}_current_location"),
                ) {
                    Text(stringResource(R.string.stop_first_current_location))
                }
            }
            if (canCancel) {
                TextButton(
                    onClick = edits.onCancel,
                    modifier = Modifier.testTag("${tag}_cancel"),
                ) {
                    Text(stringResource(R.string.stop_first_cancel))
                }
            }
        }
    }
}

@Composable
private fun StopFirstAddressField(
    query: String,
    onQueryChange: (String) -> Unit,
    autocomplete: AddressAutocomplete,
    placeholder: String,
    fieldTag: String,
    suggestionTag: String,
    onSelect: (AddressSuggestion) -> Unit,
) {
    val app = LocalContext.current.applicationContext as? TruckieApp
    var results by remember { mutableStateOf<Pair<String, List<AddressSuggestion>>?>(null) }
    LaunchedEffect(query, autocomplete) {
        results = null
        if (query.isNotBlank()) {
            delay(AsyncRoutingIoCatalog.SUGGEST_DEBOUNCE_MS)
            val found = autocomplete.suggest(query.trim())
            ensureActive()
            results = query to found.filter { StopFirstCatalog.isGnafVerified(it) }
        }
    }
    val suggestions = results?.takeIf { query.isNotBlank() && it.first == query }?.second.orEmpty()

    OutlinedTextField(
        value = query,
        onValueChange = {
            app?.noteUserInteraction()
            results = null
            onQueryChange(it)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(fieldTag)
            .onFocusChanged { if (it.isFocused) autocomplete.warmOnAddressFocus() },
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
        colors = stopFirstFieldColors(),
    )
    StopFirstSuggestions(
        query = query,
        suggestions = suggestions,
        searched = results?.first == query,
        suggestionTag = suggestionTag,
        onSelect = { suggestion ->
            results = null
            onSelect(suggestion)
        },
    )
}

@Composable
private fun StopFirstSuggestions(
    query: String,
    suggestions: List<AddressSuggestion>,
    searched: Boolean,
    suggestionTag: String,
    onSelect: (AddressSuggestion) -> Unit,
) {
    if (suggestions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        suggestions.forEach { suggestion ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .testTag(suggestionTag)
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
    } else if (query.isNotBlank() && searched) {
        Text(
            text = stringResource(R.string.stop_first_verified_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp).testTag("verified_address_hint"),
        )
    }
}
