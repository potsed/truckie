package com.truckie1.app.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.truckie1.app.profiles.ManufacturerFluidDataset
import com.truckie1.app.profiles.VehicleFluidForm
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gherkin: features/manufacturer_fluid_data.feature */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ManufacturerFluidAutofillTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dataset by lazy { ManufacturerFluidDataset.load(context) }

    private fun start() = VehicleEditFormState(
        showVehicleDefinitionFields = true,
        manufacturerFluids = ManufacturerFluidState(enabled = true),
    )

    private fun VehicleEditFormState.change(
        next: VehicleEditFormState,
    ): VehicleEditFormState {
        val updated = ManufacturerFluidAutofill.update(this, next, dataset)
        return updated
    }

    private fun vehicle(make: String, model: String, year: String): VehicleEditFormState {
        val initial = start()
        return initial.change(initial.copy(make = make, model = model, year = year))
    }

    private fun VehicleEditFormState.select(id: String): VehicleEditFormState {
        val tracking = manufacturerFluids.copy(variantId = id)
        return change(copy(manufacturerFluids = tracking))
    }

    @Test
    fun sharedValuesFillWhenMakeAndModelAreEntered() {
        val initial = start()
        val toyota = initial.change(initial.copy(make = " toyota ", model = "HiAce"))
        assertEquals("70", toyota.fluids.fuelCapacityL)
        assertEquals("", toyota.fluids.adBlueCapacityL)

        val commuter = toyota.change(toyota.copy(model = "HiAce Commuter", year = "2026"))
        assertEquals("13.1", commuter.fluids.adBlueCapacityL)

        val isuzu = vehicle("Isuzu", "NPR 45-155", "2022")
        assertEquals("100", isuzu.fluids.fuelCapacityL)
        assertEquals("", isuzu.fluids.engineOilCapacityL)
    }

    @Test
    fun fordVariantSelectionFillsOnlyPublishedValues() {
        val ford = vehicle("Ford", "Transit Custom Trend LWB", "2024")
        assertEquals("", ford.fluids.fuelCapacityL)
        assertEquals("", ford.fluids.engineOilCapacityL)
        assertEquals("WSS-M97B57-A2", ford.fluids.coolantSpec)

        val diesel = ford.select("ford-2024-diesel-large-auto")
        assertEquals("70", diesel.fluids.fuelCapacityL)
        assertEquals("20", diesel.fluids.adBlueCapacityL)
        assertEquals("9.3", diesel.fluids.engineOilCapacityL)
        assertEquals("11.5", diesel.fluids.transmissionOilCapacityL)
        assertEquals("", diesel.fluids.coolantCapacityL)
        assertEquals("", diesel.fluids.washerCapacityL)
        assertEquals("", diesel.fluids.brakeFluidCapacityL)
        assertEquals("", diesel.fluids.hydraulicFluidCapacityL)
        assertEquals("", diesel.fluids.powerSteeringCapacityL)

        val hybrid = diesel.select("ford-2024-phev")
        assertEquals("63", hybrid.fluids.fuelCapacityL)
        assertEquals("", hybrid.fluids.adBlueCapacityL)
        assertEquals("7.1", hybrid.fluids.engineOilCapacityL)
    }

    @Test
    fun hinoUsesModelAndWheelbase() {
        val hino = vehicle("Hino", "FM 2632", "2017")
        assertEquals("31.5", hino.fluids.engineOilCapacityL)
        assertEquals("29.6", hino.fluids.coolantCapacityL)
        assertEquals("59", hino.fluids.adBlueCapacityL)
        assertEquals("", hino.fluids.fuelCapacityL)

        val short = hino.change(hino.copy(wheelbaseM = "4.1"))
        assertEquals("200", short.fluids.fuelCapacityL)
        val long = short.change(short.copy(wheelbaseM = "5.2"))
        assertEquals("390", long.fluids.fuelCapacityL)
    }

    @Test
    fun driverEditsIncludingClearedFieldsArePreserved() {
        val toyota = vehicle("Toyota", "HiAce Commuter", "2026")
        val edited = toyota.change(
            toyota.copy(fluids = toyota.fluids.copy(fuelCapacityL = "80", adBlueCapacityL = "")),
        )
        val ford = edited.change(edited.copy(make = "Ford", model = "Transit Custom", year = "2024"))
            .select("ford-2024-diesel-large-auto")
        assertEquals("80", ford.fluids.fuelCapacityL)
        assertEquals("", ford.fluids.adBlueCapacityL)
        assertEquals("9.3", ford.fluids.engineOilCapacityL)

        val unknown = ford.change(ford.copy(make = "Unknown", model = "Custom"))
        assertEquals("80", unknown.fluids.fuelCapacityL)
        assertEquals("", unknown.fluids.engineOilCapacityL)
    }

    @Test
    fun savedValuesArePreservedWhenExistingVehicleOpens() {
        val saved = start().copy(
            make = "Toyota",
            model = "HiAce Commuter",
            year = "2026",
            fluids = VehicleFluidForm(fuelCapacityL = "68.0"),
        )
        val opened = ManufacturerFluidAutofill.refresh(saved, dataset)
        assertEquals("68.0", opened.fluids.fuelCapacityL)
        assertEquals("13.1", opened.fluids.adBlueCapacityL)
        val changed = opened.change(opened.copy(make = "Isuzu", model = "NPR 55-155", year = "2022"))
        assertEquals("68.0", changed.fluids.fuelCapacityL)
    }

    @Test
    fun unsupportedVehiclesAndYearsStayEmpty() {
        assertEquals(VehicleFluidForm(), vehicle("Ford", "Transit", "2024").fluids)
        assertEquals(VehicleFluidForm(), vehicle("Ford", "Transit Custom", "2015").fluids)
        assertEquals(VehicleFluidForm(), vehicle("Toyota", "HiAce", "20").fluids)
    }

    @Test
    fun everyEntryHasManufacturerSourceAndFluidsDoNotAffectWeight() {
        assertTrue(dataset.entries.isNotEmpty())
        dataset.entries.forEach { entry ->
            assertTrue(entry.source.url.startsWith("https://"))
            assertTrue(entry.source.title.isNotBlank())
            assertTrue(entry.source.pages.isNotBlank())
        }
        val toyota = vehicle("Toyota", "HiAce", "2026").copy(
            rego = "123ABC",
            unladenHeightM = "2.0",
            widthM = "2.0",
            lengthM = "5.5",
            kerbWeightT = "2.2",
            gvmT = "3.3",
            axles = "2",
        )
        val result = parseVehicleEditSave(toyota, true, currentYear = 2026)
        val saved = (result as com.truckie1.app.profiles.VehicleFormParser.Result.Ok).vehicle
        assertEquals(70.0, saved.fluids.fuelCapacityL ?: 0.0, 0.0)
        assertEquals(2.36, saved.readyToWorkMassT ?: 0.0, 0.0001)
    }

    @Test
    fun disabledFlagLeavesManualFieldsUnchanged() {
        val flags = LocalFeatureFlags()
        ManufacturerFluidDataset.seedDefault(flags)
        assertTrue(ManufacturerFluidDataset.isEnabled(flags))
        flags.setEnabled(FlagKeys.MANUFACTURER_FLUID_DATA, false)
        ManufacturerFluidDataset.seedDefault(flags)
        assertFalse(ManufacturerFluidDataset.isEnabled(flags))

        val initial = VehicleEditFormState(showVehicleDefinitionFields = true)
        val next = initial.change(initial.copy(make = "Toyota", model = "HiAce", year = "2026"))
        assertEquals(VehicleFluidForm(), next.fluids)
    }
}
