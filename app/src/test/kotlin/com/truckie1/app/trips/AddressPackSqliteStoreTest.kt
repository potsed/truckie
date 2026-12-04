package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Gherkin: features/owned_au_address_pack.feature — ATNA-146 SQLite derived index.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackSqliteStoreTest {

    @Test
    fun importStateJsonAndSuggestKallangurU21() {
        val context = RuntimeEnvironment.getApplication()
        val store = AddressPackSqliteStore(context, dbName = "gnaf_test_${System.nanoTime()}.db")
        val json = """
            {
              "manifest": {
                "region": "QLD",
                "version": "1.0.0",
                "generatedAt": "2026-12-04",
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
                  "precision": "unit",
                  "source": {
                    "name": "Geoscape G-NAF",
                    "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                    "retrievedAt": "2026-12-04"
                  }
                }
              ]
            }
        """.trimIndent().toByteArray()

        val count = store.importStateJson("QLD", "1.0.0", json)
        assertEquals(1, count)
        assertEquals("1.0.0", store.stateVersion("QLD"))
        assertTrue(store.importedStates().contains("QLD"))

        val hits = store.suggest("U21 1-31 Elsie Street Kallangur")
        assertTrue(hits.isNotEmpty())
        assertEquals("GAQLD163067541", hits.first().placeId)
        assertEquals(-27.25532783, hits.first().latitude!!, 1e-8)
        assertEquals(AddressPackIndex.SOURCE_ID, hits.first().source)
        store.close()
    }
}
