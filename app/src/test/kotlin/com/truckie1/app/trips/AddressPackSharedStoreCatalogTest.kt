package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/butter_address_pack_fts.feature
 */
class AddressPackSharedStoreCatalogTest {

    @Test
    fun flagDefaultsOn() {
        assertEquals(FlagKeys.SHARED_ADDRESS_SQLITE, AddressPackSharedStoreCatalog.FLAG_KEY)
        assertTrue(AddressPackSharedStoreCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        AddressPackSharedStoreCatalog.seedDefault(flags)
        assertTrue(AddressPackSharedStoreCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(mapOf(FlagKeys.SHARED_ADDRESS_SQLITE to false))
        AddressPackSharedStoreCatalog.seedDefault(off)
        assertFalse(AddressPackSharedStoreCatalog.isEnabled(off))
    }
}
