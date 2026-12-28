package com.truckie1.app.profiles

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/vehicle_definition_fields.feature
 */
class VehicleDefinitionCatalogTest {
    @Test
    fun flagKeyAndDefaults() {
        assertEquals("ff_vehicle_definition_fields", FlagKeys.VEHICLE_DEFINITION_FIELDS)
        assertEquals(FlagKeys.VEHICLE_DEFINITION_FIELDS, VehicleDefinitionCatalog.FLAG_KEY)
        assertTrue(VehicleDefinitionCatalog.DEFAULT_ENABLED)
        assertTrue(VehicleDefinitionCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
    }

    @Test
    fun seedDefaultTurnsFlagOnWithoutClobberingPersistedFalse() {
        val flags = LocalFeatureFlags()
        assertFalse(VehicleDefinitionCatalog.isEnabled(flags))
        VehicleDefinitionCatalog.seedDefault(flags)
        assertTrue(VehicleDefinitionCatalog.isEnabled(flags))

        val persistedOff = LocalFeatureFlags()
        persistedOff.setEnabled(FlagKeys.VEHICLE_DEFINITION_FIELDS, false)
        VehicleDefinitionCatalog.seedDefault(persistedOff)
        assertFalse(VehicleDefinitionCatalog.isEnabled(persistedOff))
    }
}
