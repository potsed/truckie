package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.truckie1.app.R
import com.truckie1.app.settings.DailyDefaultPlace
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion

/** Settings choice for the default start and end of today's trip. */
@Composable
fun DailyDefaultStopsSettingsSection(
    store: DailyDefaultStopsRepository,
    autocomplete: AddressAutocomplete,
    onChanged: () -> Unit = {},
) {
    var revision by remember { mutableIntStateOf(0) }
    val chosen = remember(revision, store) { store.current() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DailyDefaultStopsCatalog.SECTION_TAG),
    ) {
        Text(
            text = stringResource(R.string.settings_daily_default_label),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        SamePlaceRow(
            samePlace = chosen.samePlace,
            onSamePlace = { enabled ->
                DailyDefaultStopsCatalog.setSamePlace(store, enabled)
                revision += 1
                onChanged()
            },
        )
        DefaultPlaceFields(
            chosen = chosen,
            store = store,
            autocomplete = autocomplete,
            onSaved = {
                revision += 1
                onChanged()
            },
        )
        if (chosen.isSet) {
            ClearDefaultButton(
                onClear = {
                    store.clear()
                    revision += 1
                    onChanged()
                },
            )
        }
    }
}

@Composable
private fun DefaultPlaceFields(
    chosen: com.truckie1.app.settings.DailyDefaultStops,
    store: DailyDefaultStopsRepository,
    autocomplete: AddressAutocomplete,
    onSaved: () -> Unit,
) {
    if (chosen.samePlace) {
        DefaultPlaceField(
            label = stringResource(R.string.settings_daily_default_place),
            place = chosen.start ?: chosen.end,
            fieldTag = DailyDefaultStopsCatalog.PLACE_FIELD_TAG,
            autocomplete = autocomplete,
            onSelect = { suggestion ->
                if (DailyDefaultStopsCatalog.saveSamePlace(store, suggestion)) onSaved()
            },
        )
        return
    }
    DefaultPlaceField(
        label = stringResource(R.string.stop_kind_start),
        place = chosen.start,
        fieldTag = DailyDefaultStopsCatalog.START_FIELD_TAG,
        autocomplete = autocomplete,
        onSelect = { suggestion ->
            if (DailyDefaultStopsCatalog.saveStart(store, suggestion)) onSaved()
        },
    )
    DefaultPlaceField(
        label = stringResource(R.string.stop_kind_end),
        place = chosen.end,
        fieldTag = DailyDefaultStopsCatalog.END_FIELD_TAG,
        autocomplete = autocomplete,
        onSelect = { suggestion ->
            if (DailyDefaultStopsCatalog.saveEnd(store, suggestion)) onSaved()
        },
    )
}

@Composable
private fun ClearDefaultButton(onClear: () -> Unit) {
    TextButton(
        onClick = onClear,
        modifier = Modifier.testTag(DailyDefaultStopsCatalog.CLEAR_TAG),
    ) {
        Text(stringResource(R.string.settings_daily_default_clear))
    }
}

@Composable
private fun SamePlaceRow(
    samePlace: Boolean,
    onSamePlace: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = samePlace,
                role = Role.Checkbox,
                onValueChange = onSamePlace,
            )
            .testTag(DailyDefaultStopsCatalog.SAME_PLACE_TAG),
    ) {
        Checkbox(checked = samePlace, onCheckedChange = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.settings_daily_default_same_place),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun DefaultPlaceField(
    label: String,
    place: DailyDefaultPlace?,
    fieldTag: String,
    autocomplete: AddressAutocomplete,
    onSelect: (AddressSuggestion) -> Unit,
) {
    var query by remember(place?.label) { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (place != null) {
            Text(
                text = place.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp).testTag("${fieldTag}_value"),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        StopFirstAddressField(
            query = query,
            onQueryChange = { query = it },
            autocomplete = autocomplete,
            placeholder = stringResource(R.string.hint_address),
            fieldTag = fieldTag,
            suggestionTag = "address_suggestion",
            onSelect = { suggestion ->
                query = ""
                onSelect(suggestion)
            },
        )
    }
}
