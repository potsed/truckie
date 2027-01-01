package com.truckie1.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.truckie1.app.BuildConfig
import com.truckie1.app.R
import com.truckie1.app.packs.PackUpdateScheduleCatalog
import com.truckie1.app.packs.PackUpdateScheduleStore
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.settings.InstalledNavigationAppQuery
import com.truckie1.app.settings.NavigationAppPreference
import com.truckie1.app.settings.NavigationAppSelection
import com.truckie1.app.settings.NavigationAppStore
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.app.settings.ThemeAppearanceStore
import com.truckie1.app.settings.TollPreferenceRepository
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressAutocompleteFactory
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.PathRouter
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollPreferencePolicy
import com.truckie1.trips.ClearanceBuffer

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
    /** ATNA-113: kept so callers stay source-compatible. Settings no longer shows this status. */
    @Suppress("UNUSED_PARAMETER")
    routingGeometryStatus: String? = null,
    /**
     * ATNA-96: Play safety disclaimer (`ff_settings_disclaimer`).
     * Null → derive from [featureFlags] via [SettingsDisclaimerCatalog.shouldShow].
     * Hidden when CabView is on (replaced by short legal line).
     */
    showDisclaimer: Boolean? = null,
    /**
     * ATNA-116: Settings → Licenses (`ff_licenses_page`).
     * Null → derive from [featureFlags] via [LicensesCatalog.shouldShow].
     */
    showLicensesEntry: Boolean? = null,
    onOpenLicenses: (() -> Unit)? = null,
    /**
     * Once-only pack download acknowledgment list (`ff_pack_download_terms`).
     * Null → derive from [featureFlags] via [PackDownloadTermsNoticeCatalog.shouldShowSettingsEntry].
     */
    showLegalObligationsEntry: Boolean? = null,
    onOpenLegalObligations: (() -> Unit)? = null,
    /**
     * ATNA-7: Toll roads (`ff_tolls`). Null → derive from [featureFlags] via
     * [TollsCatalog.shouldShow]. Requires [tollPreferenceStore] when visible.
     */
    showTollPreferences: Boolean? = null,
    tollPreferenceStore: TollPreferenceRepository? = null,
    tollRoadPack: TollRoadPack? = null,
    selectedVehicle: Vehicle? = null,
    pathRouter: PathRouter? = null,
    themeAppearanceStore: ThemeAppearanceStore? = null,
    onAppearanceChanged: ((ThemeAppearanceMode) -> Unit)? = null,
    /** ATNA-146: address pack download/import progress (CabView). */
    addressPackImportSnapshot: AddressPackImportSnapshot = AddressPackImportSnapshot.idle(),
    onRetryAddressPackImport: (() -> Unit)? = null,
    /** ATNA-176: installed G-NAF state packs for Settings download rows. */
    installedAddressPackStates: Set<String> = emptySet(),
    onDownloadAddressPackState: ((String) -> Unit)? = null,
    /** ATNA-187: global pack update schedule (Daily/Weekly/Monthly). */
    packUpdateScheduleStore: PackUpdateScheduleStore? = null,
    onPackUpdateScheduleChanged: (() -> Unit)? = null,
    dailyDefaultStopsStore: DailyDefaultStopsRepository? = null,
    dailyDefaultStopsAutocomplete: AddressAutocomplete? = null,
    onDailyDefaultStopsChanged: (() -> Unit)? = null,
) {
    val cabView = featureFlags?.let { CabViewCatalog.isEnabled(it) } == true
    if (cabView) {
        CabViewSettingsContent(
            showNavigationAppPicker = showNavigationAppPicker,
            navigationAppStore = navigationAppStore,
            navigationAppQuery = navigationAppQuery,
            featureFlags = featureFlags,
            showDemoModeSwitch = showDemoModeSwitch,
            onDemoModeChanged = onDemoModeChanged,
            showLicensesEntry = showLicensesEntry
                ?: LicensesCatalog.shouldShow(featureFlags),
            onOpenLicenses = onOpenLicenses,
            showLegalObligationsEntry = showLegalObligationsEntry
                ?: PackDownloadTermsNoticeCatalog.shouldShowSettingsEntry(featureFlags),
            onOpenLegalObligations = onOpenLegalObligations,
            showTollPreferences = showTollPreferences
                ?: TollsCatalog.shouldShow(featureFlags),
            tollPreferenceStore = tollPreferenceStore,
            tollRoadPack = tollRoadPack,
            selectedVehicle = selectedVehicle,
            pathRouter = pathRouter,
            clearanceBufferM = bufferM,
            themeAppearanceStore = themeAppearanceStore,
            onAppearanceChanged = onAppearanceChanged,
            addressPackImportSnapshot = addressPackImportSnapshot,
            onRetryAddressPackImport = onRetryAddressPackImport,
            installedAddressPackStates = installedAddressPackStates,
            onDownloadAddressPackState = onDownloadAddressPackState,
            packUpdateScheduleStore = packUpdateScheduleStore,
            onPackUpdateScheduleChanged = onPackUpdateScheduleChanged,
            dailyDefaultStopsStore = dailyDefaultStopsStore,
            dailyDefaultStopsAutocomplete = dailyDefaultStopsAutocomplete,
            onDailyDefaultStopsChanged = onDailyDefaultStopsChanged,
        )
        return
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        DailyDefaultStopsSettingsHost(
            featureFlags = featureFlags,
            store = dailyDefaultStopsStore,
            autocomplete = dailyDefaultStopsAutocomplete,
            onChanged = onDailyDefaultStopsChanged,
        )
        Text(
            text = stringResource(R.string.clearance_buffer_label),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_buffer_value, "%.2f".format(bufferM)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        val tollsVisible = showTollPreferences
            ?: featureFlags?.let { TollsCatalog.shouldShow(it) }
            ?: false
        if (tollsVisible && tollPreferenceStore != null) {
            SettingsSectionGap()
            TollPreferencesSection(
                store = tollPreferenceStore,
                commentary = false,
                flags = featureFlags,
                pack = tollRoadPack,
                vehicle = selectedVehicle,
                pathRouter = pathRouter,
                clearanceBufferM = bufferM,
            )
        }
        if (showNavigationAppPicker && navigationAppStore != null && navigationAppQuery != null) {
            SettingsSectionGap()
            NavigationAppPickerSection(
                store = navigationAppStore,
                query = navigationAppQuery,
                commentary = false,
            )
        }
        if (showDemoModeSwitch && featureFlags != null) {
            SettingsSectionGap()
            DemoModeSwitchSection(
                flags = featureFlags,
                onDemoModeChanged = onDemoModeChanged,
                commentary = false,
            )
        }
        val licensesVisible = showLicensesEntry
            ?: featureFlags?.let { LicensesCatalog.shouldShow(it) }
            ?: false
        if (licensesVisible) {
            SettingsSectionGap()
            SettingsLicensesEntry(
                onOpen = {
                    val open = requireNotNull(onOpenLicenses) {
                        "Licenses entry requires onOpenLicenses"
                    }
                    open()
                },
            )
        }
        val legalObligationsVisible = showLegalObligationsEntry
            ?: featureFlags?.let { PackDownloadTermsNoticeCatalog.shouldShowSettingsEntry(it) }
            ?: false
        if (legalObligationsVisible) {
            SettingsSectionGap()
            SettingsLegalObligationsEntry(
                onOpen = {
                    val open = requireNotNull(onOpenLegalObligations) {
                        "Legal obligations entry requires onOpenLegalObligations"
                    }
                    open()
                },
            )
        }
        val disclaimerVisible = showDisclaimer
            ?: featureFlags?.let { SettingsDisclaimerCatalog.shouldShow(it) }
            ?: false
        if (disclaimerVisible) {
            SettingsSectionGap()
            SettingsDisclaimerSection()
        }
        if (showAppVersion) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.settings_app_version, appVersionName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("settings_app_version"),
            )
        }
    }
}

@Composable
private fun CabViewSettingsContent(
    showNavigationAppPicker: Boolean,
    navigationAppStore: NavigationAppStore?,
    navigationAppQuery: InstalledNavigationAppQuery?,
    featureFlags: LocalFeatureFlags?,
    showDemoModeSwitch: Boolean,
    onDemoModeChanged: ((Boolean) -> Unit)?,
    showLicensesEntry: Boolean,
    onOpenLicenses: (() -> Unit)?,
    showLegalObligationsEntry: Boolean,
    onOpenLegalObligations: (() -> Unit)?,
    showTollPreferences: Boolean,
    tollPreferenceStore: TollPreferenceRepository?,
    tollRoadPack: TollRoadPack?,
    selectedVehicle: Vehicle?,
    pathRouter: PathRouter?,
    clearanceBufferM: Double,
    themeAppearanceStore: ThemeAppearanceStore?,
    onAppearanceChanged: ((ThemeAppearanceMode) -> Unit)?,
    addressPackImportSnapshot: AddressPackImportSnapshot,
    onRetryAddressPackImport: (() -> Unit)?,
    installedAddressPackStates: Set<String>,
    onDownloadAddressPackState: ((String) -> Unit)?,
    packUpdateScheduleStore: PackUpdateScheduleStore?,
    onPackUpdateScheduleChanged: (() -> Unit)?,
    dailyDefaultStopsStore: DailyDefaultStopsRepository?,
    dailyDefaultStopsAutocomplete: AddressAutocomplete?,
    onDailyDefaultStopsChanged: (() -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        DailyDefaultStopsSettingsHost(
            featureFlags = featureFlags,
            store = dailyDefaultStopsStore,
            autocomplete = dailyDefaultStopsAutocomplete,
            onChanged = onDailyDefaultStopsChanged,
        )
        if (AddressPackImportCatalog.shouldShow(featureFlags, addressPackImportSnapshot)) {
            AddressPackImportIndicator(
                snapshot = addressPackImportSnapshot,
                onRetry = { onRetryAddressPackImport?.invoke() },
                featureFlags = featureFlags,
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        if (AddressPackSettingsCatalog.shouldShow(featureFlags) &&
            onDownloadAddressPackState != null
        ) {
            AddressPackSettingsSection(
                installedStates = installedAddressPackStates,
                onDownload = onDownloadAddressPackState,
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        if (PackUpdateScheduleCatalog.shouldShowInSettings(featureFlags) &&
            packUpdateScheduleStore != null
        ) {
            PackUpdateScheduleSettingsSection(
                store = packUpdateScheduleStore,
                onScheduleChanged = { onPackUpdateScheduleChanged?.invoke() },
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        if (showNavigationAppPicker && navigationAppStore != null && navigationAppQuery != null) {
            NavigationAppPickerSection(
                store = navigationAppStore,
                query = navigationAppQuery,
                commentary = false,
                sectionTitle = stringResource(R.string.settings_nav_app_section_cabview),
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        if (showTollPreferences && tollPreferenceStore != null) {
            TollPreferencesSection(
                store = tollPreferenceStore,
                commentary = false,
                sectionTitle = stringResource(R.string.settings_toll_section_cabview),
                flags = featureFlags,
                pack = tollRoadPack,
                vehicle = selectedVehicle,
                pathRouter = pathRouter,
                clearanceBufferM = clearanceBufferM,
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        if (themeAppearanceStore != null) {
            AppearanceSection(
                store = themeAppearanceStore,
                onAppearanceChanged = onAppearanceChanged,
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        if (showDemoModeSwitch && featureFlags != null) {
            DemoModeSwitchSection(
                flags = featureFlags,
                onDemoModeChanged = onDemoModeChanged,
                commentary = false,
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.sm))
        }
        if (showLicensesEntry) {
            SettingsLicensesEntryCabView(
                onOpen = {
                    val open = requireNotNull(onOpenLicenses) {
                        "Licenses entry requires onOpenLicenses"
                    }
                    open()
                },
            )
            Spacer(modifier = Modifier.height(CabViewSpacing.lg))
        }
        CabViewLegalObligationsSettingsEntry(
            visible = showLegalObligationsEntry,
            onOpenLegalObligations = onOpenLegalObligations,
        )
        Text(
            text = LegalBridgeNoticeCatalog.SETTINGS_LINE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG),
        )
    }
}

@Composable
private fun AppearanceSection(
    store: ThemeAppearanceStore,
    onAppearanceChanged: ((ThemeAppearanceMode) -> Unit)?,
) {
    var selected by remember { mutableStateOf(store.mode()) }
    Text(
        text = stringResource(R.string.settings_appearance_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag("settings_appearance_section"),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Column {
        ThemeAppearanceMode.entries.forEach { mode ->
            val label = when (mode) {
                ThemeAppearanceMode.SYSTEM -> stringResource(R.string.settings_appearance_system)
                ThemeAppearanceMode.LIGHT -> stringResource(R.string.settings_appearance_light)
                ThemeAppearanceMode.DARK -> stringResource(R.string.settings_appearance_dark)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CabViewSpacing.listRowMin)
                    .selectable(
                        selected = selected == mode,
                        onClick = {
                            selected = mode
                            store.setMode(mode)
                            onAppearanceChanged?.invoke(mode)
                        },
                        role = Role.RadioButton,
                    )
                    .testTag("settings_appearance_${mode.name.lowercase()}"),
            ) {
                RadioButton(
                    selected = selected == mode,
                    onClick = {
                        selected = mode
                        store.setMode(mode)
                        onAppearanceChanged?.invoke(mode)
                    },
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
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

@Composable
private fun TollPreferencesSection(
    store: TollPreferenceRepository,
    commentary: Boolean,
    sectionTitle: String = stringResource(R.string.settings_toll_label),
    flags: LocalFeatureFlags? = null,
    pack: TollRoadPack? = null,
    vehicle: Vehicle? = null,
    pathRouter: PathRouter? = null,
    clearanceBufferM: Double = ClearanceBuffer.DEFAULT_M,
) {
    var selected by remember { mutableStateOf(store.mode()) }
    Text(
        text = sectionTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag(TollsCatalog.SETTINGS_SECTION_TAG),
    )
    if (commentary) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_toll_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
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
    var detourDistanceLabels by remember { mutableStateOf(emptyMap<String, String>()) }
    LaunchedEffect(flags, selected, pack, vehicle, pathRouter, clearanceBufferM) {
        detourDistanceLabels = if (
            flags != null &&
            pack != null &&
            AllowSomeTollListCatalog.shouldShow(flags, selected)
        ) {
            AllowSomeTollDetourResolver.distanceLabels(
                pack = pack,
                vehicle = vehicle,
                pathRouter = pathRouter,
                clearanceBufferM = clearanceBufferM,
            )
        } else {
            emptyMap()
        }
    }
    val allowSomeRows = if (flags != null) {
        AllowSomeTollListCatalog.rows(
            flags = flags,
            preference = selected,
            pack = pack,
            vehicle = vehicle,
            detourDistanceLabels = detourDistanceLabels,
        )
    } else {
        emptyList()
    }
    val selection = rememberTollRoadSelection(store, flags)
    AllowSomeTollListSection(rows = allowSomeRows, selection = selection)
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
            .height(if (LocalCabViewEnabled.current) CabViewSpacing.listRowMin else 48.dp)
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
private fun SettingsLegalObligationsEntry(onOpen: () -> Unit) {
    Text(
        text = stringResource(R.string.settings_legal_obligations_label),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpen)
            .padding(vertical = 8.dp)
            .testTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG),
    )
}

@Composable
private fun SettingsLicensesEntry(onOpen: () -> Unit) {
    Text(
        text = stringResource(R.string.settings_licenses_label),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpen)
            .padding(vertical = 8.dp)
            .testTag(LicensesCatalog.SETTINGS_ENTRY_TAG),
    )
}

@Composable
private fun CabViewLegalObligationsSettingsEntry(
    visible: Boolean,
    onOpenLegalObligations: (() -> Unit)?,
) {
    if (!visible) return
    SettingsLegalObligationsEntryCabView(
        onOpen = {
            val open = requireNotNull(onOpenLegalObligations) {
                "Legal obligations entry requires onOpenLegalObligations"
            }
            open()
        },
    )
    Spacer(modifier = Modifier.height(CabViewSpacing.lg))
}

@Composable
private fun SettingsLegalObligationsEntryCabView(onOpen: () -> Unit) {
    HorizontalDivider(color = CabViewPalette.Divider)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(CabViewSpacing.listRowMin)
            .clickable(onClick = onOpen)
            .testTag(PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG),
    ) {
        Text(
            text = stringResource(R.string.settings_legal_obligations_label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = CabViewPalette.Divider)
}

@Composable
private fun SettingsLicensesEntryCabView(onOpen: () -> Unit) {
    HorizontalDivider(color = CabViewPalette.Divider)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(CabViewSpacing.listRowMin)
            .clickable(onClick = onOpen)
            .testTag(LicensesCatalog.SETTINGS_ENTRY_TAG),
    ) {
        Text(
            text = stringResource(R.string.settings_licenses_label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = CabViewPalette.Divider)
}

@Composable
private fun DemoModeSwitchSection(
    flags: LocalFeatureFlags,
    onDemoModeChanged: ((Boolean) -> Unit)? = null,
    commentary: Boolean,
) {
    var enabled by remember { mutableStateOf(DemoModeCatalog.isEnabled(flags)) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (!commentary) CabViewSpacing.listRowMin else 72.dp)
            .padding(vertical = 4.dp)
            .testTag("settings_demo_mode_row"),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_demo_mode_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (commentary) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_demo_mode_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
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
    commentary: Boolean,
    sectionTitle: String = stringResource(R.string.settings_nav_app_label),
) {
    val options = remember(query) { NavigationAppPreference.options(query) }
    var selectedPackage by remember { mutableStateOf(store.packageName()) }

    Text(
        text = sectionTitle,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.testTag("settings_nav_app_label"),
    )
    if (commentary) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_nav_app_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    Column(modifier = Modifier.testTag("settings_nav_app_options")) {
        options.forEach { option ->
            val label = if (option is NavigationAppSelection.InAppTruckie) {
                if (LocalCabViewEnabled.current) {
                    stringResource(R.string.settings_nav_app_truckie_cabview)
                } else {
                    stringResource(R.string.settings_nav_app_in_app)
                }
            } else {
                option.label
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (!commentary) CabViewSpacing.listRowMin else 48.dp)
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

@Composable
private fun SettingsSectionGap() {
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun DailyDefaultStopsSettingsHost(
    featureFlags: LocalFeatureFlags?,
    store: DailyDefaultStopsRepository?,
    autocomplete: AddressAutocomplete?,
    onChanged: (() -> Unit)?,
) {
    if (featureFlags == null || !DailyStartEndCatalog.isEnabled(featureFlags)) return
    val context = LocalContext.current
    val resolvedStore = store ?: remember(context) { DailyDefaultStopsCatalog.shared(context) }
    val resolvedAutocomplete = autocomplete ?: remember(context, featureFlags) {
        AddressAutocompleteFactory.create(context, featureFlags)
    }
    DailyDefaultStopsSettingsSection(
        store = resolvedStore,
        autocomplete = resolvedAutocomplete,
        onChanged = { onChanged?.invoke() },
    )
    Spacer(modifier = Modifier.height(16.dp))
}
