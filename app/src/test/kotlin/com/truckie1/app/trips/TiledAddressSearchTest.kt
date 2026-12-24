package com.truckie1.app.trips

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Gherkin: features/tiled_address_search.feature — search imported G-NAF tiles
 * even when tile import wrote tile_meta and left state_meta empty.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TiledAddressSearchTest {

    private val streetCentroid = AddressSuggestion(
        label = "Elsie Street, Brisbane, Queensland, 4503, Australia",
        placeId = "street",
        latitude = -27.2543388,
        longitude = 152.9958419,
        precision = AddressPrecision.STREET,
        source = "nominatim",
    )

    @Test
    fun importedTilePremiseIsFoundWhenStateMetaIsEmpty() = runBlocking {
        val store = openStore()
        store.importTileJson(
            tileId = AddressTileSqliteImportTest.TILE_A,
            version = "1.0.0",
            json = AddressTileSqliteImportTest.tileAJson(),
        )
        assertTrue(store.importedStates().isEmpty())
        assertTrue(store.importedTileIds().contains(AddressTileSqliteImportTest.TILE_A))
        assertTrue(store.hasImportedCoverage())

        val autocomplete = OwnedAddressAutocomplete(
            nominatim = AddressAutocomplete { listOf(streetCentroid) },
            pack = AddressPackIndex(emptyList()),
            sqlite = store,
        )
        val hits = autocomplete.suggest("U21 1-31 Elsie Street Kallangur")
        assertTrue(hits.isNotEmpty())
        assertEquals("GAQLD163067541", hits.first().placeId)
        assertEquals(-27.25532783, hits.first().latitude!!, 1e-8)
        assertTrue(hits.none { it.source == "nominatim" })
        store.close()
    }

    @Test
    fun missAfterTileImportUsesNominatimTypeaheadOnly() = runBlocking {
        val sqlite = object : AddressPackSqliteSuggest {
            override fun suggest(query: String, limit: Int): List<AddressSuggestion> = emptyList()
            override fun importedStates(): Set<String> = emptySet()
            override fun hasImportedCoverage(): Boolean = true
        }
        val bootstrapPremise = AddressPackIndex(
            listOf(
                AddressPackRecord(
                    id = "GAQLD163067541",
                    lat = -27.25532783,
                    lon = 152.99620218,
                    formatted = "U21 1-31 Elsie Street Kallangur QLD 4503",
                    number = "1-31",
                    street = "Elsie Street",
                    locality = "Kallangur",
                    state = "QLD",
                    postcode = "4503",
                    precision = AddressPrecisionLevel.UNIT,
                    source = AddressSource(
                        name = "Geoscape G-NAF",
                        url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                        retrievedAt = "2026-11-28",
                    ),
                    unit = "21",
                    gnafPid = "GAQLD163067541",
                ),
            ),
        )
        val autocomplete = OwnedAddressAutocomplete(
            nominatim = AddressAutocomplete { listOf(streetCentroid) },
            pack = bootstrapPremise,
            sqlite = sqlite,
        )
        val hits = autocomplete.suggest("U21 1-31 Elsie Street Kallangur")
        assertEquals(1, hits.size)
        assertEquals("nominatim", hits.first().source)
    }

    @Test
    fun ftsCatchUpFindsTileRowsMissingFromFts() {
        val store = openStore()
        store.importTileJson(
            tileId = AddressTileSqliteImportTest.TILE_A,
            version = "1.0.0",
            json = AddressTileSqliteImportTest.tileAJson(),
        )
        store.db.execSQL("DELETE FROM addresses_fts")
        assertEquals(0, store.ftsRowCountForTest())
        store.ensureFtsBackfillIfNeeded()
        assertTrue(store.suggest("Elsie", limit = 5).any { it.placeId == "GAQLD163067541" })
        store.close()
    }

    @Test
    fun partialFtsCatchUpFindsTileRowsWhenOtherFtsRowsRemain() {
        val store = openStore()
        store.importTileJson(
            tileId = AddressTileSqliteImportTest.TILE_A,
            version = "1.0.0",
            json = AddressTileSqliteImportTest.tileAJson(),
        )
        store.importTileJson(
            tileId = AddressTileSqliteImportTest.TILE_B,
            version = "1.0.0",
            json = AddressTileSqliteImportTest.tileBJson(),
        )
        store.db.execSQL(
            "DELETE FROM addresses_fts WHERE address_id = ?",
            arrayOf("GAACT714848679"),
        )
        store.ensureFtsBackfillIfNeeded()
        assertTrue(store.suggest("Westall", limit = 5).any { it.placeId == "GAACT714848679" })
        store.close()
    }

    private fun openStore(): AddressPackSqliteStore {
        val context = RuntimeEnvironment.getApplication()
        return AddressPackSqliteStore(context, dbName = "gnaf_tile_search_${System.nanoTime()}.db")
    }
}
