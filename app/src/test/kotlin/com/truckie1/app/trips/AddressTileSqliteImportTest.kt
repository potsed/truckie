package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Gherkin: features/tiled_address_pack_import.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressTileSqliteImportTest {

    @Test
    fun importTwoTilesKeepsBothSearchableAndReimportDoesNotWipePeer() {
        val context = RuntimeEnvironment.getApplication()
        val store = AddressPackSqliteStore(context, dbName = "gnaf_tile_${System.nanoTime()}.db")
        store.importTileJson(tileId = TILE_A, version = "1.0.0", json = tileAJson())
        store.importTileJson(tileId = TILE_B, version = "1.0.0", json = tileBJson())

        assertTrue(store.suggest("Elsie", limit = 5).any { it.placeId == "GAQLD163067541" })
        assertTrue(store.suggest("Westall", limit = 5).any { it.placeId == "GAACT714848679" })
        assertEquals("1.0.0", store.tileVersion(TILE_A))
        assertEquals("1.0.0", store.tileVersion(TILE_B))

        store.importTileJson(tileId = TILE_A, version = "1.0.1", json = tileAJson(version = "1.0.1"))
        assertTrue(store.suggest("Westall", limit = 5).any { it.placeId == "GAACT714848679" })
        assertEquals("1.0.1", store.tileVersion(TILE_A))
        assertEquals("1.0.0", store.tileVersion(TILE_B))
        store.close()
    }

    @Test
    fun plannedTilesReadyRequiresEveryMatchingVersion() {
        val planned = listOf(TILE_A, TILE_B)
        assertFalse(
            AddressTileReadiness.plannedTilesReady(
                plannedTileIds = planned,
                completedVersions = mapOf(TILE_A to "1.0.0"),
                targetVersion = "1.0.0",
            ),
        )
        assertTrue(
            AddressTileReadiness.plannedTilesReady(
                plannedTileIds = planned,
                completedVersions = mapOf(TILE_A to "1.0.0", TILE_B to "1.0.0"),
                targetVersion = "1.0.0",
            ),
        )
    }

    @Test
    fun sha256MismatchRejectsPayload() {
        val bytes = "tile-bytes".toByteArray()
        val good = AddressTileIntegrity.sha256Hex(bytes)
        assertTrue(AddressTileIntegrity.matches(bytes, good))
        assertFalse(AddressTileIntegrity.matches(bytes, "0".repeat(64)))
    }

    companion object {
        const val TILE_A: String = "g50_37_81"
        const val TILE_B: String = "g50_19_73"

        fun tileAJson(version: String = "1.0.0"): ByteArray = """
            {
              "manifest": {
                "region": "$TILE_A",
                "tileId": "$TILE_A",
                "version": "$version",
                "schemaVersion": 1,
                "recordCount": 1,
                "source": {
                  "name": "Geoscape G-NAF",
                  "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                  "retrievedAt": "2026-12-04"
                }
              },
              "addresses": [
                {
                  "id": "GAQLD163067541",
                  "lat": -27.25532783,
                  "lon": 152.99620218,
                  "formatted": "U21 1-31 Elsie Street Kallangur QLD 4503",
                  "unit": "21",
                  "number": "1-31",
                  "street": "Elsie Street",
                  "locality": "Kallangur",
                  "state": "QLD",
                  "postcode": "4503",
                  "precision": "unit"
                }
              ]
            }
        """.trimIndent().toByteArray()

        fun tileBJson(): ByteArray = """
            {
              "manifest": {
                "region": "$TILE_B",
                "tileId": "$TILE_B",
                "version": "1.0.0",
                "schemaVersion": 1,
                "recordCount": 1,
                "source": {
                  "name": "Geoscape G-NAF",
                  "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                  "retrievedAt": "2026-12-04"
                }
              },
              "addresses": [
                {
                  "id": "GAACT714848679",
                  "lat": -35.19573227,
                  "lon": 149.02416681,
                  "formatted": "19 Westall Place Dunlop ACT 2615",
                  "number": "19",
                  "street": "Westall Place",
                  "locality": "Dunlop",
                  "state": "ACT",
                  "postcode": "2615",
                  "precision": "house"
                }
              ]
            }
        """.trimIndent().toByteArray()
    }
}
