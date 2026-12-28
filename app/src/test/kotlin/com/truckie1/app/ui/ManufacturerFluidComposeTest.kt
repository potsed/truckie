package com.truckie1.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gherkin: features/manufacturer_fluid_data.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ManufacturerFluidComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var latest = VehicleEditFormState()

    private fun show(enabled: Boolean) {
        composeRule.setContent {
            var state by remember {
                mutableStateOf(
                    VehicleEditFormState(
                        showVehicleDefinitionFields = true,
                        fluidsExpanded = true,
                        year = "2024",
                        manufacturerFluids = ManufacturerFluidState(enabled = enabled),
                    ),
                )
            }
            TruckieTheme(cabViewEnabled = false) {
                VehicleEditScreen(
                    state = state,
                    onChange = {
                        state = it
                        latest = it
                    },
                    onSave = {},
                )
            }
        }
    }

    private fun click(text: String) {
        composeRule.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun enter(label: String, value: String) {
        composeRule.onNode(hasSetTextAction() and hasText(label)).performTextReplacement(value)
    }

    @Test
    fun enteringVehicleAndChoosingVariantFillsEditableFields() {
        show(enabled = true)
        enter("Make", "Ford")
        enter("Model", "Transit Custom")
        click("Choose variant for more fluid details")
        click("Diesel, 70 L fuel tank, eight-speed automatic")
        composeRule.runOnIdle {
            assertEquals("70", latest.fluids.fuelCapacityL)
        }
        assertTrue(
            composeRule.onAllNodesWithText("Source:", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
        enter("Fuel capacity (L), optional", "68")
        click("Variant: Diesel, 70 L fuel tank, eight-speed automatic")
        click("Plug-in hybrid")
        composeRule.runOnIdle {
            assertEquals("68", latest.fluids.fuelCapacityL)
            assertEquals("7.1", latest.fluids.engineOilCapacityL)
        }
    }

    @Test
    fun disabledFlagKeepsManualEntry() {
        show(enabled = false)
        enter("Make", "Ford")
        enter("Model", "Transit Custom")
        assertTrue(
            composeRule.onAllNodesWithText("Choose variant for more fluid details").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.runOnIdle { assertEquals("", latest.fluids.coolantSpec) }
        enter("Fuel capacity (L), optional", "60")
        composeRule.runOnIdle { assertEquals("60", latest.fluids.fuelCapacityL) }
    }
}
