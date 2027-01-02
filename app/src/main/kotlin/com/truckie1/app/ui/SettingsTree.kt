package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.settings.InstalledNavigationAppQuery
import com.truckie1.app.settings.NavigationAppPreference
import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.settings.NavigationAppStore
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressAutocompleteFactory
import com.truckie1.flags.LocalFeatureFlags

/**
 * The Settings page map. Add a row or a sub-page to one of these lists in
 * [SettingsScreen]; null entries and empty groups are hidden.
 * See docs/settings-layout.md.
 */
class SettingsTree(
    private val trip: List<SettingsItem?>,
    private val packs: List<SettingsItem?>,
    private val advanced: List<SettingsItem?>,
    private val legal: List<SettingsItem?>,
) {
    fun items(): List<SettingsItem> = settingsPage(
        SettingsPage.ROOT,
        settingsPage(SettingsPage.TRIP, trip),
        settingsPage(SettingsPage.PACKS, packs),
        settingsPage(SettingsPage.ADVANCED, advanced),
        settingsPage(SettingsPage.LEGAL, legal),
    ).items
}

@Composable
fun defaultStopsItem(
    flags: LocalFeatureFlags?,
    store: DailyDefaultStopsRepository?,
    autocomplete: AddressAutocomplete?,
    onChanged: (() -> Unit)?,
): SettingsItem? {
    if (flags == null || !DailyStartEndCatalog.isEnabled(flags)) return null
    val context = LocalContext.current
    val resolvedStore = store ?: remember(context) { DailyDefaultStopsCatalog.shared(context) }
    return settingsPage(
        SettingsPage.DEFAULT_STOPS,
        SettingsItem.Block {
            val resolvedAutocomplete =
                autocomplete ?: remember(context, flags) { AddressAutocompleteFactory.create(context, flags) }
            DailyDefaultStopsSettingsSection(
                store = resolvedStore,
                autocomplete = resolvedAutocomplete,
                onChanged = { onChanged?.invoke() },
            )
        },
        summary = resolvedStore.current().settingsSummary(),
    )
}

fun clearanceBufferItem(bufferM: Double): SettingsItem = SettingsItem.Row {
    SettingsValueRow(
        label = stringResource(R.string.settings_clearance_buffer),
        value = stringResource(R.string.settings_clearance_buffer_value, "%.2f".format(bufferM)),
        tag = "settings_clearance_buffer",
    )
}

@Composable
fun navigationAppItem(
    store: NavigationAppStore?,
    query: InstalledNavigationAppQuery?,
): SettingsItem? {
    if (store == null || query == null) return null
    val options = remember(query) { NavigationAppPreference.options(query) }
    val current = options.firstOrNull { it.packageName == store.packageName() }
    return settingsPage(
        SettingsPage.NAVIGATION_APP,
        SettingsItem.Block { NavigationAppChoices(store, options) },
        summary = current?.let { navigationAppLabel(it) },
    )
}

@Composable
private fun NavigationAppChoices(
    store: NavigationAppStore,
    options: List<NavigationAppSelection>,
) {
    var selected by remember { mutableStateOf(store.packageName()) }
    SettingsChoiceGroup(
        options = options.map { it.packageName },
        selected = selected,
        label = { pkg -> navigationAppLabel(options.first { it.packageName == pkg }) },
        tag = { "settings_nav_app_$it" },
        onSelect = { pkg ->
            selected = pkg
            store.setSelection(options.first { it.packageName == pkg })
        },
        modifier = Modifier.testTag("settings_nav_app_label"),
    )
}

@Composable
private fun navigationAppLabel(option: NavigationAppSelection): String = when {
    option !is NavigationAppSelection.InAppTruckie -> option.label
    LocalCabViewEnabled.current -> stringResource(R.string.settings_nav_app_truckie_cabview)
    else -> stringResource(R.string.settings_nav_app_in_app)
}
