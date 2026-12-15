package com.truckie1.app.trips

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Project Butter ANR — FTS upgrade must not INSERT SELECT the full addresses
 * table inside AddressPackSqliteStore construction (map-home / main open).
 *
 * Gherkin: features/maphome_sqlite_anr.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackFtsOpenAnrTest {

    @Test
    fun openDoesNotBackfillFtsInConstructor() {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "fts_open_anr_${System.nanoTime()}.db"

        val seed = AddressPackSqliteStore(
            context = context,
            dbName = dbName,
            ftsEnabled = false,
        )
        try {
            seed.importStateJson("QLD", "1.0.0", seedJson(count = 120))
            assertEquals(120, seed.rawAddressCount("QLD"))
        } finally {
            seed.close()
        }

        val upgraded = AddressPackSqliteStore(
            context = context,
            dbName = dbName,
            ftsEnabled = true,
        )
        try {
            assertTrue(upgraded.isFtsEnabled())
            assertEquals(
                "constructor must not backfill FTS (ANR on main open)",
                0,
                upgraded.ftsRowCountForTest(),
            )
            // Lazy path: first suggest (IO in production) backfills then hits.
            val hits = upgraded.suggest("Elsie Street Suburb10")
            assertTrue(hits.isNotEmpty())
            assertTrue(upgraded.ftsRowCountForTest() >= 120)
        } finally {
            upgraded.close()
        }
    }

    private fun seedJson(count: Int): ByteArray {
        val addresses = JSONArray()
        repeat(count) { i ->
            addresses.put(
                JSONObject()
                    .put("id", "GAQLD$i")
                    .put("state", "QLD")
                    .put("formatted", "U$i $i Elsie Street Suburb$i QLD 4500")
                    .put("number", i.toString())
                    .put("street", "Elsie Street")
                    .put("locality", "Suburb$i")
                    .put("postcode", "4500")
                    .put("lat", -27.0 - i * 0.0001)
                    .put("lon", 153.0 + i * 0.0001)
                    .put("precision", "house"),
            )
        }
        return JSONObject()
            .put("version", "1.0.0")
            .put("region", "QLD")
            .put("addresses", addresses)
            .toString()
            .toByteArray(Charsets.UTF_8)
    }
}
