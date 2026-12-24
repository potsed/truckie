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
 * Gherkin: features/tiled_address_pack_catalog.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TiledAddressPackCatalogTest {

    @Test
    fun flagKeyAndGridConstants() {
        assertEquals(FlagKeys.TILED_ADDRESS_PACKS, TiledAddressPackCatalog.FLAG_KEY)
        assertEquals("ff_tiled_address_packs", TiledAddressPackCatalog.FLAG_KEY)
        assertEquals(50.0, TiledAddressPackCatalog.TILE_KM, 0.0)
        assertEquals(250.0, TiledAddressPackCatalog.RADIUS_KM, 0.0)
        assertEquals(30.0, TiledAddressPackCatalog.CORRIDOR_KM, 0.0)
        assertTrue(TiledAddressPackCatalog.DEFAULT_ENABLED)
    }

    @Test
    fun seedDefaultEnablesFlagWithoutClobberingOverride() {
        val flags = LocalFeatureFlags()
        TiledAddressPackCatalog.seedDefault(flags)
        assertTrue(TiledAddressPackCatalog.isEnabled(flags))

        val off = LocalFeatureFlags(mapOf(FlagKeys.TILED_ADDRESS_PACKS to false))
        TiledAddressPackCatalog.seedDefault(off)
        assertFalse(TiledAddressPackCatalog.isEnabled(off))
    }

    @Test
    fun kallangurAndCanberraLandInDifferentStableTiles() {
        val kallangur = AddressTileGrid.tileIdFor(-27.25532783, 152.99620218)
        val canberra = AddressTileGrid.tileIdFor(-35.19573227, 149.02416681)
        assertEquals(kallangur, AddressTileGrid.tileIdFor(-27.25532783, 152.99620218))
        assertTrue(kallangur.startsWith("g50_"))
        assertTrue(canberra.startsWith("g50_"))
        assertTrue(kallangur != canberra)
    }

    @Test
    fun catalogParseKeepsLicenceAndOmitsRegionNames() {
        val catalog = AddressTileCatalogJson.parse(FIXTURE_MANIFEST)
        assertEquals("1.0.0", catalog.version)
        assertEquals("grid-50km", catalog.tileScheme)
        assertTrue(catalog.licence.contains("G-NAF"))
        assertEquals(2, catalog.tiles.size)
        val first = catalog.tiles.first()
        assertTrue(first.tileId.startsWith("g50_"))
        assertTrue((first.bytes ?: 0L) > 0L)
        assertEquals(64, first.sha256.length)
        assertTrue(first.url.contains(first.tileId))
        assertTrue(first.recordCount > 0)
    }

    companion object {
        const val FIXTURE_MANIFEST: String = """
            {
              "version": "1.0.0",
              "tileScheme": "grid-50km",
              "tileKm": 50,
              "licence": "CC-BY 4.0 (G-NAF EULA — no bulk mail sending)",
              "gnafRelease": "G-NAF November 2026",
              "source": {
                "name": "Geoscape G-NAF",
                "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc"
              },
              "tiles": [
                {
                  "tileId": "g50_37_81",
                  "minLat": -27.381243262666185,
                  "minLon": 152.8320271507291,
                  "maxLat": -26.932087675171,
                  "maxLon": 153.33612625135538,
                  "version": "1.0.0",
                  "url": "https://example.test/g50_37_81-gnaf-1.0.0.json.gz",
                  "bytes": 1200,
                  "sha256": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                  "recordCount": 2
                },
                {
                  "tileId": "g50_19_73",
                  "minLat": -35.46604383758534,
                  "minLon": 148.7992343457188,
                  "maxLat": -35.01688825008983,
                  "maxLon": 149.30333344634508,
                  "version": "1.0.0",
                  "url": "https://example.test/g50_19_73-gnaf-1.0.0.json.gz",
                  "bytes": 800,
                  "sha256": "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                  "recordCount": 1
                }
              ]
            }
        """
    }
}
