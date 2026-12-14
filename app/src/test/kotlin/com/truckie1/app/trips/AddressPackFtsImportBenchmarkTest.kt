package com.truckie1.app.trips

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.system.measureNanoTime

/**
 * Project Butter — before/after import-time cost of FTS maintenance.
 *
 * Before (#126 initial): per-row DELETE+INSERT into addresses_fts during insertBatch.
 * After: address inserts only; bulk FTS flush at checkpoints / finish.
 *
 * Gherkin: features/butter_address_pack_fts.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackFtsImportBenchmarkTest {

    @Test
    fun bulkFtsFlushIsFasterThanPerRowFtsDuringImport() {
        assertTrue(AddressPackFtsCatalog.flushesFtsInBulkAtCheckpoints)
        val rows = AddressPackFtsCatalog.IMPORT_BENCHMARK_ROW_COUNT
        val json = syntheticPack("QLD", rows)

        val perRowMs = importWithPerRowFts(json, rows)
        val bulkMs = importWithBulkFts(json)

        // Bulk must beat the legacy per-row path (allow noise floor on tiny JVMs).
        assertTrue(
            "bulk FTS import (${bulkMs}ms) must be faster than per-row FTS (${perRowMs}ms)",
            bulkMs < perRowMs,
        )
        // Soft budget: bulk should not be dramatically worse than addresses-only baseline.
        val baselineMs = importAddressesOnly(json)
        assertTrue(
            "bulk FTS (${bulkMs}ms) should stay under 4× addresses-only baseline (${baselineMs}ms)",
            bulkMs <= baselineMs * 4 + 50,
        )
    }

    @Test
    fun checkpointCallbackFiresDuringBulkImport() {
        val store = AddressPackSqliteStore(
            context = RuntimeEnvironment.getApplication(),
            dbName = "fts_ckpt_cb_${System.nanoTime()}.db",
            ftsEnabled = true,
        )
        try {
            val rows = 1_200
            val seen = mutableListOf<Int>()
            store.importStateJson(
                state = "NSW",
                version = "1.0.0",
                input = java.io.ByteArrayInputStream(syntheticPack("NSW", rows)),
                commitEveryRows = 500,
                onCheckpoint = { seen += it },
            )
            assertTrue("expected checkpoint callbacks, got $seen", seen.isNotEmpty())
            assertTrue(seen.last() >= rows)
            assertTrue(store.suggest("Sample Street Suburb0").isNotEmpty())
        } finally {
            store.close()
        }
    }

    private fun importWithBulkFts(json: ByteArray): Long {
        val store = AddressPackSqliteStore(
            context = RuntimeEnvironment.getApplication(),
            dbName = "fts_bulk_${System.nanoTime()}.db",
            ftsEnabled = true,
        )
        return try {
            measureNanoTime {
                store.importStateJson("QLD", "1.0.0", json)
            } / 1_000_000L
        } finally {
            store.close()
        }
    }

    private fun importAddressesOnly(json: ByteArray): Long {
        val store = AddressPackSqliteStore(
            context = RuntimeEnvironment.getApplication(),
            dbName = "fts_none_${System.nanoTime()}.db",
            ftsEnabled = false,
        )
        return try {
            measureNanoTime {
                store.importStateJson("QLD", "1.0.0", json)
            } / 1_000_000L
        } finally {
            store.close()
        }
    }

    /**
     * Legacy "before" path: after each addresses INSERT, DELETE+INSERT one FTS row.
     * Mirrors the original #126 insertBatch behaviour for timing comparison only.
     */
    private fun importWithPerRowFts(json: ByteArray, expectedRows: Int): Long {
        val ctx = RuntimeEnvironment.getApplication()
        val dbName = "fts_per_row_${System.nanoTime()}.db"
        val db = ctx.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        return try {
            db.execSQL(
                """
                CREATE TABLE addresses (
                  id TEXT PRIMARY KEY NOT NULL,
                  state TEXT NOT NULL,
                  formatted TEXT NOT NULL,
                  number TEXT NOT NULL,
                  street TEXT NOT NULL,
                  locality TEXT NOT NULL,
                  postcode TEXT NOT NULL,
                  unit TEXT,
                  lat REAL NOT NULL,
                  lon REAL NOT NULL,
                  precision TEXT NOT NULL,
                  search TEXT NOT NULL
                )
                """.trimIndent(),
            )
            runCatching {
                db.execSQL(
                    "CREATE VIRTUAL TABLE addresses_fts USING fts4(search, address_id, notindexed=address_id)",
                )
            }
            measureNanoTime {
                val reader = android.util.JsonReader(
                    java.io.InputStreamReader(java.io.ByteArrayInputStream(json), Charsets.UTF_8),
                )
                var count = 0
                reader.beginObject()
                while (reader.hasNext()) {
                    if (reader.nextName() == "addresses") {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            reader.beginObject()
                            var id = ""
                            var search = ""
                            var state = ""
                            var formatted = ""
                            var number = ""
                            var street = ""
                            var locality = ""
                            var postcode = ""
                            var unit: String? = null
                            var lat = 0.0
                            var lon = 0.0
                            var precision = "house"
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "id" -> id = reader.nextString()
                                    "state" -> state = reader.nextString()
                                    "formatted" -> formatted = reader.nextString()
                                    "number" -> number = reader.nextString()
                                    "street" -> street = reader.nextString()
                                    "locality" -> locality = reader.nextString()
                                    "postcode" -> postcode = reader.nextString()
                                    "unit" -> unit = reader.nextString()
                                    "lat" -> lat = reader.nextDouble()
                                    "lon" -> lon = reader.nextDouble()
                                    "precision" -> precision = reader.nextString()
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                            search = listOf(unit, number, street, locality, state, postcode, formatted)
                                .filterNotNull()
                                .joinToString(" ")
                                .lowercase()
                            db.execSQL(
                                """
                                INSERT OR REPLACE INTO addresses(
                                  id, state, formatted, number, street, locality, postcode, unit, lat, lon, precision, search
                                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                                """.trimIndent(),
                                arrayOf<Any?>(
                                    id, state, formatted, number, street, locality, postcode, unit,
                                    lat, lon, precision, search,
                                ),
                            )
                            // Legacy per-row FTS maintenance (the slow path).
                            db.execSQL("DELETE FROM addresses_fts WHERE address_id = ?", arrayOf(id))
                            db.execSQL(
                                "INSERT INTO addresses_fts(address_id, search) VALUES(?, ?)",
                                arrayOf<Any?>(id, search),
                            )
                            count += 1
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
                reader.close()
                check(count == expectedRows) { "imported $count expected $expectedRows" }
            } / 1_000_000L
        } finally {
            db.close()
            ctx.deleteDatabase(dbName)
        }
    }

    private fun syntheticPack(state: String, count: Int): ByteArray {
        val rows = buildString {
            repeat(count) { i ->
                if (i > 0) append(',')
                append(
                    """
                    {
                      "id": "GA${state}${i.toString().padStart(8, '0')}",
                      "lat": ${-28.0 - (i % 50) * 0.001},
                      "lon": ${150.0 + (i % 50) * 0.001},
                      "formatted": "$i Sample Street Suburb$i $state 4000",
                      "number": "$i",
                      "street": "Sample Street",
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
                "version": "1.0.0",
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
