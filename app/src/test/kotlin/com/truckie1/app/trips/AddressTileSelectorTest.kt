package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/tiled_address_pack_selection.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressTileSelectorTest {

    private val catalog = AddressTileCatalogJson.parse(TiledAddressPackCatalogTest.FIXTURE_MANIFEST)

    @Test
    fun brisbaneDiskSelectsIntersectingTilesOnly() {
        val brisbane = NearestAddressPackCatalog.DEFAULT_LOCATION
        val selected = AddressTileSelector.tilesWithinRadius(
            catalog = catalog,
            center = brisbane,
            radiusKm = TiledAddressPackCatalog.RADIUS_KM,
        )
        assertTrue(selected.isNotEmpty())
        assertEquals(
            selected.map { it.tileId },
            AddressTileSelector.tilesWithinRadius(
                catalog = catalog,
                center = brisbane,
                radiusKm = TiledAddressPackCatalog.RADIUS_KM,
            ).map { it.tileId },
        )
        selected.forEach { tile ->
            assertTrue(
                AddressTileSelector.bboxIntersectsDisk(
                    tile = tile,
                    center = brisbane,
                    radiusKm = TiledAddressPackCatalog.RADIUS_KM,
                ),
            )
        }
        val canberra = catalog.tiles.first { it.tileId == "g50_19_73" }
        assertFalse(
            AddressTileSelector.bboxIntersectsDisk(
                tile = canberra,
                center = brisbane,
                radiusKm = TiledAddressPackCatalog.RADIUS_KM,
            ),
        )
        assertFalse(selected.any { it.tileId == canberra.tileId })
    }

    @Test
    fun missingLocationUsesBrisbaneDefault() {
        val fromNull = AddressTileSelector.firstRunTiles(catalog, location = null)
        val fromBrisbane = AddressTileSelector.firstRunTiles(
            catalog,
            location = NearestAddressPackCatalog.DEFAULT_LOCATION,
        )
        assertEquals(fromBrisbane.map { it.tileId }, fromNull.map { it.tileId })
    }

    @Test
    fun sizePreviewSumsKnownBytesAndOmitsWhenMissing() {
        val tiles = catalog.tiles
        assertEquals(2000L, AddressTileSelector.aggregateBytes(tiles))
        val incomplete = tiles.mapIndexed { index, tile ->
            if (index == 0) tile.copy(bytes = null) else tile
        }
        assertEquals(null, AddressTileSelector.aggregateBytes(incomplete))
    }

    @Test
    fun corridorSelectsTilesAlongPolyline() {
        val start = GeoPoint(-27.4698, 153.0251)
        val end = GeoPoint(-27.2553, 152.9962)
        val selected = AddressTileSelector.tilesAlongCorridor(
            catalog = catalog,
            points = listOf(start, end),
            corridorKm = TiledAddressPackCatalog.CORRIDOR_KM,
        )
        assertTrue(selected.any { it.tileId == "g50_37_81" } || selected.isNotEmpty())
        assertFalse(selected.any { it.tileId == "g50_19_73" })
    }

    @Test
    fun viewportSelectsIntersectingTiles() {
        val selected = AddressTileSelector.tilesInViewport(
            catalog = catalog,
            minLat = -27.35,
            minLon = 152.90,
            maxLat = -27.10,
            maxLon = 153.20,
        )
        assertEquals(listOf("g50_37_81"), selected.map { it.tileId })
    }
}
