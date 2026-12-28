package com.truckie1.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/vehicle_definition_fields.feature
 */
class VehicleFluidsTest {
    private val currentYear = 2026

    private fun validDraft() = VehicleDefinitionDraft(
        rego = "123ABC",
        make = "Ford",
        model = "Transit Custom Trend LWB",
        year = 2024,
        unladenHeightM = 2.031,
        widthM = 1.999,
        lengthM = 5.450,
        kerbWeightT = 2.025,
        gvmT = 3.225,
        axleCount = 2,
    )

    @Test
    fun blankFluidsStayEmptyAndDoNotChangeReadyToWork() {
        val result = VehicleDefinitionRules.validate(validDraft(), currentYear)
        assertTrue(result is VehicleDefinitionRules.Result.Ok)
        val saved = (result as VehicleDefinitionRules.Result.Ok).definition
        assertNull(saved.fluids.fuelCapacityL)
        assertEquals(2.185, saved.readyToWorkMassT, 0.0001)
    }

    @Test
    fun savedFluidCapacityDoesNotAddWeightOnTopOfKerb() {
        val fluids = VehicleFluids(
            fuelCapacityL = 70.0,
            fuelSpec = "Diesel",
            adBlueCapacityL = 20.0,
            engineOilSpec = "  5W-30  ",
        )
        val result = VehicleDefinitionRules.validate(validDraft().copy(fluids = fluids), currentYear)
        assertTrue(result is VehicleDefinitionRules.Result.Ok)
        val saved = (result as VehicleDefinitionRules.Result.Ok).definition
        assertEquals(70.0, saved.fluids.fuelCapacityL!!, 0.0)
        assertEquals("Diesel", saved.fluids.fuelSpec)
        assertEquals(20.0, saved.fluids.adBlueCapacityL!!, 0.0)
        assertEquals("5W-30", saved.fluids.engineOilSpec)
        assertEquals(2.185, saved.readyToWorkMassT, 0.0001)
        assertEquals(2.025, saved.kerbWeightT, 0.0)
    }

    @Test
    fun rejectsZeroOrNegativeFluidCapacity() {
        val zero = VehicleDefinitionRules.validate(
            validDraft().copy(fluids = VehicleFluids(brakeFluidCapacityL = 0.0)),
            currentYear,
        )
        assertTrue(zero is VehicleDefinitionRules.Result.Err)
        val negative = VehicleDefinitionRules.validate(
            validDraft().copy(fluids = VehicleFluids(coolantCapacityL = -1.0)),
            currentYear,
        )
        assertTrue(negative is VehicleDefinitionRules.Result.Err)
    }

    @Test
    fun manufacturerLookupReturnsNoInventedCapacities() {
        val found = ManufacturerFluidLookup.lookup(
            make = "Ford",
            model = "Transit Custom",
            year = 2024,
            variant = "Trend LWB",
        )
        assertNull(found)
        assertTrue(ManufacturerFluidLookup.UNAVAILABLE_REASON.contains("No verified manufacturer source"))
    }
}
