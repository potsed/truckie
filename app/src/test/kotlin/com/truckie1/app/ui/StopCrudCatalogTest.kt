package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/stop_crud.feature — stop CRUD catalog / flag.
 */
class StopCrudCatalogTest {

    @Test
    fun flagKeyAndDefaultsOffInProduction() {
        assertEquals("ff_stop_crud", FlagKeys.STOP_CRUD)
        assertEquals(FlagKeys.STOP_CRUD, StopCrudCatalog.FLAG_KEY)
        assertFalse(StopCrudCatalog.DEFAULT_ENABLED)
        assertTrue(StopCrudCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
    }

    @Test
    fun setEnabledTogglesFlagAndListActions() {
        val flags = LocalFeatureFlags()
        assertFalse(StopCrudCatalog.isEnabled(flags))
        assertFalse(StopCrudCatalog.showsListActions(flags))
        assertFalse(StopCrudCatalog.allowsViewAndEdit(flags))

        StopCrudCatalog.setEnabled(flags, true)
        assertTrue(StopCrudCatalog.isEnabled(flags))
        assertTrue(StopCrudCatalog.showsListActions(flags))
        assertTrue(StopCrudCatalog.allowsViewAndEdit(flags))
        assertTrue(StopCrudCatalog.allowsStructuralWrites(flags))
    }

    @Test
    fun demoModeBlocksStructuralWritesWhileFlagOn() {
        val flags = LocalFeatureFlags()
        StopCrudCatalog.setEnabled(flags, true)
        DemoModeCatalog.setEnabled(flags, true)
        assertTrue(StopCrudCatalog.isEnabled(flags))
        assertFalse(StopCrudCatalog.allowsStructuralWrites(flags))
    }
}
