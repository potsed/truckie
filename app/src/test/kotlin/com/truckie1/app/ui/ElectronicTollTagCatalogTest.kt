package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/vehicle_electronic_toll_tag.feature
 */
class ElectronicTollTagCatalogTest {
    @Test
    fun flagDefaultsOnAndKeyMatches() {
        assertEquals("ff_vehicle_electronic_toll_tag", FlagKeys.VEHICLE_ELECTRONIC_TOLL_TAG)
        assertEquals(FlagKeys.VEHICLE_ELECTRONIC_TOLL_TAG, ElectronicTollTagCatalog.FLAG_KEY)
        assertTrue(ElectronicTollTagCatalog.DEFAULT_ENABLED)
        assertTrue(ElectronicTollTagCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertEquals("electronicTollTagSerial", ElectronicTollTagCatalog.SERIAL_FIELD)
    }

    @Test
    fun isEnabledFollowsFlag() {
        val flags = LocalFeatureFlags()
        assertFalse(ElectronicTollTagCatalog.isEnabled(flags))
        ElectronicTollTagCatalog.setEnabled(flags, true)
        assertTrue(ElectronicTollTagCatalog.isEnabled(flags))
    }

    @Test
    fun isTaggedRequiresNonBlankSerial() {
        assertFalse(ElectronicTollTagCatalog.isTagged(null))
        assertFalse(ElectronicTollTagCatalog.isTagged(""))
        assertFalse(ElectronicTollTagCatalog.isTagged("   "))
        assertTrue(ElectronicTollTagCatalog.isTagged("ABCD123456"))
    }
}
