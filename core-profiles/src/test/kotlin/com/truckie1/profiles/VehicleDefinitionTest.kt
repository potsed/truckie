package com.truckie1.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/vehicle_definition_fields.feature
 */
class VehicleDefinitionTest {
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
    fun requiredFieldsSaveAndRoundToThreeDecimals() {
        val result = VehicleDefinitionRules.validate(validDraft(), currentYear)
        assertTrue(result is VehicleDefinitionRules.Result.Ok)
        val saved = (result as VehicleDefinitionRules.Result.Ok).definition
        assertEquals("123ABC", saved.rego)
        assertEquals(2.031, saved.unladenHeightM, 0.0)
        assertEquals(2.025, saved.kerbWeightT, 0.0)
        assertNull(saved.tareT)
        assertEquals(3.225, saved.gvmT, 0.0)
        assertEquals(0.0, saved.roofAccessoryOffsetM, 0.0)
        assertEquals(0.160, saved.sundriesAllowanceT, 0.0)
        assertEquals("GENERAL_ACCESS", saved.networkScheme)
        assertFalse(saved.isHazmat)
        assertNull(saved.gcmT)
    }

    @Test
    fun rejectsBlankRegoAndOutOfRangeMeasures() {
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(rego = "  "), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(unladenHeightM = 1.000), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(widthM = 1.199), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(lengthM = 2.999), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(kerbWeightT = 0.500), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(gvmT = 2.025), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(axleCount = 1), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(year = 1969), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(gcmT = 3.000), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
        assertTrue(
            VehicleDefinitionRules.validate(validDraft().copy(vin = "SHORT"), currentYear)
                is VehicleDefinitionRules.Result.Err,
        )
    }

    @Test
    fun calculatedFieldsUseKerbAndSundries() {
        val saved = (
            VehicleDefinitionRules.validate(validDraft(), currentYear)
                as VehicleDefinitionRules.Result.Ok
            ).definition
        assertEquals(2.031, saved.totalUnladenHeightM, 0.0)
        assertEquals(2.185, saved.readyToWorkMassT, 0.0001)
        assertEquals(1.040, saved.maxLegalCargoT, 0.0001)
        assertFalse(saved.vehicleOverloaded)
        val heavier = (
            VehicleDefinitionRules.validate(
                validDraft().copy(sundriesAllowanceT = 0.250),
                currentYear,
            ) as VehicleDefinitionRules.Result.Ok
            ).definition
        assertEquals(2.275, heavier.readyToWorkMassT, 0.0001)
        assertEquals(0.950, heavier.maxLegalCargoT, 0.0001)
        assertFalse(saved.isHeavyVehicle)
        assertEquals(1.6125, saved.estimatedMaxAxleT, 0.0001)
        assertNull(saved.maxLegalRearOverhangM)
        assertEquals("C", saved.requiredLicenceClass)
    }

    @Test
    fun sundriesDefaultUsesGcmThenGvm() {
        assertEquals(0.160, VehicleDefinitionRules.defaultSundriesAllowanceT(3.225, null), 0.0)
        assertEquals(0.230, VehicleDefinitionRules.defaultSundriesAllowanceT(8.000, null), 0.0)
        assertEquals(0.310, VehicleDefinitionRules.defaultSundriesAllowanceT(16.500, 24.000), 0.0)
        assertEquals(0.460, VehicleDefinitionRules.defaultSundriesAllowanceT(16.500, 32.500), 0.0)
        val heavy = (
            VehicleDefinitionRules.validate(
                validDraft().copy(gvmT = 18.000, kerbWeightT = 9.000, gcmT = 42.000),
                currentYear,
            ) as VehicleDefinitionRules.Result.Ok
            ).definition
        assertEquals(0.460, heavy.sundriesAllowanceT, 0.0)
    }

    @Test
    fun overloadedVehicleKeepsNegativeCargoAndWarns() {
        val saved = (
            VehicleDefinitionRules.validate(
                validDraft().copy(kerbWeightT = 3.100, sundriesAllowanceT = 0.200),
                currentYear,
            ) as VehicleDefinitionRules.Result.Ok
            ).definition
        assertEquals(3.300, saved.readyToWorkMassT, 0.0001)
        assertEquals(-0.075, saved.maxLegalCargoT, 0.0001)
        assertTrue(saved.vehicleOverloaded)
    }

    @Test
    fun optionalTareIsReferenceOnly() {
        val saved = (
            VehicleDefinitionRules.validate(
                validDraft().copy(tareT = 1.900),
                currentYear,
            ) as VehicleDefinitionRules.Result.Ok
            ).definition
        assertEquals(1.900, saved.tareT!!, 0.0)
        assertEquals(2.025, saved.kerbWeightT, 0.0)
        assertEquals(2.185, saved.readyToWorkMassT, 0.0001)
    }

    @Test
    fun roofOffsetWheelbaseAndSingleAxleRating() {
        val draft = validDraft().copy(
            roofAccessoryOffsetM = 0.200,
            wheelbaseM = 3.500,
            rearOverhangM = 1.200,
            maxSingleAxleLoadT = 1.800,
            gvmT = 8.000,
            kerbWeightT = 4.000,
        )
        val saved = (
            VehicleDefinitionRules.validate(draft, currentYear)
                as VehicleDefinitionRules.Result.Ok
            ).definition
        assertEquals(2.231, saved.totalUnladenHeightM, 0.0001)
        assertEquals(1.800, saved.estimatedMaxAxleT, 0.0)
        assertEquals(2.100, saved.maxLegalRearOverhangM!!, 0.0001)
        assertEquals("LR", saved.requiredLicenceClass)
        assertTrue(saved.isHeavyVehicle)
    }

    @Test
    fun licenceClassUsesAxlesAndGcmThreshold() {
        val rigid = validDraft().copy(gvmT = 12.000, kerbWeightT = 6.000, axleCount = 2)
        assertEquals(
            "MR",
            (VehicleDefinitionRules.validate(rigid, currentYear) as VehicleDefinitionRules.Result.Ok)
                .definition.requiredLicenceClass,
        )
        val heavyRigid = rigid.copy(axleCount = 3)
        assertEquals(
            "HR",
            (VehicleDefinitionRules.validate(heavyRigid, currentYear) as VehicleDefinitionRules.Result.Ok)
                .definition.requiredLicenceClass,
        )
        val combination = heavyRigid.copy(gcmT = 42.000)
        assertEquals(
            "HC",
            (VehicleDefinitionRules.validate(combination, currentYear) as VehicleDefinitionRules.Result.Ok)
                .definition.requiredLicenceClass,
        )
        val underCombinationLimit = heavyRigid.copy(gcmT = 24.000)
        assertEquals(
            "HR",
            (
                VehicleDefinitionRules.validate(underCombinationLimit, currentYear)
                    as VehicleDefinitionRules.Result.Ok
                ).definition.requiredLicenceClass,
        )
    }

    @Test
    fun enclosedVanKeepsCargoInsideTotalUnladenHeight() {
        val saved = (
            VehicleDefinitionRules.validate(
                validDraft().copy(bodyType = "PANEL_VAN"),
                currentYear,
            ) as VehicleDefinitionRules.Result.Ok
            ).definition
        val trip = VehicleLiveTrip.from(
            definition = saved,
            cargoHeightM = 2.400,
            cargoWidthM = 1.800,
            cargoLengthM = 3.000,
            cargoWeightT = 0.400,
        )
        assertEquals(2.031, trip.effectiveHeightM, 0.0001)
        assertEquals(1.999, trip.effectiveWidthM, 0.0001)
        assertEquals(5.450, trip.effectiveLengthM, 0.0001)
        assertEquals(2.585, trip.effectiveMassT, 0.0001)
        assertEquals(0.640, trip.remainingPayloadT, 0.0001)
    }

    @Test
    fun openBodyUsesTallerCargoHeight() {
        val saved = (
            VehicleDefinitionRules.validate(validDraft(), currentYear)
                as VehicleDefinitionRules.Result.Ok
            ).definition
        val trip = VehicleLiveTrip.from(
            definition = saved,
            cargoHeightM = 2.400,
            cargoWidthM = 2.100,
            cargoLengthM = 6.000,
            cargoWeightT = 0.200,
            trailerWeightT = 0.500,
        )
        assertEquals(2.400, trip.effectiveHeightM, 0.0001)
        assertEquals(2.100, trip.effectiveWidthM, 0.0001)
        assertEquals(6.000, trip.effectiveLengthM, 0.0001)
        assertEquals(2.885, trip.effectiveMassT, 0.0001)
        assertEquals(0.340, trip.remainingPayloadT, 0.0001)
    }

    @Test
    fun customMakeIsAllowedAndListedMakesAreKnown() {
        assertTrue(AustralianVehicleMakes.isListedOrCustom("Ford"))
        assertTrue(AustralianVehicleMakes.isListedOrCustom("Custom Coachworks"))
        assertFalse(AustralianVehicleMakes.isListedOrCustom("  "))
    }

    @Test
    fun legacyVehicleKeepsTareAndDoesNotInventKerb() {
        val vehicle = Vehicle(
            rego = "ABC123",
            nickname = "Blue rigid",
            vehicleType = "Rigid",
            make = "Volvo",
            model = "FM",
            year = 2019,
            heightM = 3.0,
            widthM = 2.5,
            lengthM = 12.5,
            massT = 22.5,
            tareT = 8.5,
            gvmT = 26.0,
            gcmT = 42.5,
            axleCount = 3,
        )
        assertEquals(22.5, vehicle.massT, 0.0)
        assertEquals(8.5, vehicle.tareT, 0.0)
        assertNull(vehicle.kerbWeightT)
        assertEquals(8.5, vehicle.routingBaselineT, 0.0)
        assertEquals(26.0, vehicle.gvmT, 0.0)
        assertEquals(42.5, vehicle.gcmT, 0.0)
        assertEquals(3.0, vehicle.unladenHeightM, 0.0)
        assertEquals(3.0, vehicle.heightM, 0.0)
    }
}
