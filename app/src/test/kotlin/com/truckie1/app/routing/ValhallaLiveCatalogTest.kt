package com.truckie1.app.routing

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/route_follow_roads.feature — Valhalla live catalog. */
class ValhallaLiveCatalogTest {

    @Test
    fun flagKeyAndSelectUserDefaults() {
        assertEquals("ff_valhalla_live", FlagKeys.VALHALLA_LIVE)
        assertEquals(FlagKeys.VALHALLA_LIVE, ValhallaLiveCatalog.FLAG_KEY)
        assertTrue(ValhallaLiveCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertFalse(ValhallaLiveCatalog.DEFAULT_ENABLED)
        assertTrue(ValhallaLiveCatalog.prefersLivePathRouterForDetours)
        assertTrue(ValhallaLiveCatalog.stubIsDegradedFallbackOnly)
        assertEquals(
            "https://api.simplerouting.io/valhalla",
            ValhallaLiveCatalog.SIMPLE_ROUTING_DEFAULT_BASE_URL,
        )
        assertEquals(
            "https://valhalla1.openstreetmap.de",
            ValhallaLiveCatalog.FOSSGIS_PUBLIC_BASE_URL,
        )
        assertTrue(ValhallaLiveCatalog.usesPublicInterimWhenUnconfigured)
    }

    @Test
    fun unconfiguredEffectiveBaseUrlDefaultsToFossgisPublicInterim() {
        // BuildConfig secrets empty in this environment → FOSSGIS AU interim.
        if (ValhallaLiveCatalog.configuredBaseUrl().isNotEmpty()) return
        if (ValhallaLiveCatalog.hasConfiguredApiKey()) return
        assertEquals(
            ValhallaLiveCatalog.FOSSGIS_PUBLIC_BASE_URL,
            ValhallaLiveCatalog.effectiveBaseUrl(),
        )
        assertTrue(ValhallaLiveCatalog.isPublicInterim())
        assertTrue(ValhallaLiveCatalog.isHostedInterim())
    }

    @Test
    fun liveFlagsWithPublicInterimFollowRoadNetwork() {
        if (ValhallaLiveCatalog.configuredBaseUrl().isNotEmpty()) return
        if (ValhallaLiveCatalog.hasConfiguredApiKey()) return
        val flags = LocalFeatureFlags()
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, true)
        flags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, true)
        assertTrue(ValhallaLiveCatalog.isLivePathRouterActive(flags))
        assertTrue(ValhallaLiveCatalog.followsRoadNetwork(flags))
        assertFalse(ValhallaLiveCatalog.isDegradedStubActive(flags))
        val status = ValhallaLiveCatalog.routingGeometryStatus(flags)
        assertTrue(
            status.contains("road network", ignoreCase = true) ||
                status.contains("FOSSGIS", ignoreCase = true) ||
                status.contains("public interim", ignoreCase = true),
        )
        assertFalse(status.contains("degraded", ignoreCase = true))
    }

    @Test
    fun flagOffUsesDegradedStubWithClearNotice() {
        val flags = LocalFeatureFlags()
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, false)
        flags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, true)
        assertTrue(ValhallaLiveCatalog.isDegradedStubActive(flags))
        val missing = ValhallaLiveCatalog.missingForLiveRouting(flags)
        assertTrue(missing.contains("ff_valhalla_live"))
        val status = ValhallaLiveCatalog.routingGeometryStatus(flags)
        assertTrue(status.contains("degraded", ignoreCase = true) || status.contains("stub", ignoreCase = true))
        val home = ValhallaLiveCatalog.homeSheetDegradedNotice(flags)
        assertTrue(home.isNotBlank())
        assertTrue(home.contains("straight", ignoreCase = true) || home.contains("stub", ignoreCase = true))
    }

    @Test
    fun asyncOffBlocksLiveEvenWithPublicInterim() {
        val flags = LocalFeatureFlags()
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, true)
        flags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, false)
        assertTrue(ValhallaLiveCatalog.isDegradedStubActive(flags))
        val missing = ValhallaLiveCatalog.missingForLiveRouting(flags)
        assertTrue(missing.contains("ff_async_routing_io"))
    }

    @Test
    fun selfHostedSwapStepsDocumentCutover() {
        val steps = ValhallaLiveCatalog.selfHostedSwapSteps()
        assertTrue(steps.size >= 3)
        assertTrue(steps.any { it.contains("tiles", ignoreCase = true) })
        assertTrue(steps.any { it.contains("VALHALLA_BASE_URL") })
        assertTrue(steps.any { it.contains("VALHALLA_API_KEY") })
        assertTrue(steps.any { it.contains("oci-valhalla") || it.contains("infra/") })
        assertEquals(
            OciValhallaHostCatalog.STACK_PATH,
            ValhallaLiveCatalog.ociHostStackPath,
        )
        assertTrue(
            ValhallaLiveCatalog.dogfoodAuCoverageNotes().any {
                it.contains("FOSSGIS", ignoreCase = true) ||
                    it.contains("openstreetmap.de", ignoreCase = true)
            },
        )
        assertTrue(
            ValhallaLiveCatalog.dogfoodAuCoverageNotes().any {
                it.contains("Simple Routing", ignoreCase = true) ||
                    it.contains("simplerouting", ignoreCase = true)
            },
        )
    }

    @Test
    fun homeSheetNoticeBlankWhenLive() {
        if (ValhallaLiveCatalog.configuredBaseUrl().isNotEmpty()) return
        if (ValhallaLiveCatalog.hasConfiguredApiKey()) return
        val flags = LocalFeatureFlags()
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, true)
        flags.setEnabled(FlagKeys.ASYNC_ROUTING_IO, true)
        assertEquals("", ValhallaLiveCatalog.homeSheetDegradedNotice(flags))
    }
}
