package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.truckie1.app.R
import com.truckie1.app.settings.InstalledNavigationApp
import com.truckie1.app.settings.InstalledNavigationAppQuery
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.app.trips.AddressPackImportSnapshot

/** Hosts the multi-page Settings in a real NavHost, wired like [TruckieRootApp]. */
class SettingsPagesHost(
    cabView: Boolean = true,
    enabled: Boolean = true,
) {
    val fixture = SettingsScreenFixture(cabView = cabView)
    lateinit var nav: NavHostController
    var snapshot: AddressPackImportSnapshot = AddressPackImportSnapshot.idle()
    var retries = 0
    val downloads = mutableListOf<String>()
    var demo: Boolean? = null
    var scheduleChanges = 0
    var dark = false
    var inventory = LicenseInventory(version = 1, entries = emptyList())

    init {
        fixture.flags.setEnabled(SettingsPagesCatalog.FLAG_KEY, enabled)
    }

    @Composable
    fun Content() {
        nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        TruckieTheme(
            darkTheme = dark,
            cabViewEnabled = fixture.cabView,
            appearanceMode = if (dark) ThemeAppearanceMode.DARK else ThemeAppearanceMode.LIGHT,
        ) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize()) {
                    val title =
                        when (entry?.destination?.route) {
                            TruckieRoutes.LICENSES -> stringResource(R.string.licenses_title)
                            PackDownloadTermsNoticeCatalog.ROUTE -> stringResource(R.string.legal_obligations_title)
                            else -> stringResource(SettingsPagesCatalog.pageFor(entry).titleRes)
                        }
                    SettingsTopBar(title = title, onBack = { nav.popBackStack() })
                    NavHost(navController = nav, startDestination = TruckieRoutes.SETTINGS) {
                        settingsDestinations(nav) { page, open ->
                            SettingsPageBody { Settings(page, open) }
                        }
                        composable(TruckieRoutes.LICENSES) { SettingsPageBody { LicensesScreen(inventory) } }
                        composable(PackDownloadTermsNoticeCatalog.ROUTE) { SettingsPageBody { LegalObligationsScreen() } }
                    }
                }
            }
        }
    }

    @Composable
    private fun Settings(
        page: SettingsPage,
        open: (SettingsPage) -> Unit,
    ) {
        SettingsScreen(
            bufferM = 0.3,
            featureFlags = fixture.flags,
            appVersionName = "1.2.3",
            showLicensesEntry = LicensesCatalog.shouldShow(fixture.flags),
            onOpenLicenses = { nav.navigate(TruckieRoutes.LICENSES) },
            onOpenLegalObligations = { nav.navigate(PackDownloadTermsNoticeCatalog.ROUTE) },
            showDemoModeSwitch = true,
            onDemoModeChanged = { demo = it },
            showNavigationAppPicker = true,
            navigationAppStore = fixture.navigation,
            navigationAppQuery = query,
            tollPreferenceStore = fixture.tolls,
            tollRoadPack = fixture.tollPack,
            selectedVehicle = fixture.vehicle,
            themeAppearanceStore = fixture.appearance,
            addressPackImportSnapshot = snapshot,
            onRetryAddressPackImport = { retries += 1 },
            installedAddressPackStates = setOf("QLD"),
            onDownloadAddressPackState = { downloads += it },
            packUpdateScheduleStore = fixture.schedule,
            onPackUpdateScheduleChanged = { scheduleChanges += 1 },
            dailyDefaultStopsStore = fixture.defaults,
            dailyDefaultStopsAutocomplete = fixture.autocomplete,
            page = page,
            onOpenPage = open,
        )
    }

    private val query = InstalledNavigationAppQuery { listOf(InstalledNavigationApp(MAPS, "Google Maps")) }

    companion object {
        const val MAPS = "com.google.android.apps.maps"
    }
}
