package com.truckie1.app.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/vehicle_definition_fields.feature
 */
class VehicleDefinitionFormParserTest {
    private val valid = VehicleDefinitionFormParser.Input(
        rego = "123ABC",
        make = "Ford",
        model = "Transit Custom Trend LWB",
        year = "2024",
        unladenHeightM = "2.031",
        widthM = "1.999",
        lengthM = "5.450",
        kerbWeightT = "2.025",
        gvmT = "3.225",
        axleCount = "2",
    )

    @Test
    fun parsesRequiredFieldsWithoutMassOrTare() {
        val result = VehicleDefinitionFormParser.parse(valid, currentYear = 2026)
        assertTrue(result is VehicleDefinitionFormParser.Result.Ok)
        val vehicle = (result as VehicleDefinitionFormParser.Result.Ok).vehicle
        assertEquals("123ABC", vehicle.rego)
        assertEquals(2.031, vehicle.unladenHeightM, 0.0)
        assertEquals(2.031, vehicle.heightM, 0.0)
        assertEquals(2.025, vehicle.kerbWeightT!!, 0.0)
        assertNull(vehicle.tareEnteredT)
        assertEquals(2.025, vehicle.tareT, 0.0)
        assertEquals(3.225, vehicle.gvmT, 0.0)
        assertEquals(3.225, vehicle.gcmT, 0.0)
        assertEquals(2.185, vehicle.massT, 0.0001)
        assertEquals(0.160, vehicle.sundriesAllowanceT!!, 0.0)
        assertEquals(2.185, vehicle.routingBaselineT, 0.0001)
        assertNull(vehicle.gcmEnteredT)
    }

    @Test
    fun keepsExistingStoredMassAndLegacyTareWhenEditing() {
        val result = VehicleDefinitionFormParser.parse(
            valid,
            currentYear = 2026,
            existingMassT = 22.5,
            existingTareT = 8.5,
        )
        assertTrue(result is VehicleDefinitionFormParser.Result.Ok)
        val vehicle = (result as VehicleDefinitionFormParser.Result.Ok).vehicle
        assertEquals(22.5, vehicle.massT, 0.0)
        assertEquals(8.5, vehicle.tareT, 0.0)
        assertNull(vehicle.tareEnteredT)
    }

    @Test
    fun rejectsMissingKerbOrGvm() {
        val missingKerb = VehicleDefinitionFormParser.parse(valid.copy(kerbWeightT = ""), currentYear = 2026)
        assertTrue(missingKerb is VehicleDefinitionFormParser.Result.Err)
        val missingGvm = VehicleDefinitionFormParser.parse(valid.copy(gvmT = ""), currentYear = 2026)
        assertTrue(missingGvm is VehicleDefinitionFormParser.Result.Err)
    }

    @Test
    fun savesEditedSundriesAndOptionalTare() {
        val edited = VehicleDefinitionFormParser.parse(
            valid.copy(sundriesAllowanceT = "0.220", tareT = "1.900"),
            currentYear = 2026,
        )
        assertTrue(edited is VehicleDefinitionFormParser.Result.Ok)
        val vehicle = (edited as VehicleDefinitionFormParser.Result.Ok).vehicle
        assertEquals(0.220, vehicle.sundriesAllowanceT!!, 0.0)
        assertEquals(1.900, vehicle.tareEnteredT!!, 0.0)
        assertEquals(1.900, vehicle.tareT, 0.0)

        val negative = VehicleDefinitionFormParser.parse(
            valid.copy(sundriesAllowanceT = "-0.010"),
            currentYear = 2026,
        )
        assertTrue(negative is VehicleDefinitionFormParser.Result.Err)
    }

    @Test
    fun savesOptionalFluidsWithoutChangingReadyToWork() {
        val result = VehicleDefinitionFormParser.parse(
            valid.copy(
                fluids = VehicleFluidForm(
                    fuelCapacityL = "70",
                    fuelSpec = "Diesel",
                    adBlueCapacityL = "20",
                ),
            ),
            currentYear = 2026,
        )
        assertTrue(result is VehicleDefinitionFormParser.Result.Ok)
        val vehicle = (result as VehicleDefinitionFormParser.Result.Ok).vehicle
        assertEquals(70.0, vehicle.fluids.fuelCapacityL!!, 0.0)
        assertEquals("Diesel", vehicle.fluids.fuelSpec)
        assertEquals(20.0, vehicle.fluids.adBlueCapacityL!!, 0.0)
        assertEquals(2.185, vehicle.routingBaselineT, 0.0001)
    }
}
