package com.truckie1.app.trips

import androidx.work.testing.WorkManagerTestInitHelper
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

/**
 * Project Butter — resumable per-state / per-chunk G-NAF import checkpoints.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackImportCheckpointTest {

    @Before
    fun initWorkManager() {
        val context = RuntimeEnvironment.getApplication()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @Test
    fun chunkedImportCommitsCheckpointAndResumesWithoutRestartingFromZero() {
        val context = RuntimeEnvironment.getApplication()
        val store = AddressPackSqliteStore(
            context = context,
            dbName = "checkpoint_${System.nanoTime()}.db",
        )
        try {
            val version = "1.0.0"
            val total = 1_250
            val json = packJson(state = "WA", version = version, count = total)

            // Simulate kill after first chunk: import with tiny commit size, abort mid-way.
            val first = store.importStateJson(
                state = "WA",
                version = version,
                input = ByteArrayInputStream(json),
                commitEveryRows = 500,
                maxRowsThisPass = 500,
            )
            assertEquals(500, first)
            val checkpoint = store.importCheckpoint("WA")
            assertEquals(version, checkpoint?.version)
            assertEquals(500, checkpoint?.rowsCommitted)
            assertEquals(500, store.rawAddressCount("WA"))
            assertTrue(
                "partial state must be searchable mid-import",
                store.suggest("Full Street Sample", limit = 5).isNotEmpty(),
            )

            // Resume: skip committed rows, finish remaining.
            val second = store.importStateJson(
                state = "WA",
                version = version,
                input = ByteArrayInputStream(json),
                commitEveryRows = 500,
                maxRowsThisPass = Int.MAX_VALUE,
            )
            assertEquals(total, second)
            assertNull(
                "checkpoint cleared when state completes",
                store.importCheckpoint("WA"),
            )
            assertEquals(version, store.stateVersion("WA"))
            assertEquals(total, store.rawAddressCount("WA"))
        } finally {
            store.close()
        }
    }

    @Test
    fun completedStateIsSkippedOnResumePlan() {
        val plan = AddressPackImportPlanner.plan(
            specs = listOf(
                spec("WA"),
                spec("VIC"),
            ),
            completedVersions = mapOf("WA" to "1.0.0"),
            checkpoints = emptyMap(),
            location = GeoPoint(-31.95, 115.86),
        )
        assertEquals(listOf("VIC"), plan.pending.map { it.state })
        assertEquals(1, plan.alreadyComplete)
        assertEquals(2, plan.totalStates)
        assertEquals("WA", plan.orderedStates.first())
    }

    @Test
    fun plannerKeepsNearestFirstAmongPending() {
        val plan = AddressPackImportPlanner.plan(
            specs = OwnedAddressPack.statePackSpecs(),
            completedVersions = mapOf("WA" to "1.0.0", "NT" to "1.0.0"),
            checkpoints = mapOf(
                "SA" to AddressPackImportCheckpoint("SA", "1.0.0", 100),
            ),
            location = GeoPoint(-31.95, 115.86),
        )
        assertTrue(plan.pending.first().state == "SA" || plan.orderedStates.first() == "WA")
        assertEquals("SA", plan.pending.first().state) // incomplete checkpoint nearest after WA done
        assertTrue(plan.pending.none { it.state == "WA" })
    }

    private fun spec(state: String) = OwnedAddressPack.StatePackSpec(
        state = state,
        remoteVersion = "1.0.0",
        downloadUrl = "https://example.test/${state.lowercase()}.json.gz",
    )

    private fun packJson(state: String, version: String, count: Int): ByteArray {
        val addresses = JSONArray()
        repeat(count) { i ->
            addresses.put(
                JSONObject()
                    .put("id", "GA${state}${1000000 + i}")
                    .put("lat", -31.9)
                    .put("lon", 115.8)
                    .put("formatted", "${i + 1} Full Street Sample $state 6000")
                    .put("number", "${i + 1}")
                    .put("street", "Full Street")
                    .put("locality", "Sample")
                    .put("state", state)
                    .put("postcode", "6000")
                    .put("precision", "house")
                    .put(
                        "source",
                        JSONObject()
                            .put("name", "Geoscape G-NAF")
                            .put("url", "https://example.test")
                            .put("retrievedAt", "2026-12-14"),
                    ),
            )
        }
        return JSONObject()
            .put(
                "manifest",
                JSONObject()
                    .put("region", state)
                    .put("version", version)
                    .put("generatedAt", "2026-12-14")
                    .put("schemaVersion", 1)
                    .put("recordCount", count)
                    .put(
                        "source",
                        JSONObject()
                            .put("name", "Geoscape G-NAF")
                            .put("url", "https://example.test")
                            .put("retrievedAt", "2026-12-14"),
                    ),
            )
            .put("addresses", addresses)
            .toString()
            .toByteArray(Charsets.UTF_8)
    }
}
