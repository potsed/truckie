package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import com.truckie1.profiles.Vehicle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/cabview_redesign.feature — Phase 3 Compose surfaces.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class CabViewPhase3ComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun vehicleListHidesTapRowHintAndShowsActiveBadgeWhenCabViewOn() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    VehicleListScreen(
                        vehicles = listOf(sampleVehicle()),
                        activeRego = "ABC123",
                        onAdd = {},
                        onSelect = {},
                        onEdit = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText("Tap row = set active", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Active").assertIsDisplayed()
        composeRule.onNodeWithText("Add Vehicle").assertIsDisplayed()
        composeRule.onNodeWithText("ABC123", substring = true).assertIsDisplayed()
    }

    @Test
    fun vehicleListEmptyStateUsesCabViewCopy() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    VehicleListScreen(
                        vehicles = emptyList(),
                        activeRego = null,
                        onAdd = {},
                        onSelect = {},
                        onEdit = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText("No Vehicles yet").assertIsDisplayed()
        composeRule.onNodeWithText("Tap + to add one", substring = true).assertDoesNotExist()
    }

    @Test
    fun vehicleEditGroupsSectionsAndHidesEtagHelpWhenCabViewOn() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                VehicleEditScreen(
                    state = VehicleEditFormState(showElectronicTollTagSerial = true),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        // Headers may be off-screen in the default Robolectric viewport — count nodes.
        assertTrue(composeRule.onAllNodesWithText("Identity").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Dimensions").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Mass ratings").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Toll tag").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("Leave blank for video-matching rates", substring = true)
            .assertDoesNotExist()
    }

    @Test
    fun licensesHidesIntroWhenCabViewOn() {
        val inventory = LicenseInventory(
            version = 1,
            entries = listOf(
                LicenseEntry(
                    id = "maplibre-android",
                    name = "MapLibre Native Android",
                    license = "BSD-2-Clause",
                    copyright = null,
                    url = null,
                    notes = null,
                    attributionRequired = false,
                ),
            ),
        )
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                LicensesScreen(inventory = inventory)
            }
        }
        composeRule.onNodeWithTag(LicensesCatalog.PAGE_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Truckie uses open-source", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("MapLibre Native Android").assertIsDisplayed()
    }

    @Test
    fun demoModePillUsesRestrainedAmberWhenCabViewOn() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                DemoModePill()
            }
        }
        composeRule.onNodeWithTag(DemoModePillCatalog.TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(DemoModePillCatalog.LABEL).assertIsDisplayed()
    }

    @Test
    fun driverPlaceholderScreenShowsChecksAndNotes() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                DriverScreen()
            }
        }
        composeRule.onNodeWithTag(DriverCatalog.PAGE_TEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Driver").assertIsDisplayed()
        composeRule.onNodeWithText("No licence on file").assertIsDisplayed()
        composeRule.onNodeWithText("will appear here", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Checks").assertIsDisplayed()
        composeRule.onNodeWithText("Notes").assertIsDisplayed()
    }

    @Test
    fun listHomeUsesCabViewBrandLayoutWithoutAutoStatus() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    HomeScreen(
                        state = HomeUiState(
                            activeVehicle = "ABC123",
                            clearanceLine = "Eff. clearance: 4.00 m",
                            tripSummary = "2 stops",
                            autoStatus = "Android Auto: available",
                            showPlanTrip = true,
                            showVehicleProfiles = true,
                        ),
                        onPlanTrip = {},
                        onVehicleProfiles = {},
                        onSettings = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("cabview_list_home_brand").assertIsDisplayed()
        composeRule.onNodeWithText("Android Auto: available").assertDoesNotExist()
        composeRule.onNodeWithText("Truckie").assertIsDisplayed()
    }

    @Test
    fun tripHidesClearanceLineWhenCabViewOn() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    TripStopsScreen(
                        stops = emptyList(),
                        clearanceSummary = "Eff. clearance: 4.00 m",
                        showOptimize = false,
                        optimizeStatus = null,
                        onAddStop = {},
                        onMoveUp = {},
                        onMoveDown = {},
                        onDelete = {},
                        onOptimize = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText("Eff. clearance: 4.00 m").assertDoesNotExist()
        composeRule.onNodeWithText("No stops yet").assertIsDisplayed()
    }

    @Test
    fun addStopCargoCollapsedByDefaultWhenCabViewOn() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    AddStopScreen(
                        state = AddStopFormState(cargoEnabled = true, cargoExpanded = false),
                        onChange = {},
                        onAddAnotherCargo = {},
                        onSave = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("add_stop_cargo_toggle").assertIsDisplayed()
        composeRule.onNodeWithText("Cargo").assertIsDisplayed()
        composeRule.onNodeWithText("Description").assertDoesNotExist()
    }

    @Test
    fun stopEditUsesShortCabViewKindLabels() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = true) {
                Column {
                    EditStopScreen(
                        state = EditStopFormState(),
                        onChange = {},
                        onSave = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText("Pickup").assertIsDisplayed()
        composeRule.onNodeWithText("Drop-off").assertIsDisplayed()
        composeRule.onNodeWithText("Pickup / load", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Choose a verified suggestion", substring = true)
            .assertDoesNotExist()
    }

    @Test
    fun vehicleListKeepsLegacyHintWhenCabViewOff() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = false) {
                Column {
                    VehicleListScreen(
                        vehicles = emptyList(),
                        activeRego = null,
                        onAdd = {},
                        onSelect = {},
                        onEdit = {},
                    )
                }
            }
        }
        composeRule.onNodeWithText("Tap row = set active").assertIsDisplayed()
    }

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
