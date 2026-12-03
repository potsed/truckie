package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/navigate_reuse_computed_route.feature — catalog + flag.
 */
class NavigateReuseComputedRouteCatalogTest {

    @Test
    fun flagKeyAndCatalogDefaults() {
        assertEquals("ff_navigate_reuse_computed_route", FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE)
        assertEquals(FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE, NavigateReuseComputedRouteCatalog.FLAG_KEY)
        assertTrue(NavigateReuseComputedRouteCatalog.DEFAULT_ENABLED)
        assertTrue(NavigateReuseComputedRouteCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertTrue(NavigateReuseComputedRouteCatalog.prefersPolylineSessionConstrainedPath)
        assertTrue(NavigateReuseComputedRouteCatalog.skipsIdenticalPolylineRedraw)
        assertFalse(NavigateReuseComputedRouteCatalog.introducesNewNavigationStack)
        val flags = LocalFeatureFlags()
        assertFalse(NavigateReuseComputedRouteCatalog.isEnabled(flags))
        NavigateReuseComputedRouteCatalog.setEnabled(flags, true)
        assertTrue(NavigateReuseComputedRouteCatalog.isEnabled(flags))
    }
}
