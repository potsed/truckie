package com.truckie1.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/vehicle_definition_fields.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class VehicleDefinitionComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun definitionFormHidesMassAndShowsKerb() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = false) {
                VehicleEditScreen(
                    state = VehicleEditFormState(
                        showVehicleDefinitionFields = true,
                        showElectronicTollTagSerial = false,
                    ),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        assertTrue(composeRule.onAllNodesWithText("Mass (t)").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("GVM (t)").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Kerb weight (t)").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Tare (t), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            composeRule.onAllNodesWithText("Sundries allowance (t), optional").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(composeRule.onAllNodesWithText("Tare weight (t)").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Weight allowance (t)").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Advanced fluid capacities").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Fuel capacity (L), optional").fetchSemanticsNodes().isEmpty())
        assertTrue(
            composeRule.onAllNodesWithText("Unladen vehicle with full fuel and all fluids.")
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )
        assertTrue(composeRule.onAllNodesWithText("Weight at this stop (t)").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Stop weight (t)").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun calculatedSummaryUsesKerbPlusSundries() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = false) {
                VehicleEditScreen(
                    state = VehicleEditFormState(
                        showVehicleDefinitionFields = true,
                        showElectronicTollTagSerial = false,
                        unladenHeightM = "2.031",
                        kerbWeightT = "2.025",
                        gvmT = "3.225",
                        axles = "2",
                    ),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        assertTrue(
            composeRule.onAllNodesWithText(
                "Total unladen height 2.031 m. Ready to work 2.185 t. Max legal cargo 1.040 t. Estimated max axle 1.613 t.",
            ).fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(composeRule.onAllNodesWithText("Weight at this stop (t)").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun advancedSectionShowsFluidCapacities() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = false) {
                VehicleEditScreen(
                    state = VehicleEditFormState(
                        showVehicleDefinitionFields = true,
                        showElectronicTollTagSerial = false,
                        fluidsExpanded = true,
                    ),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        assertTrue(composeRule.onAllNodesWithText("Fuel capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("AdBlue capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Window washer capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Brake fluid capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Hydraulic fluid capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            composeRule.onAllNodesWithText("Power steering fluid capacity (L), optional").fetchSemanticsNodes().isNotEmpty(),
        )
        assertTrue(composeRule.onAllNodesWithText("Engine oil capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("Coolant capacity (L), optional").fetchSemanticsNodes().isNotEmpty())
        assertTrue(
            composeRule.onAllNodesWithText("Transmission oil capacity (L), optional").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun flagOffFormStillShowsMass() {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = false) {
                VehicleEditScreen(
                    state = VehicleEditFormState(showVehicleDefinitionFields = false),
                    onChange = {},
                    onSave = {},
                )
            }
        }
        assertTrue(composeRule.onAllNodesWithText("Mass (t)").fetchSemanticsNodes().isNotEmpty())
    }
}
