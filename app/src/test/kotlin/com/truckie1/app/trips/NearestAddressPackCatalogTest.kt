package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/nearest_address_pack_only.feature
 */
class NearestAddressPackCatalogTest {

    @Test
    fun flagDefaultsOnWithDocumentedBuffer() {
        assertEquals(FlagKeys.NEAREST_ADDRESS_PACK_ONLY, NearestAddressPackCatalog.FLAG_KEY)
        assertEquals("ff_nearest_address_pack_only", NearestAddressPackCatalog.FLAG_KEY)
        assertTrue(NearestAddressPackCatalog.DEFAULT_ENABLED)
        assertEquals(250.0, NearestAddressPackCatalog.BORDER_BUFFER_KM, 0.0)
        assertEquals(
            GeoPoint(-27.4698, 153.0251),
            NearestAddressPackCatalog.DEFAULT_LOCATION,
        )
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        NearestAddressPackCatalog.seedDefault(flags)
        assertTrue(NearestAddressPackCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(mapOf(FlagKeys.NEAREST_ADDRESS_PACK_ONLY to false))
        NearestAddressPackCatalog.seedDefault(off)
        assertFalse(NearestAddressPackCatalog.isEnabled(off))
    }
}
