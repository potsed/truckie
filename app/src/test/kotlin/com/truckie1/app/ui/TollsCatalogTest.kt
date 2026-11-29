package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/toll_preferences.feature — ff_tolls catalog (ATNA-7).
 */
class TollsCatalogTest {

    @Test
    fun flagKeyAndDefaultsOn() {
        assertEquals("ff_tolls", FlagKeys.TOLLS)
        assertEquals(FlagKeys.TOLLS, TollsCatalog.FLAG_KEY)
        assertTrue(TollsCatalog.DEFAULT_ENABLED)
        assertTrue(TollsCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertTrue(TollsCatalog.showsInSettings)
    }

    @Test
    fun setEnabledTogglesSettingsVisibility() {
        val flags = LocalFeatureFlags()
        assertFalse(TollsCatalog.isEnabled(flags))
        assertFalse(TollsCatalog.shouldShow(flags))

        TollsCatalog.setEnabled(flags, true)
        assertTrue(TollsCatalog.isEnabled(flags))
        assertTrue(TollsCatalog.shouldShow(flags))

        TollsCatalog.setEnabled(flags, false)
        assertFalse(TollsCatalog.shouldShow(flags))
    }
}
