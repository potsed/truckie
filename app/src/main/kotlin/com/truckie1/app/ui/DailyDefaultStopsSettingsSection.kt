package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.settings.DailyDefaultPlace
import com.truckie1.app.settings.DailyDefaultStops
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressSuggestion

/** Current value shown under the Default start and end row. */
fun DailyDefaultStops.settingsSummary(): String? = listOfNotNull(start?.label, end?.label).distinct().joinToString("\n").ifEmpty { null }

/** Settings choice for the default start and end of today's trip. */
@Composable
fun DailyDefaultStopsSettingsSection(
    store: DailyDefaultStopsRepository,
    autocomplete: AddressAutocomplete,
    onChanged: () -> Unit = {},
) {
    var revision by remember { mutableIntStateOf(0) }
    val chosen = remember(revision, store) { store.current() }
    val saved = {
        revision += 1
        onChanged()
    }
    SettingsStack(modifier = Modifier.testTag(DailyDefaultStopsCatalog.SECTION_TAG)) {
        SettingsGroup {
            SettingsSwitchRow(
                label = stringResource(R.string.settings_daily_default_same_place),
                checked = chosen.samePlace,
                tag = DailyDefaultStopsCatalog.SAME_PLACE_TAG,
                onChange = { enabled ->
                    DailyDefaultStopsCatalog.setSamePlace(store, enabled)
                    saved()
                },
            )
        }
        DefaultPlaceFields(chosen = chosen, store = store, autocomplete = autocomplete, onSaved = saved)
        if (chosen.isSet) {
            SettingsButton(
                label = stringResource(R.string.settings_daily_default_clear),
                onClick = {
                    store.clear()
                    saved()
                },
                modifier = Modifier.fillMaxWidth().testTag(DailyDefaultStopsCatalog.CLEAR_TAG),
            )
        }
    }
}

@Composable
private fun DefaultPlaceFields(
    chosen: DailyDefaultStops,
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
private fun DefaultPlaceField(
    label: String,
    place: DailyDefaultPlace?,
    fieldTag: String,
    autocomplete: AddressAutocomplete,
    onSelect: (AddressSuggestion) -> Unit,
) {
    var query by remember(place?.label) { mutableStateOf("") }
    SettingsSection(title = label, gap = CabViewSpacing.gutter) {
        if (place != null) {
            SettingsGroup {
                SettingsValueRow(label = place.label, value = null, tag = "${fieldTag}_value")
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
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
}
