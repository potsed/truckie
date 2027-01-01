package com.truckie1.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.app.trips.NoOpAddressAutocomplete
import com.truckie1.app.trips.warmOnAddressFocus
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind

/**
 * View / edit stop screens (`ff_stop_crud`, ATNA-130).
 *
 * Gherkin: features/stop_crud.feature
 */

data class EditStopFormState(
    val address: String = "",
    val kind: StopKind = StopKind.PICKUP_LOAD,
    val selectedSuggestion: AddressSuggestion? = null,
)

@Composable
fun ColumnScope.ViewStopScreen(
    stop: RouteStop,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showActions: Boolean = true,
) {
    val cabView = LocalCabViewEnabled.current
    val onSurface = MaterialTheme.colorScheme.onBackground
    Text(
        text = stringResource(R.string.view_stop_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = onSurface,
        modifier = Modifier.testTag("view_stop_title"),
    )
    Spacer(modifier = Modifier.height(16.dp))
    TruckieBody(text = stringResource(R.string.hint_address))
    Text(
        text = stop.addressLabel,
        style = MaterialTheme.typography.bodyLarge,
        color = onSurface,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.testTag("view_stop_address"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    TruckieBody(text = stringResource(R.string.stop_kind_label))
    Text(
        text = when (stop.kind) {
            StopKind.START -> stringResource(
                if (cabView) R.string.stop_kind_start_cabview else R.string.stop_kind_start,
            )

            StopKind.PICKUP_LOAD -> stringResource(
                if (cabView) R.string.stop_kind_pickup_cabview else R.string.stop_kind_pickup_load,
            )

            StopKind.DROP_OFF_UNLOAD -> stringResource(
                if (cabView) {
                    R.string.stop_kind_drop_off_cabview
                } else {
                    R.string.stop_kind_drop_off_unload
                },
            )

            StopKind.FUEL,
            StopKind.REFUEL,
            StopKind.BREAK,
            StopKind.VEHICLE_MAINTENANCE,
            -> stringResource(OtherStopCatalog.labelRes(stop.kind))

            StopKind.END -> stringResource(
                if (cabView) R.string.stop_kind_end_cabview else R.string.stop_kind_end,
            )
        },
        style = MaterialTheme.typography.bodyLarge,
        color = onSurface,
        modifier = Modifier.testTag("view_stop_kind"),
    )
    if (stop.latitude != null && stop.longitude != null) {
        Spacer(modifier = Modifier.height(12.dp))
        TruckieBody(
            text = stringResource(
                R.string.stop_coords_label,
                "%.5f".format(stop.latitude),
                "%.5f".format(stop.longitude),
            ),
        )
    }
    if (showActions) {
        Spacer(modifier = Modifier.height(24.dp))
        TruckiePrimaryButton(
            text = stringResource(R.string.edit_stop),
            onClick = onEdit,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("view_stop_edit"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        TruckiePrimaryButton(
            text = stringResource(R.string.delete_stop),
            onClick = onDelete,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("view_stop_delete"),
        )
    }
}

@Composable
fun ColumnScope.EditStopScreen(
    state: EditStopFormState,
    onChange: (EditStopFormState) -> Unit,
    onSave: () -> Unit,
    autocomplete: AddressAutocomplete = NoOpAddressAutocomplete,
    requireVerifiedAddress: Boolean = false,
    /** When true, title/tags use add-stop copy (Plan Trip create path). */
    creating: Boolean = false,
    /** ATNA-176: installed G-NAF states for missing-pack prompt. */
    installedAddressPackStates: Set<String> = emptySet(),
    featureFlags: com.truckie1.flags.FeatureFlags? = null,
    onRequestAddressPackState: ((String) -> Unit)? = null,
    installedAddressTileIds: Set<String> = emptySet(),
    addressTileCatalog: com.truckie1.app.trips.AddressTileCatalog? = null,
    onRequestAddressPackTile: ((String) -> Unit)? = null,
) {
    val cabView = LocalCabViewEnabled.current
    var query by remember(state.address) { mutableStateOf(state.address) }
    val suggestions = AddressSuggestState.rememberSuggestions(
        query = query,
        autocomplete = autocomplete,
        selected = state.selectedSuggestion,
    )

    Text(
        text = stringResource(
            if (creating) R.string.add_stop_title else R.string.edit_stop_title,
        ),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag(
            if (creating) "add_stop_title" else "edit_stop_title",
        ),
    )
    Spacer(modifier = Modifier.height(16.dp))
    OutlinedTextField(
        value = query,
        onValueChange = { value ->
            query = value
            onChange(state.copy(address = value, selectedSuggestion = null))
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_stop_address")
            .onFocusChanged { if (it.isFocused) autocomplete.warmOnAddressFocus() },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        placeholder = { Text(stringResource(R.string.hint_address)) },
    )
    if (suggestions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        suggestions.forEach { suggestion ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .testTag("edit_address_suggestion")
                    .clickable {
                        query = suggestion.label
                        onChange(
                            state.copy(
                                address = suggestion.label,
                                selectedSuggestion = suggestion,
                            ),
                        )
                    },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                tonalElevation = 1.dp,
            ) {
                Text(
                    text = suggestion.label,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
    if (requireVerifiedAddress &&
        query.isNotBlank() &&
        state.selectedSuggestion?.isVerified != true &&
        suggestions.isEmpty() &&
        !cabView
    ) {
        Text(
            text = stringResource(R.string.verified_address_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 8.dp)
                .testTag("edit_verified_address_hint"),
        )
    }
    val missingPackState = featureFlags?.let { flags ->
        val suggestion = state.selectedSuggestion
            ?: suggestions.firstOrNull { it.isVerified }
        suggestion?.let {
            com.truckie1.app.trips.MissingAddressPackPrompt.missingStateForSuggestion(
                suggestion = it,
                installedStates = installedAddressPackStates,
                flags = flags,
            )
        }
    }
    val missingTileId = featureFlags?.let { flags ->
        val suggestion = state.selectedSuggestion
            ?: suggestions.firstOrNull { it.isVerified }
        suggestion?.let {
            com.truckie1.app.trips.MissingAddressPackPrompt.missingTileForSuggestion(
                suggestion = it,
                catalog = addressTileCatalog,
                installedTileIds = installedAddressTileIds,
                flags = flags,
            )
        }
    }
    if (missingTileId != null && onRequestAddressPackTile != null) {
        Spacer(modifier = Modifier.height(8.dp))
        MissingAddressPackPromptRow(
            state = missingTileId,
            onDownload = { onRequestAddressPackTile(missingTileId) },
            message = com.truckie1.app.trips.MissingAddressPackPrompt.TILE_PROMPT_MESSAGE,
        )
    } else if (missingPackState != null && onRequestAddressPackState != null) {
        Spacer(modifier = Modifier.height(8.dp))
        MissingAddressPackPromptRow(
            state = missingPackState,
            onDownload = { onRequestAddressPackState(missingPackState) },
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("edit_stop_kind_row"),
    ) {
        FilterChip(
            selected = state.kind == StopKind.PICKUP_LOAD,
            onClick = { onChange(state.copy(kind = StopKind.PICKUP_LOAD)) },
            label = {
                Text(
                    stringResource(
                        if (cabView) {
                            R.string.stop_kind_pickup_cabview
                        } else {
                            R.string.stop_kind_pickup_load
                        },
                    ),
                )
            },
            modifier = Modifier.testTag("edit_kind_pickup_load"),
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
        )
        FilterChip(
            selected = state.kind == StopKind.DROP_OFF_UNLOAD,
            onClick = { onChange(state.copy(kind = StopKind.DROP_OFF_UNLOAD)) },
            label = {
                Text(
                    stringResource(
                        if (cabView) {
                            R.string.stop_kind_drop_off_cabview
                        } else {
                            R.string.stop_kind_drop_off_unload
                        },
                    ),
                )
            },
            modifier = Modifier.testTag("edit_kind_drop_off_unload"),
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
        )
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OtherStopCatalog.options.forEach { option ->
            FilterChip(
                selected = state.kind == option.kind ||
                    (option.kind == StopKind.REFUEL && state.kind == StopKind.FUEL),
                onClick = { onChange(state.copy(kind = option.kind)) },
                label = { Text(stringResource(option.labelRes)) },
                modifier = Modifier.testTag(OtherStopCatalog.editTag(option.kind)),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
    // Verified mode: need a picked suggestion, or keep the pre-seeded verified
    // suggestion from the existing stop (EditStopRoute seeds selectedSuggestion).
    val saveEnabled = when {
        state.address.isBlank() -> false
        !requireVerifiedAddress -> true
        state.selectedSuggestion?.isVerified == true -> true
        else -> false
    }
    TruckiePrimaryButton(
        text = stringResource(R.string.save_stop),
        onClick = onSave,
        enabled = saveEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_stop_save"),
    )
}
