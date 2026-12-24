package com.truckie1.app.ui

import com.truckie1.profiles.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Gherkin: features/allow_some_toll_list.feature — Linkt Brisbane class from Vehicle.
 */
class TollVehicleClassPolicyTest {

    private fun vehicle(
        vehicleType: String = "Rigid",
        gvmT: Double = 12.0,
        axleCount: Int = 2,
    ) = Vehicle(
        rego = "ABC123",
        nickname = "Test",
        vehicleType = vehicleType,
        make = "Hino",
        model = "500",
        year = 2024,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 8.0,
        massT = 8.0,
        tareT = 5.0,
        gvmT = gvmT,
        gcmT = gvmT,
        axleCount = axleCount,
    )

    @Test
    fun mapsOfficialLinktBrisbaneClassesFromVehicleFields() {
        assertNull(TollVehicleClassPolicy.linktClass(null))
        assertEquals(
            TollRoadFeePolicy.VEHICLE_CLASS_HCV,
            TollVehicleClassPolicy.linktClass(vehicle(gvmT = 12.0, axleCount = 2)),
        )
        assertEquals(
            TollRoadFeePolicy.VEHICLE_CLASS_HCV,
            TollVehicleClassPolicy.linktClass(vehicle(axleCount = 3, gvmT = 26.0)),
        )
        assertEquals(
            TollVehicleClassPolicy.VEHICLE_CLASS_LCV,
            TollVehicleClassPolicy.linktClass(vehicle(gvmT = 3.5, axleCount = 2)),
        )
        assertEquals(
            TollVehicleClassPolicy.VEHICLE_CLASS_MOTORCYCLE,
            TollVehicleClassPolicy.linktClass(vehicle(vehicleType = "Motorcycle", gvmT = 0.4)),
        )
        assertEquals(
            TollVehicleClassPolicy.VEHICLE_CLASS_CAR,
            TollVehicleClassPolicy.linktClass(vehicle(vehicleType = "Car", gvmT = 1.4, axleCount = 2)),
        )
    }
}
