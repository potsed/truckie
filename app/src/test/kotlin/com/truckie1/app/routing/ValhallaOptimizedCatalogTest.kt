package com.truckie1.app.routing

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LiveValhallaPathRouter
import com.truckie1.routing.StubPathRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/valhalla_optimized_route.feature — flag + live wiring.
 */
class ValhallaOptimizedCatalogTest {

    @Test
    fun flagKeyAndDefaultOffUntilSeeded() {
        assertEquals("ff_valhalla_optimized", FlagKeys.VALHALLA_OPTIMIZED)
        assertEquals(FlagKeys.VALHALLA_OPTIMIZED, ValhallaOptimizedCatalog.FLAG_KEY)
        assertTrue(ValhallaOptimizedCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertFalse(ValhallaOptimizedCatalog.DEFAULT_ENABLED)
        val flags = LocalFeatureFlags()
        assertFalse(ValhallaOptimizedCatalog.isEnabled(flags))
        ValhallaOptimizedCatalog.setEnabled(flags, true)
        assertTrue(ValhallaOptimizedCatalog.isEnabled(flags))
    }

    @Test
    fun optimizedTourRouterOnlyWhenFlagOnAndLiveValhalla() {
        val flags = LocalFeatureFlags()
        val live = LiveValhallaPathRouter(
            baseUrl = "https://valhalla1.openstreetmap.de",
            httpClient = { _, _, _ -> error("unused") },
        )
        assertNull(ValhallaOptimizedCatalog.optimizedTourRouter(flags, live))
        ValhallaOptimizedCatalog.setEnabled(flags, true)
        assertNotNull(ValhallaOptimizedCatalog.optimizedTourRouter(flags, live))
        assertNull(ValhallaOptimizedCatalog.optimizedTourRouter(flags, StubPathRouter()))
    }
}
