package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import com.truckie1.app.BuildConfig
import com.truckie1.app.packs.PackUpdateScheduleCatalog
import com.truckie1.app.packs.PackUpdateScheduleStore
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.settings.InstalledNavigationAppQuery
import com.truckie1.app.settings.NavigationAppStore
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.app.settings.ThemeAppearanceStore
import com.truckie1.app.settings.TollPreferenceRepository
import com.truckie1.app.trips.AddressAutocomplete
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.PathRouter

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
    /** Shows [BuildConfig.VERSION_NAME] so installs of a fix can be confirmed. */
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
    /** Page to draw when `ff_settings_pages` is on. */
    page: SettingsPage = SettingsPage.ROOT,
    onOpenPage: (SettingsPage) -> Unit = {},
) {
    val cabView = featureFlags.isOn(null, CabViewCatalog::isEnabled)
    val pages = SettingsPagesCatalog.isEnabled(featureFlags)
    val disclaimer = settingsDisclaimer(cabView, featureFlags.isOn(showDisclaimer, SettingsDisclaimerCatalog::shouldShow))
    val tree =
        SettingsTree(
            trip =
            listOf(
                defaultStopsItem(featureFlags, dailyDefaultStopsStore, dailyDefaultStopsAutocomplete, onDailyDefaultStopsChanged),
                clearanceBufferItem(bufferM),
                tollsItem(
                    store = tollPreferenceStore.takeIf { featureFlags.isOn(showTollPreferences, TollsCatalog::shouldShow) },
                    inputs = TollListInputs(featureFlags, tollRoadPack, selectedVehicle, pathRouter, bufferM),
                ),
                navigationAppItem(navigationAppStore.takeIf { showNavigationAppPicker }, navigationAppQuery),
            ),
            packs =
            listOf(
                addressPacksItem(
                    snapshot = addressPackImportSnapshot.takeIf { AddressPackImportCatalog.shouldShow(featureFlags, it) },
                    flags = featureFlags,
                    onRetry = { onRetryAddressPackImport?.invoke() },
                    installedStates = installedAddressPackStates,
                    onDownload = onDownloadAddressPackState.takeIf { AddressPackSettingsCatalog.shouldShow(featureFlags) },
                ),
                packUpdatesItem(
                    store = packUpdateScheduleStore.takeIf { PackUpdateScheduleCatalog.shouldShowInSettings(featureFlags) },
                    onChanged = { onPackUpdateScheduleChanged?.invoke() },
                ),
            ),
            advanced =
            listOf(
                appearanceItem(themeAppearanceStore, onAppearanceChanged),
                demoModeItem(featureFlags.takeIf { showDemoModeSwitch }, onDemoModeChanged),
                appVersionItem(appVersionName.takeIf { showAppVersion && (pages || !cabView) }),
            ),
            legal =
            listOf(
                licensesItem(featureFlags.isOn(showLicensesEntry, LicensesCatalog::shouldShow), onOpenLicenses),
                legalObligationsItem(
                    featureFlags.isOn(showLegalObligationsEntry, PackDownloadTermsNoticeCatalog::shouldShowSettingsEntry),
                    onOpenLegalObligations,
                ),
            ),
        ).items()
    if (pages) {
        SettingsPageContent(
            items = tree.itemsFor(page),
            onOpen = onOpenPage,
            footer = disclaimer.takeIf { page == SettingsPage.ROOT },
        )
    } else {
        SettingsFlatContent(items = tree, footer = disclaimer)
    }
}

/** An explicit override wins; otherwise the flag decides. */
private fun LocalFeatureFlags?.isOn(
    override: Boolean?,
    check: (LocalFeatureFlags) -> Boolean,
): Boolean = override ?: (this != null && check(this))
