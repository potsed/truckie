package com.truckie1.profiles

import org.junit.Assert.assertEquals
import org.junit.Test

/** Gherkin: features/generic_vehicle_information.feature */
class VehicleModelTest {
    @Test
    fun combinesLegacyCodeIntoModel() {
        assertEquals("Transit Custom MY24", VehicleModel.combine("Transit Custom", " MY24 "))
        assertEquals("HiAce Commuter", VehicleModel.combine("HiAce ", "Commuter"))
        assertEquals("MY24", VehicleModel.combine("", "MY24"))
    }

    @Test
    fun keepsModelWhenLegacyCodeIsBlank() {
        assertEquals("FM", VehicleModel.combine("FM", null))
        assertEquals("FM", VehicleModel.combine("FM", "  "))
    }

    @Test
    fun doesNotDuplicateExistingText() {
        assertEquals("Transit Custom MY24", VehicleModel.combine("Transit Custom MY24", "MY24"))
        assertEquals("Transit Custom (my24) LWB", VehicleModel.combine("Transit Custom (my24) LWB", "MY24"))
        assertEquals("MY24", VehicleModel.combine("MY24", "my24"))
        assertEquals("HiAce LWB  Van", VehicleModel.combine("HiAce LWB  Van", "lwb van"))
        assertEquals("Transit Custom MY24", VehicleModel.combine("Transit Custom", "Transit Custom MY24"))
        assertEquals("Transit Custom Trend MY24", VehicleModel.combine("Transit Custom Trend", "trend MY24"))
    }

    @Test
    fun preservesDistinctCodesThatShareCharacters() {
        assertEquals("Transit Custom MY240 MY24", VehicleModel.combine("Transit Custom MY240", "MY24"))
        assertEquals("Transit Custom MY24.5 MY24", VehicleModel.combine("Transit Custom MY24.5", "MY24"))
        assertEquals("Ranger XLT", VehicleModel.combine("Ranger", "XLT"))
        assertEquals("Model C++", VehicleModel.combine("Model", "C++"))
    }

    @Test
    fun combiningTwiceDoesNotChangeModel() {
        val once = VehicleModel.combine("NPR 55-155", "MY22")
        assertEquals(once, VehicleModel.combine(once, "MY22"))
    }
}
