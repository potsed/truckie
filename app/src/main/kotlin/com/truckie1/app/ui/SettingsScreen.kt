package com.truckie1.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.truckie1.app.BuildConfig
import com.truckie1.app.R
import com.truckie1.app.routing.ValhallaLiveCatalog
import com.truckie1.app.settings.InstalledNavigationAppQuery
import com.truckie1.app.settings.NavigationAppPreference
import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.settings.NavigationAppStore
import com.truckie1.app.settings.TollPreferenceRepository
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollPreferencePolicy

@Composable
fun SettingsScreen(
    bufferM: Double,
    showNavigationAppPicker: Boolean = false,
    navigationAppStore: NavigationAppStore? = null,
    navigationAppQuery: InstalledNavigationAppQuery? = null,
    featureFlags: LocalFeatureFlags? = null,
    showDemoModeSwitch: Boolean = false,
    /**
     * Required when [showDemoModeSwitch] is true — flips `ff_demo_mode` via
     * [DemoModeController] so [DualModeAppDataSource] swaps stores (ATNA-75).
     * Catalog-only fallback removed: flag-alone toggles skipped route isolation.
     */
    onDemoModeChanged: ((Boolean) -> Unit)? = null,
    /** Debug dogfood: show [BuildConfig.VERSION_NAME] so installs of a fix can be confirmed. */
    showAppVersion: Boolean = true,
    appVersionName: String = BuildConfig.VERSION_NAME,
    /** ATNA-113: live Valhalla vs degraded stub. Null → derive from flags. */
    routingGeometryStatus: String? = null,
    /**
     * ATNA-96: Play safety disclaimer (`ff_settings_disclaimer`).
     * Null → derive from [featureFlags] via [SettingsDisclaimerCatalog.shouldShow].
     */
    showDisclaimer: Boolean? = null,
    /**
     * ATNA-116: Settings → Licenses (`ff_licenses_page`).
     * Null → derive from [featureFlags] via [LicensesCatalog.shouldShow].
     */
    showLicensesEntry: Boolean? = null,
    onOpenLicenses: (() -> Unit)? = null,
    /**
     * ATNA-7: Toll roads (`ff_tolls`). Null → derive from [featureFlags] via
     * [TollsCatalog.shouldShow]. Requires [tollPreferenceStore] when visible.
     */
    showTollPreferences: Boolean? = null,
    tollPreferenceStore: TollPreferenceRepository? = null,
) {
    TruckieBody(text = stringResource(R.string.clearance_buffer_label))
    Spacer(modifier = Modifier.height(8.dp))
    TruckieBody(text = stringResource(R.string.settings_buffer_value, "%.2f".format(bufferM)))
    Spacer(modifier = Modifier.height(16.dp))
    TruckieBody(text = stringResource(R.string.settings_stub_note))
    val disclaimerVisible = showDisclaimer
        ?: featureFlags?.let { SettingsDisclaimerCatalog.shouldShow(it) }
        ?: false
    if (disclaimerVisible) {
        Spacer(modifier = Modifier.height(16.dp))
        SettingsDisclaimerSection()
    }
    val licensesVisible = showLicensesEntry
        ?: featureFlags?.let { LicensesCatalog.shouldShow(it) }
        ?: false
    if (licensesVisible) {
        Spacer(modifier = Modifier.height(16.dp))
        SettingsLicensesEntry(
            onOpen = {
                val open = requireNotNull(onOpenLicenses) {
                    "Licenses entry requires onOpenLicenses"
                }
                open()
            },
        )
    }
    val tollsVisible = showTollPreferences
        ?: featureFlags?.let { TollsCatalog.shouldShow(it) }
        ?: false
    if (tollsVisible && tollPreferenceStore != null) {
        Spacer(modifier = Modifier.height(16.dp))
        TollPreferencesSection(store = tollPreferenceStore)
    }
    val geometryStatus = routingGeometryStatus
        ?: featureFlags?.let { ValhallaLiveCatalog.routingGeometryStatus(it) }
    if (!geometryStatus.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.settings_routing_geometry_label),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = geometryStatus,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag(ValhallaLiveCatalog.SETTINGS_ROUTING_STATUS_TAG),
        )
    }
    if (showAppVersion) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_app_version, appVersionName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("settings_app_version"),
        )
    }

    if (showDemoModeSwitch && featureFlags != null) {
        Spacer(modifier = Modifier.height(24.dp))
        DemoModeSwitchSection(
            flags = featureFlags,
            onDemoModeChanged = onDemoModeChanged,
        )
    }

    if (showNavigationAppPicker && navigationAppStore != null && navigationAppQuery != null) {
        Spacer(modifier = Modifier.height(24.dp))
        NavigationAppPickerSection(
            store = navigationAppStore,
            query = navigationAppQuery,
        )
    }
}

@Composable
private fun TollPreferencesSection(store: TollPreferenceRepository) {
    var selected by remember { mutableStateOf(store.mode()) }
    Text(
        text = stringResource(R.string.settings_toll_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag(TollsCatalog.SETTINGS_SECTION_TAG),
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.settings_toll_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(12.dp))
    Column {
        TollPreferencePolicy.modes.forEach { mode ->
            TollModeRow(
                mode = mode,
                selected = selected == mode,
                onSelect = {
                    selected = mode
                    store.setMode(mode)
                },
            )
        }
    }
}

@Composable
private fun TollModeRow(
    mode: TollPreference,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val label = when (mode) {
        TollPreference.AVOID_ALL -> stringResource(R.string.settings_toll_avoid_all)
        TollPreference.ALLOW_SOME -> stringResource(R.string.settings_toll_allow_some)
        TollPreference.ALLOW_ALL -> stringResource(R.string.settings_toll_allow_all)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .padding(vertical = 6.dp)
            .testTag(TollsCatalog.modeTestTag(mode)),
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(start = 8.dp)
                .clickable(onClick = onSelect),
        )
    }
}

@Composable
private fun SettingsDisclaimerSection() {
    Text(
        text = stringResource(R.string.settings_disclaimer_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.settings_disclaimer_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag(SettingsDisclaimerCatalog.TEST_TAG),
    )
}

@Composable
private fun SettingsLicensesEntry(onOpen: () -> Unit) {
    Text(
        text = stringResource(R.string.settings_licenses_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 8.dp)
            .testTag(LicensesCatalog.SETTINGS_ENTRY_TAG),
    )
    Text(
        text = stringResource(R.string.settings_licenses_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun DemoModeSwitchSection(
    flags: LocalFeatureFlags,
    onDemoModeChanged: ((Boolean) -> Unit)? = null,
) {
    var enabled by remember { mutableStateOf(DemoModeCatalog.isEnabled(flags)) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("settings_demo_mode_row"),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_demo_mode_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_demo_mode_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = { checked ->
                enabled = checked
                // ATNA-75: require controller callback — no catalog-only fork.
                val callback = requireNotNull(onDemoModeChanged) {
                    "Demo mode switch requires onDemoModeChanged (DemoModeController)"
                }
                callback(checked)
            },
            modifier = Modifier.testTag(DemoModeCatalog.SETTINGS_TEST_TAG),
        )
    }
}

@Composable
private fun NavigationAppPickerSection(
    store: NavigationAppStore,
    query: InstalledNavigationAppQuery,
) {
    val options = remember(query) { NavigationAppPreference.options(query) }
    var selectedPackage by remember { mutableStateOf(store.packageName()) }

    Text(
        text = stringResource(R.string.settings_nav_app_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag("settings_nav_app_label"),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.settings_nav_app_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(12.dp))
    Column(modifier = Modifier.testTag("settings_nav_app_options")) {
        options.forEach { option ->
            val label = if (option is NavigationAppSelection.InAppTruckie) {
                stringResource(R.string.settings_nav_app_in_app)
            } else {
                option.label
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selectedPackage == option.packageName,
                        onClick = {
                            selectedPackage = option.packageName
                            store.setSelection(option)
                        },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = 6.dp)
                    .testTag("settings_nav_app_${option.packageName}"),
            ) {
                RadioButton(
                    selected = selectedPackage == option.packageName,
                    onClick = {
                        selectedPackage = option.packageName
                        store.setSelection(option)
                    },
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable {
                            selectedPackage = option.packageName
                            store.setSelection(option)
                        },
                )
            }
        }
    }
}
