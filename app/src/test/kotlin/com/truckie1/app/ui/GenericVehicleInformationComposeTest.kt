package com.truckie1.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import com.truckie1.app.profiles.GenericVehicleInformationCatalog
import com.truckie1.app.profiles.VehicleFormParser
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gherkin: features/generic_vehicle_information.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class GenericVehicleInformationComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var form by mutableStateOf(
        VehicleEditFormState(
            rego = "123ABC",
            year = "2024",
            unladenHeightM = "2.0",
            widthM = "2.0",
            lengthM = "5.5",
            kerbWeightT = "2.2",
            gvmT = "3.3",
            axles = "2",
            showVehicleDefinitionFields = true,
        ),
    )
    private var saved: Vehicle? = null

    private fun show(cabView: Boolean) {
        composeRule.setContent {
            TruckieTheme(cabViewEnabled = cabView) {
                VehicleEditScreen(
                    state = form,
                    onChange = { form = it },
                    onSave = {
                        val result = parseVehicleEditSave(form, form.showVehicleDefinitionFields, currentYear = 2026)
                        saved = (result as VehicleFormParser.Result.Ok).vehicle
                    },
                )
            }
        }
    }

    private fun enter(
        label: String,
        value: String,
    ) {
        composeRule.onNode(hasSetTextAction() and hasText(label)).performTextReplacement(value)
    }

    private fun saveAndReopen(
        make: String,
        model: String,
    ) {
        assertTrue(
            composeRule.onAllNodesWithText("My code", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        enter("Make", make)
        enter("Model", model)
        composeRule.onNodeWithText("Save").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.runOnIdle {
            form = saved!!.toEditFormState(regoEnabled = false, showVehicleDefinitionFields = true)
        }
        composeRule.onNode(hasSetTextAction() and hasText(make)).assertExists()
        composeRule.onNode(hasSetTextAction() and hasText(model)).assertExists()
        composeRule.runOnIdle {
            assertEquals(make, saved!!.make)
            assertEquals(model, saved!!.model)
        }
    }

    @Test
    fun differentManufacturersUseTheSameModelField() {
        show(cabView = false)
        saveAndReopen("Ford", "Transit Custom MY24")
        saveAndReopen("Toyota", "HiAce Commuter")
        saveAndReopen("Custom manufacturer", "Custom model Series 2")
    }

    @Test
    fun cabViewUsesTheSameGenericFields() {
        show(cabView = true)
        saveAndReopen("Isuzu", "NPR 55-155 MY22")
    }

    @Test
    fun flagDefaultsOnAndKeepsPersistedOverride() {
        val flags = LocalFeatureFlags()
        GenericVehicleInformationCatalog.seedDefault(flags)
        assertTrue(GenericVehicleInformationCatalog.isEnabled(flags))
        flags.setEnabled(FlagKeys.GENERIC_VEHICLE_INFORMATION, false)
        GenericVehicleInformationCatalog.seedDefault(flags)
        assertFalse(GenericVehicleInformationCatalog.isEnabled(flags))
    }
}
