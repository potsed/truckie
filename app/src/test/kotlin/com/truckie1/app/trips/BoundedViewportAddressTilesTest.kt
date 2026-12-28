package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/bounded_viewport_address_tiles.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BoundedViewportAddressTilesTest {

    private val catalog = AddressTileCatalogJson.parse(TiledAddressPackCatalogTest.FIXTURE_MANIFEST)

    private val boundedOn = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.TILED_ADDRESS_PACKS to true,
            FlagKeys.BOUNDED_VIEWPORT_ADDRESS_TILES to true,
        ),
    )

    private val boundedOff = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.TILED_ADDRESS_PACKS to true,
            FlagKeys.BOUNDED_VIEWPORT_ADDRESS_TILES to false,
        ),
    )

    @Test
    fun flagKeyAndCatalogDefaultsOn() {
        assertEquals("ff_bounded_viewport_address_tiles", FlagKeys.BOUNDED_VIEWPORT_ADDRESS_TILES)
        assertEquals(FlagKeys.BOUNDED_VIEWPORT_ADDRESS_TILES, BoundedViewportAddressTiles.FLAG_KEY)
        assertTrue(BoundedViewportAddressTiles.DEFAULT_ENABLED)
        val flags = LocalFeatureFlags()
        assertFalse(BoundedViewportAddressTiles.isEnabled(flags))
        BoundedViewportAddressTiles.seedDefault(flags)
        assertTrue(BoundedViewportAddressTiles.isEnabled(flags))
    }

    @Test
    fun australiaViewportRequestsNoTilesWhenFlagOn() {
        val requested = BoundedViewportAddressTiles.tileIdsToRequest(
            flags = boundedOn,
            catalog = catalog,
            installedTileIds = setOf("g50_37_81"),
            minLat = AUSTRALIA_MIN_LAT,
            minLon = AUSTRALIA_MIN_LON,
            maxLat = AUSTRALIA_MAX_LAT,
            maxLon = AUSTRALIA_MAX_LON,
        )
        assertTrue(requested.isEmpty())
        assertTrue(
            AddressTileSelector.tilesInViewport(
                catalog = catalog,
                minLat = AUSTRALIA_MIN_LAT,
                minLon = AUSTRALIA_MIN_LON,
                maxLat = AUSTRALIA_MAX_LAT,
                maxLon = AUSTRALIA_MAX_LON,
            ).size >= 2,
        )
    }

    @Test
    fun widePanRequestsNoTilesWhenFlagOn() {
        val requested = BoundedViewportAddressTiles.tileIdsToRequest(
            flags = boundedOn,
            catalog = catalog,
            installedTileIds = emptySet(),
            minLat = -35.5,
            minLon = 148.7,
            maxLat = -27.0,
            maxLon = 153.4,
        )
        assertTrue(BoundedViewportAddressTiles.isWideViewport(-35.5, 148.7, -27.0, 153.4))
        assertTrue(requested.isEmpty())
    }

    @Test
    fun nearbyPanStillRequestsMissingViewportTiles() {
        val requested = BoundedViewportAddressTiles.tileIdsToRequest(
            flags = boundedOn,
            catalog = catalog,
            installedTileIds = setOf("g50_37_81"),
            minLat = -35.4,
            minLon = 148.9,
            maxLat = -35.1,
            maxLon = 149.2,
        )
        assertFalse(BoundedViewportAddressTiles.isWideViewport(-35.4, 148.9, -35.1, 149.2))
        assertEquals(listOf("g50_19_73"), requested)
    }

    @Test
    fun flagOffKeepsWideViewportTileRequests() {
        val requested = BoundedViewportAddressTiles.tileIdsToRequest(
            flags = boundedOff,
            catalog = catalog,
            installedTileIds = setOf("g50_37_81"),
            minLat = AUSTRALIA_MIN_LAT,
            minLon = AUSTRALIA_MIN_LON,
            maxLat = AUSTRALIA_MAX_LAT,
            maxLon = AUSTRALIA_MAX_LON,
        )
        assertEquals(listOf("g50_19_73"), requested)
    }

    @Test
    fun firstRunPlannerStillUses250KmDisk() {
        val plan = TiledAddressPackPlanner.planFirstRun(
            flags = boundedOn,
            catalog = catalog,
            location = NearestAddressPackCatalog.DEFAULT_LOCATION,
            catalogAvailable = true,
        )
        assertTrue(plan.useTiles)
        assertTrue(plan.tileIds.isNotEmpty())
        assertFalse(plan.tileIds.contains("QLD"))
        val firstRun = AddressTileSelector.firstRunTiles(
            catalog,
            NearestAddressPackCatalog.DEFAULT_LOCATION,
        )
        assertEquals(firstRun.map { it.tileId }, plan.tileIds)
    }

    @Test
    fun routeCorridorStillSelectsMissingTiles() {
        val missing = AddressTileSelector.missingTiles(
            needed = AddressTileSelector.tilesAlongCorridor(
                catalog = catalog,
                points = listOf(
                    GeoPoint(-27.4698, 153.0251),
                    GeoPoint(-35.19573227, 149.02416681),
                ),
                corridorKm = TiledAddressPackCatalog.CORRIDOR_KM,
            ),
            installedTileIds = setOf("g50_37_81"),
        )
        assertTrue(missing.any { it.tileId == "g50_19_73" })
    }

    @Test
    fun travelStillSelectsMissingTilesAroundNewLocation() {
        val missing = AddressTileSelector.missingTiles(
            needed = AddressTileSelector.firstRunTiles(
                catalog = catalog,
                location = GeoPoint(-35.19573227, 149.02416681),
            ),
            installedTileIds = setOf("g50_37_81"),
        )
        assertTrue(missing.any { it.tileId == "g50_19_73" })
    }

    @Test
    fun missingVerifiedAddressStillNamesCoveringTile() {
        val suggestion = AddressSuggestion(
            label = "19 Westall Place Dunlop ACT 2615",
            placeId = "GAACT714848679",
            latitude = -35.19573227,
            longitude = 149.02416681,
        )
        val missing = MissingAddressPackPrompt.missingTileForSuggestion(
            suggestion = suggestion,
            catalog = catalog,
            installedTileIds = setOf("g50_37_81"),
            flags = boundedOn,
        )
        assertEquals("g50_19_73", missing)
    }

    companion object {
        const val AUSTRALIA_MIN_LAT: Double = -44.0
        const val AUSTRALIA_MIN_LON: Double = 112.0
        const val AUSTRALIA_MAX_LAT: Double = -10.0
        const val AUSTRALIA_MAX_LON: Double = 154.0
    }
}
