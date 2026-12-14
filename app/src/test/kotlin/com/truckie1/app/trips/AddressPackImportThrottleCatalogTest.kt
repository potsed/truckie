package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/butter_import_throttle.feature
 */
class AddressPackImportThrottleCatalogTest {

    @Test
    fun flagDefaultsOn() {
        assertEquals(FlagKeys.ADDRESS_PACK_IMPORT_THROTTLE, AddressPackImportThrottleCatalog.FLAG_KEY)
        assertTrue(AddressPackImportThrottleCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        AddressPackImportThrottleCatalog.seedDefault(flags)
        assertTrue(AddressPackImportThrottleCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(mapOf(FlagKeys.ADDRESS_PACK_IMPORT_THROTTLE to false))
        AddressPackImportThrottleCatalog.seedDefault(off)
        assertFalse(AddressPackImportThrottleCatalog.isEnabled(off))
    }
}
