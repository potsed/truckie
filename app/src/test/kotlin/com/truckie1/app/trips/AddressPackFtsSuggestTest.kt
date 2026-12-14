package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import kotlin.system.measureNanoTime

/**
 * Project Butter — FTS suggest path + latency harness.
 * Gherkin: features/butter_address_pack_fts.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackFtsSuggestTest {

    @Test
    fun ftsEnabledStoreResolvesKallangurViaFts() {
        val store = openStore(ftsEnabled = true)
        try {
            assertTrue(store.isFtsEnabled())
            store.importStateJson("QLD", "1.0.0", kallangurJson())
            val hits = store.suggest("U21 1-31 Elsie Street Kallangur")
            assertTrue(hits.isNotEmpty())
            assertEquals("GAQLD163067541", hits.first().placeId)
            assertEquals(AddressPackIndex.SOURCE_ID, hits.first().source)
        } finally {
            store.close()
        }
    }

    @Test
    fun ftsDisabledStoreUsesLikePathStillResolvesKallangur() {
        val store = openStore(ftsEnabled = false)
        try {
            assertFalse(store.isFtsEnabled())
            store.importStateJson("QLD", "1.0.0", kallangurJson())
            val hits = store.suggest("U21 1-31 Elsie Street Kallangur")
            assertTrue(hits.isNotEmpty())
            assertEquals("GAQLD163067541", hits.first().placeId)
        } finally {
            store.close()
        }
    }

    @Test
    fun finishedStateSearchableWhileSecondStateImportsWithFts() {
        val store = openStore(ftsEnabled = true)
        try {
            store.importStateJson("QLD", "1.0.0", kallangurJson())
            assertTrue(store.importedStates().contains("QLD"))
            assertTrue(store.suggest("Elsie Street Kallangur").isNotEmpty())

            // Cooperative pass: import NSW in chunks; QLD must stay searchable.
            val nswJson = syntheticStateJson(state = "NSW", count = 200, version = "1.0.0")
            store.importStateJson(
                state = "NSW",
                version = "1.0.0",
                input = ByteArrayInputStream(nswJson),
                commitEveryRows = 50,
                maxRowsThisPass = 50,
            )
            assertTrue(
                "QLD finished state must stay searchable mid-import",
                store.suggest("Elsie Kallangur").isNotEmpty(),
            )
            assertTrue(store.importedStates().contains("QLD"))
            assertFalse(store.importedStates().contains("NSW"))
        } finally {
            store.close()
        }
    }

    @Test
    fun ftsSuggestP50WithinButterBudgetOnMultiStateHarness() {
        val store = openStore(ftsEnabled = true)
        try {
            val perState = AddressPackFtsCatalog.LATENCY_HARNESS_ROW_COUNT / 2
            store.importStateJson(
                "QLD",
                "1.0.0",
                syntheticStateJson("QLD", perState, seedStreet = "Elsie"),
            )
            store.importStateJson(
                "NSW",
                "1.0.0",
                syntheticStateJson("NSW", perState, seedStreet = "George"),
            )
            // Mid-pack QLD needle — locality Suburb1234 is unique among synthetic rows.
            val needleLocality = "Suburb1234"
            val samples = mutableListOf<Long>()
            repeat(12) {
                val nanos = measureNanoTime {
                    val hits = store.suggest("Elsie Street $needleLocality")
                    assertTrue(hits.isNotEmpty())
                    assertTrue(hits.any { it.label.contains(needleLocality) })
                }
                samples += nanos / 1_000_000L
            }
            val sorted = samples.sorted()
            val p50 = sorted[sorted.size / 2]
            assertTrue(
                "FTS suggest P50 ${p50}ms must be ≤ ${AddressPackFtsCatalog.SUGGEST_P50_BUDGET_MS}ms " +
                    "(samples=$samples)",
                p50 <= AddressPackFtsCatalog.SUGGEST_P50_BUDGET_MS,
            )
        } finally {
            store.close()
        }
    }

    private fun openStore(ftsEnabled: Boolean): AddressPackSqliteStore =
        AddressPackSqliteStore(
            context = RuntimeEnvironment.getApplication(),
            dbName = "butter_fts_${ftsEnabled}_${System.nanoTime()}.db",
            ftsEnabled = ftsEnabled,
        )

    private fun kallangurJson(): ByteArray = """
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

    private fun syntheticStateJson(
        state: String,
        count: Int,
        version: String = "1.0.0",
        seedStreet: String = "Sample",
    ): ByteArray {
        val rows = buildString {
            repeat(count) { i ->
                if (i > 0) append(',')
                append(
                    """
                    {
                      "id": "GA${state}${i.toString().padStart(8, '0')}",
                      "lat": ${-28.0 - (i % 100) * 0.001},
                      "lon": ${150.0 + (i % 100) * 0.001},
                      "formatted": "$i $seedStreet Street Suburb$i $state 4000",
                      "number": "$i",
                      "street": "$seedStreet Street",
                      "locality": "Suburb$i",
                      "state": "$state",
                      "postcode": "4000",
                      "precision": "house",
                      "source": {
                        "name": "Geoscape G-NAF",
                        "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                        "retrievedAt": "2026-12-04"
                      }
                    }
                    """.trimIndent(),
                )
            }
        }
        return """
            {
              "manifest": {
                "region": "$state",
                "version": "$version",
                "generatedAt": "2026-12-04",
                "schemaVersion": 1,
                "recordCount": $count,
                "source": {
                  "name": "Geoscape G-NAF",
                  "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                  "retrievedAt": "2026-12-04"
                }
              },
              "addresses": [$rows]
            }
        """.trimIndent().toByteArray()
    }
}
