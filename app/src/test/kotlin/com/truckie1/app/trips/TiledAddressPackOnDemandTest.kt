package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/tiled_address_pack_ondemand.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TiledAddressPackOnDemandTest {

    private val catalog = AddressTileCatalogJson.parse(TiledAddressPackCatalogTest.FIXTURE_MANIFEST)

    private val tiledOn = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.TILED_ADDRESS_PACKS to true,
            FlagKeys.NEAREST_ADDRESS_PACK_ONLY to true,
        ),
    )

    private val tiledOff = LocalFeatureFlags(
        mapOf(
            FlagKeys.OWNED_ADDRESS_PACK to true,
            FlagKeys.TILED_ADDRESS_PACKS to false,
            FlagKeys.NEAREST_ADDRESS_PACK_ONLY to true,
        ),
    )

    @Test
    fun firstRunRequestsRadiusTilesNotWholeStates() {
        val plan = TiledAddressPackPlanner.planFirstRun(
            flags = tiledOn,
            catalog = catalog,
            location = NearestAddressPackCatalog.DEFAULT_LOCATION,
            catalogAvailable = true,
        )
        assertTrue(plan.useTiles)
        assertTrue(plan.tileIds.isNotEmpty())
        assertFalse(plan.tileIds.contains("QLD"))
        assertTrue(plan.stateSpecs.isEmpty())
    }

    @Test
    fun flagOffOrMissingCatalogKeepsStatePacks() {
        val off = TiledAddressPackPlanner.planFirstRun(
            flags = tiledOff,
            catalog = catalog,
            location = NearestAddressPackCatalog.DEFAULT_LOCATION,
            catalogAvailable = true,
        )
        assertFalse(off.useTiles)
        assertTrue(off.stateSpecs.isNotEmpty())

        val missing = TiledAddressPackPlanner.planFirstRun(
            flags = tiledOn,
            catalog = null,
            location = NearestAddressPackCatalog.DEFAULT_LOCATION,
            catalogAvailable = false,
        )
        assertFalse(missing.useTiles)
        assertTrue(missing.stateSpecs.isNotEmpty())
    }

    @Test
    fun routeCorridorRequestsMissingTiles() {
        val installed = setOf("g50_37_81")
        val missing = AddressTileSelector.missingTiles(
            needed = AddressTileSelector.tilesAlongCorridor(
                catalog = catalog,
                points = listOf(
                    GeoPoint(-27.4698, 153.0251),
                    GeoPoint(-35.19573227, 149.02416681),
                ),
                corridorKm = TiledAddressPackCatalog.CORRIDOR_KM,
            ),
            installedTileIds = installed,
        )
        assertTrue(missing.any { it.tileId == "g50_19_73" })
        assertFalse(missing.any { it.tileId == "g50_37_81" })
    }

    @Test
    fun travelRequestsMissingTilesAroundNewLocation() {
        val missing = AddressTileSelector.missingTiles(
            needed = AddressTileSelector.firstRunTiles(
                catalog = catalog,
                location = GeoPoint(-35.19573227, 149.02416681),
            ),
            installedTileIds = setOf("g50_37_81"),
        )
        assertTrue(missing.any { it.tileId == "g50_19_73" })
        assertFalse(missing.any { it.tileId == "g50_37_81" })
    }

    @Test
    fun panRequestsMissingViewportTiles() {
        val missing = AddressTileSelector.missingTiles(
            needed = AddressTileSelector.tilesInViewport(
                catalog = catalog,
                minLat = -35.4,
                minLon = 148.9,
                maxLat = -35.1,
                maxLon = 149.2,
            ),
            installedTileIds = setOf("g50_37_81"),
        )
        assertEquals(listOf("g50_19_73"), missing.map { it.tileId })
    }

    @Test
    fun missingTilePromptUsesTileIdWhenTiledFlagOn() {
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
            flags = tiledOn,
        )
        assertEquals("g50_19_73", missing)
        assertNull(
            MissingAddressPackPrompt.missingTileForSuggestion(
                suggestion = suggestion,
                catalog = catalog,
                installedTileIds = setOf("g50_37_81"),
                flags = tiledOff,
            ),
        )
    }
}
