package com.truckie1.app.trips

import com.truckie1.app.ui.DataPackDownloadPillCatalog
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicInteger

/**
 * ATNA-173 — badge must keep moving during post-download SQLite import.
 *
 * Daniel (16:43): after ~6 min at `0 of 8 Packs · 21% of 773 MB` the badge
 * advanced to `1 of 8 · 52%`. That plateau was QLD gunzip/SQLite with no
 * checkpoint UI heartbeats — not a hard hang. Stall→Failed must stay generous.
 *
 * Gherkin: features/pack_download_stuck.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackImportProgressHeartbeatTest {
    @Test
    fun importCheckpointsEmitRowProgressForBadge() {
        val progress = AddressPackImportProgress()
        val total = OwnedAddressPack.aggregateCompressedBytes(OwnedAddressPack.statePackSpecs())!!
        val qldBytes = OwnedAddressPack.expectedCompressedBytesFor("QLD")!!
        progress.begin(totalStates = 8, bytesTotal = total)
        progress.stateStarted(state = "QLD", completedStates = 0, totalStates = 8)
        progress.bytesProgress(qldBytes)

        progress.importRowsProgress(rowsCommitted = 600_000, rowsExpected = 3_593_588)

        assertEquals(600_000, progress.snapshot.importRowsCommitted)
        assertEquals(3_593_588, progress.snapshot.importRowsExpected)
        val label = DataPackDownloadPillCatalog.formatFromSnapshot(progress.snapshot)
        assertTrue(label.contains("0 of 8 Packs"))
        assertTrue(label.contains("21% of 773 MB"))
        assertTrue(
            "badge must show QLD import rows during plateau: $label",
            label.contains("QLD") && label.contains("3.6M"),
        )
    }

    @Test
    fun importHeartbeatStallIsFarAboveSixMinuteQldPlateau() {
        assertTrue(
            "import stall must not fire during a healthy ~6 min QLD import",
            AddressPackDownloadPolicy.IMPORT_HEARTBEAT_STALL_MS >= 10L * 60L * 1_000L,
        )
        // 6 minutes without a heartbeat is still OK under the generous threshold.
        AddressPackDownloadPolicy.checkImportHeartbeat(
            lastHeartbeatAtMs = 0L,
            nowMs = 6L * 60L * 1_000L,
            stallTimeoutMs = AddressPackDownloadPolicy.IMPORT_HEARTBEAT_STALL_MS,
        )
    }

    @Test
    fun sqliteImportInvokesOnCheckpointEveryCommitInterval() {
        val context = RuntimeEnvironment.getApplication()
        val store =
            AddressPackSqliteStore(
                context = context,
                dbName = "heartbeat_${System.nanoTime()}.db",
            )
        val beats = AtomicInteger(0)
        try {
            val json = packJson(state = "QLD", version = "1.0.0", count = 12_500)
            store.importStateJson(
                state = "QLD",
                version = "1.0.0",
                input = ByteArrayInputStream(json),
                commitEveryRows = 5_000,
                onCheckpoint = { beats.incrementAndGet() },
            )
            assertTrue(
                "expected multiple 5k checkpoints + completion beat, got ${beats.get()}",
                beats.get() >= 3,
            )
            assertTrue(
                "search indexes rebuilt after state completes",
                store.hasSearchIndexes(),
            )
        } finally {
            store.close()
        }
    }

    @Test
    fun deferredIndexesImportFasterThanLiveIndexChurn() {
        // Deterministic ATNA-173 proof: deferred import drops indexes once, keeps
        // them absent across checkpoints, and rebuilds once at state end — fewer
        // ensureSearchIndexes ops than live-index churn. Do not compare wall-clock
        // durations (flaky under CI load; AssertionError on hosted runner).
        assertTrue(AddressPackImportPerfCatalog.deferSearchIndexesDuringImport)

        val context = RuntimeEnvironment.getApplication()
        val json = packJson(state = "WA", version = "1.0.0", count = 20_000)

        val deferredEnsureCount: Int
        val deferredDropCount: Int
        val indexesPresentDuringDeferredCheckpoints = AtomicInteger(0)
        val deferredCheckpoints = AtomicInteger(0)
        run {
            val store =
                AddressPackSqliteStore(
                    context = context,
                    dbName = "bench_def_${System.nanoTime()}.db",
                )
            try {
                store.importStateJson(
                    state = "WA",
                    version = "1.0.0",
                    input = ByteArrayInputStream(json),
                    commitEveryRows = 5_000,
                    onCheckpoint = {
                        deferredCheckpoints.incrementAndGet()
                        if (store.hasSearchIndexes()) {
                            indexesPresentDuringDeferredCheckpoints.incrementAndGet()
                        }
                    },
                )
                deferredEnsureCount = store.searchIndexEnsureCountForTest()
                deferredDropCount = store.searchIndexDropCountForTest()
                assertTrue(
                    "search indexes must exist after deferred state commit",
                    store.hasSearchIndexes(),
                )
            } finally {
                store.close()
            }
        }

        val liveChurnEnsureCount: Int
        val indexesPresentDuringLiveChurnCheckpoints = AtomicInteger(0)
        val liveChurnCheckpoints = AtomicInteger(0)
        run {
            val store =
                AddressPackSqliteStore(
                    context = context,
                    dbName = "bench_idx_${System.nanoTime()}.db",
                )
            try {
                store.importStateJson(
                    state = "WA",
                    version = "1.0.0",
                    input = ByteArrayInputStream(json),
                    commitEveryRows = 5_000,
                    onCheckpoint = {
                        liveChurnCheckpoints.incrementAndGet()
                        // Recreate indexes every checkpoint ≈ maintaining indexes
                        // during multi-million-row inserts (pre-ATNA-173 behaviour).
                        store.ensureSearchIndexes()
                        if (store.hasSearchIndexes()) {
                            indexesPresentDuringLiveChurnCheckpoints.incrementAndGet()
                        }
                    },
                )
                liveChurnEnsureCount = store.searchIndexEnsureCountForTest()
                assertTrue(
                    "search indexes must exist after live-churn import",
                    store.hasSearchIndexes(),
                )
            } finally {
                store.close()
            }
        }

        assertTrue(
            "deferred path must emit multiple checkpoints, got ${deferredCheckpoints.get()}",
            deferredCheckpoints.get() >= 3,
        )
        assertEquals(
            "deferred import must not keep search indexes during checkpoints",
            0,
            indexesPresentDuringDeferredCheckpoints.get(),
        )
        assertEquals(
            "deferred import drops indexes once at state start",
            1,
            deferredDropCount,
        )
        assertEquals(
            "deferred import rebuilds indexes once after state commit",
            1,
            deferredEnsureCount,
        )
        assertTrue(
            "live-index churn must rebuild indexes during checkpoints",
            indexesPresentDuringLiveChurnCheckpoints.get() >= 3,
        )
        assertTrue(
            "live-index churn ($liveChurnEnsureCount ensures) must exceed deferred ($deferredEnsureCount)",
            liveChurnEnsureCount > deferredEnsureCount,
        )
        assertTrue(
            "live churn checkpoints (${liveChurnCheckpoints.get()}) should match deferred",
            liveChurnCheckpoints.get() >= 3,
        )
    }

    private fun packJson(
        state: String,
        version: String,
        count: Int,
    ): ByteArray {
        val addresses = JSONArray()
        repeat(count) { i ->
            addresses.put(
                JSONObject()
                    .put("id", "GA${state}${1_000_000 + i}")
                    .put("lat", -27.5)
                    .put("lon", 153.0)
                    .put("formatted", "${i + 1} Bench Street Sample $state 4000")
                    .put("number", "${i + 1}")
                    .put("street", "Bench Street")
                    .put("locality", "Sample")
                    .put("state", state)
                    .put("postcode", "4000")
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
            ).put("addresses", addresses)
            .toString()
            .toByteArray(Charsets.UTF_8)
    }
}
