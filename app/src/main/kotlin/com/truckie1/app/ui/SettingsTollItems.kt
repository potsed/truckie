@file:Suppress("MatchingDeclarationName")

package com.truckie1.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.settings.TollPreferenceRepository
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.PathRouter
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollPreferencePolicy

/** Inputs for the Allow some toll list. */
class TollListInputs(
    val flags: LocalFeatureFlags?,
    val pack: TollRoadPack?,
    val vehicle: Vehicle?,
    val pathRouter: PathRouter?,
    val clearanceBufferM: Double,
) {
    fun rows(
        preference: TollPreference,
        distances: Map<String, String> = emptyMap(),
    ): List<AllowSomeTollListCatalog.Row> = if (flags == null) {
        emptyList()
    } else {
        AllowSomeTollListCatalog.rows(
            flags = flags,
            preference = preference,
            pack = pack,
            vehicle = vehicle,
            detourDistanceLabels = distances,
        )
    }

    suspend fun distances(): Map<String, String> = if (pack == null) {
        emptyMap()
    } else {
        AllowSomeTollDetourResolver.distanceLabels(
            pack = pack,
            vehicle = vehicle,
            pathRouter = pathRouter,
            clearanceBufferM = clearanceBufferM,
        )
    }
}

@Composable
fun tollsItem(
    store: TollPreferenceRepository?,
    inputs: TollListInputs,
): SettingsItem? {
    if (store == null) return null
    var selected by remember(store) { mutableStateOf(store.mode()) }
    val hasList = remember(inputs.flags, inputs.pack, inputs.vehicle, selected) { inputs.rows(selected).isNotEmpty() }
    return settingsPage(
        SettingsPage.TOLLS,
        SettingsItem.Block {
            SettingsChoiceGroup(
                options = TollPreferencePolicy.modes,
                selected = selected,
                label = { stringResource(tollModeLabel(it)) },
                tag = TollsCatalog::modeTestTag,
                onSelect = { mode ->
                    selected = mode
                    store.setMode(mode)
                },
                modifier = Modifier.testTag(TollsCatalog.SETTINGS_SECTION_TAG),
            )
        },
        if (hasList) {
            settingsPage(SettingsPage.ALLOWED_TOLLS, SettingsItem.Block { AllowedTolls(store, inputs) })
        } else {
            null
        },
        summary = stringResource(tollModeLabel(selected)),
    )
}

@StringRes
private fun tollModeLabel(mode: TollPreference): Int = when (mode) {
    TollPreference.AVOID_ALL -> R.string.settings_toll_avoid_all
    TollPreference.ALLOW_SOME -> R.string.settings_toll_allow_some
    TollPreference.ALLOW_ALL -> R.string.settings_toll_allow_all
}

@Composable
private fun AllowedTolls(
    store: TollPreferenceRepository,
    inputs: TollListInputs,
) {
    var distances by remember { mutableStateOf(emptyMap<String, String>()) }
    LaunchedEffect(inputs.flags, inputs.pack, inputs.vehicle, inputs.pathRouter, inputs.clearanceBufferM) {
        distances = inputs.distances()
    }
    AllowSomeTollListSection(
        rows = inputs.rows(TollPreference.ALLOW_SOME, distances),
        selection = rememberTollRoadSelection(store, inputs.flags),
    )
}

@Composable
private fun rememberTollRoadSelection(
    store: TollPreferenceRepository,
    flags: LocalFeatureFlags?,
): TollRoadSelectionUi? {
    var disallowedRoads by remember(store) { mutableStateOf(store.disallowedRoads()) }
    return if (flags != null && TollRoadSelection.isEnabled(flags)) {
        TollRoadSelectionUi(
            disallowedRoads = disallowedRoads,
            onRoadAllowedChange = { roadId, allowed ->
                store.setRoadAllowed(roadId, allowed)
                disallowedRoads = store.disallowedRoads()
            },
        )
    } else {
        null
    }
}
