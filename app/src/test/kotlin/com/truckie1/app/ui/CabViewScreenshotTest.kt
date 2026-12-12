package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.trips.CargoAction
import com.truckie1.trips.TripStop
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Roborazzi light/dark snapshots for CabView redesign surfaces (ATNA-149).
 *
 * Record: `./gradlew :app:recordRoborazziDebug`
 * Verify: `./gradlew :app:verifyRoborazziDebug`
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], qualifiers = "w360dp-h640dp-hdpi")
class CabViewScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun snap(name: String) {
        composeRule.onRoot().captureRoboImage("src/test/snapshots/cabview/$name.png")
    }

    private val pad = Modifier.fillMaxWidth().padding(24.dp)
    private val tallPad = Modifier.fillMaxWidth().height(640.dp).padding(24.dp)

    @Composable
    private fun CabViewShot(
        dark: Boolean,
        tall: Boolean = false,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        TruckieTheme(
            darkTheme = dark,
            cabViewEnabled = true,
            appearanceMode = if (dark) ThemeAppearanceMode.DARK else ThemeAppearanceMode.LIGHT,
        ) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = if (tall) tallPad else pad,
                    content = content,
                )
            }
        }
    }

    @Test
    fun listHomeLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                HomeScreen(
                    state = sampleHomeState(),
                    onPlanTrip = {},
                    onVehicleProfiles = {},
                    onSettings = {},
                )
            }
        }
        snap("list_home_light")
    }

    @Test
    fun listHomeDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                HomeScreen(
                    state = sampleHomeState(),
                    onPlanTrip = {},
                    onVehicleProfiles = {},
                    onSettings = {},
                )
            }
        }
        snap("list_home_dark")
    }

    @Test
    fun settingsLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = LocalFeatureFlags(mapOf(FlagKeys.CABVIEW_REDESIGN to true)),
                    showDemoModeSwitch = true,
                    onDemoModeChanged = {},
                    showLicensesEntry = true,
                    onOpenLicenses = {},
                )
            }
        }
        snap("settings_light")
    }

    @Test
    fun settingsDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                SettingsScreen(
                    bufferM = 0.3,
                    featureFlags = LocalFeatureFlags(mapOf(FlagKeys.CABVIEW_REDESIGN to true)),
                    showDemoModeSwitch = true,
                    onDemoModeChanged = {},
                    showLicensesEntry = true,
                    onOpenLicenses = {},
                )
            }
        }
        snap("settings_dark")
    }

    @Test
    fun vehiclesLight() {
        composeRule.setContent {
            CabViewShot(dark = false, tall = true) {
                VehicleListScreen(
                    vehicles = listOf(sampleVehicle()),
                    activeRego = "ABC123",
                    onAdd = {},
                    onSelect = {},
                    onEdit = {},
                )
            }
        }
        snap("vehicles_light")
    }

    @Test
    fun vehiclesDark() {
        composeRule.setContent {
            CabViewShot(dark = true, tall = true) {
                VehicleListScreen(
                    vehicles = listOf(sampleVehicle()),
                    activeRego = "ABC123",
                    onAdd = {},
                    onSelect = {},
                    onEdit = {},
                )
            }
        }
        snap("vehicles_dark")
    }

    @Test
    fun vehicleEditLight() {
        composeRule.setContent {
            CabViewShot(dark = false, tall = true) {
                VehicleEditScreen(
                    state = VehicleEditFormState(showElectronicTollTagSerial = true),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        snap("vehicle_edit_light")
    }

    @Test
    fun vehicleEditDark() {
        composeRule.setContent {
            CabViewShot(dark = true, tall = true) {
                VehicleEditScreen(
                    state = VehicleEditFormState(showElectronicTollTagSerial = true),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        snap("vehicle_edit_dark")
    }

    @Test
    fun driverLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                DriverScreen()
            }
        }
        snap("driver_light")
    }

    @Test
    fun driverDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                DriverScreen()
            }
        }
        snap("driver_dark")
    }

    @Test
    fun blockedRouteLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                BlockedRouteScreen(
                    reason = "Low bridge on preferred path.",
                    onEditStops = {},
                    onEditVehicle = {},
                )
            }
        }
        snap("blocked_route_light")
    }

    @Test
    fun blockedRouteDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                BlockedRouteScreen(
                    reason = "Low bridge on preferred path.",
                    onEditStops = {},
                    onEditVehicle = {},
                )
            }
        }
        snap("blocked_route_dark")
    }

    @Test
    fun addStopCargoCollapsedLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                AddStopScreen(
                    state = AddStopFormState(
                        cargoEnabled = true,
                        cargoExpanded = false,
                        cargoAction = CargoAction.PICK_UP,
                    ),
                    onChange = {},
                    onAddAnotherCargo = {},
                    onSave = {},
                )
            }
        }
        snap("add_stop_cargo_collapsed_light")
    }

    @Test
    fun addStopCargoCollapsedDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                AddStopScreen(
                    state = AddStopFormState(
                        cargoEnabled = true,
                        cargoExpanded = false,
                        cargoAction = CargoAction.PICK_UP,
                    ),
                    onChange = {},
                    onAddAnotherCargo = {},
                    onSave = {},
                )
            }
        }
        snap("add_stop_cargo_collapsed_dark")
    }

    @Test
    fun tripStopsLight() {
        composeRule.setContent {
            CabViewShot(dark = false, tall = true) {
                TripStopsScreen(
                    stops = emptyList<TripStop>(),
                    clearanceSummary = "Eff. clearance: 4.00 m",
                    showOptimize = true,
                    optimizeStatus = null,
                    onAddStop = {},
                    onMoveUp = {},
                    onMoveDown = {},
                    onDelete = {},
                    onOptimize = {},
                )
            }
        }
        snap("trip_stops_light")
    }

    @Test
    fun tripStopsDark() {
        composeRule.setContent {
            CabViewShot(dark = true, tall = true) {
                TripStopsScreen(
                    stops = emptyList<TripStop>(),
                    clearanceSummary = "Eff. clearance: 4.00 m",
                    showOptimize = true,
                    optimizeStatus = null,
                    onAddStop = {},
                    onMoveUp = {},
                    onMoveDown = {},
                    onDelete = {},
                    onOptimize = {},
                )
            }
        }
        snap("trip_stops_dark")
    }

    @Test
    fun demoModePillLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                DemoModePill()
            }
        }
        snap("demo_pill_light")
    }

    @Test
    fun demoModePillDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                DemoModePill()
            }
        }
        snap("demo_pill_dark")
    }

    @Test
    fun licensesLight() {
        composeRule.setContent {
            CabViewShot(dark = false) {
                LicensesScreen(
                    inventory = LicenseInventory(
                        version = 1,
                        entries = listOf(
                            LicenseEntry(
                                id = "maplibre-android",
                                name = "MapLibre Native Android",
                                license = "BSD-2-Clause",
                            ),
                        ),
                    ),
                )
            }
        }
        snap("licenses_light")
    }

    @Test
    fun licensesDark() {
        composeRule.setContent {
            CabViewShot(dark = true) {
                LicensesScreen(
                    inventory = LicenseInventory(
                        version = 1,
                        entries = listOf(
                            LicenseEntry(
                                id = "maplibre-android",
                                name = "MapLibre Native Android",
                                license = "BSD-2-Clause",
                            ),
                        ),
                    ),
                )
            }
        }
        snap("licenses_dark")
    }

    private fun sampleHomeState() = HomeUiState(
        activeVehicle = "ABC123 · Rigid · 4.3m",
        clearanceLine = "Eff. clearance: 4.00 m",
        tripSummary = "3 stops · Today",
        autoStatus = "hidden",
        showPlanTrip = true,
        showVehicleProfiles = true,
    )

    private fun sampleVehicle(): Vehicle = Vehicle(
        rego = "ABC123",
        nickname = "Blue",
        vehicleType = "Rigid",
        make = "Volvo",
        model = "FM",
        year = 2020,
        heightM = 4.3,
        widthM = 2.5,
        lengthM = 10.0,
        massT = 12.0,
        tareT = 8.0,
        gvmT = 15.0,
        gcmT = 15.0,
    )
}
