package com.truckie1.app.ui

import com.truckie1.app.routing.ValhallaLiveCatalog
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/route_follow_roads.feature — home sheet degraded signal.
 */
class HomeRoutingGeometryNoticeTest {

    @Test
    fun mapHomeUiStateCarriesDegradedNoticeWhenStubActive() {
        val flags = LocalFeatureFlags()
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, false)
        flags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, true)
        val notice = ValhallaLiveCatalog.homeSheetDegradedNotice(flags)
        assertTrue(notice.isNotBlank())
        val state = MapHomeUiState(
            route = null,
            routingGeometryNotice = notice,
        )
        assertEquals(notice, state.routingGeometryNotice)
        val shown = checkNotNull(state.routingGeometryNotice)
        assertTrue(
            shown.contains("stub", ignoreCase = true) ||
                shown.contains("straight", ignoreCase = true),
        )
    }

    @Test
    fun mapHomeUiStateOmitsNoticeWhenLive() {
        if (ValhallaLiveCatalog.configuredBaseUrl().isNotEmpty()) return
        if (ValhallaLiveCatalog.hasConfiguredApiKey()) return
        val flags = LocalFeatureFlags()
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, true)
        flags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, true)
        assertFalse(ValhallaLiveCatalog.isDegradedStubActive(flags))
        val notice = ValhallaLiveCatalog.homeSheetDegradedNotice(flags).ifBlank { null }
        val state = MapHomeUiState(route = null, routingGeometryNotice = notice)
        assertEquals(null, state.routingGeometryNotice)
    }

    @Test
    fun homeSheetStatusTagIsStable() {
        assertEquals("home_routing_geometry_status", ValhallaLiveCatalog.HOME_SHEET_ROUTING_STATUS_TAG)
    }
}
