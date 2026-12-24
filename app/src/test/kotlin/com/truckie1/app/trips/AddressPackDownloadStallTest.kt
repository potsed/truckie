package com.truckie1.app.trips

import com.truckie1.app.ui.DataPackDownloadPillCatalog
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicLong

/**
 * ATNA-173 — pack download must not hang forever when the HTTPS stream stalls.
 *
 * Root cause of the stuck "Downloading Data Packs" badge: [UrlAddressPackDownloader]
 * used [java.net.URL.openStream] with no connect/read timeout and no stall watchdog,
 * so [InputStream.read] could block indefinitely while [AddressPackImportPhase] stayed
 * Running (badge never reaches Done/Failed).
 *
 * Daniel observation: badge frozen at "21% of 773 MB" ≈ QLD `.json.gz` (163 MiB) of the
 * catalog aggregate — nearest-first for Brisbane starts with QLD; progress freezes once
 * the stream stalls near the end of that pack, or once download finishes and
 * gunzip/SQLite import runs without further byte callbacks.
 *
 * Gherkin: features/pack_download_stuck.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackDownloadStallTest {

    @Test
    fun qldCompressedShareRoundsToTwentyOnePercentOfCatalogTotal() {
        val qld = OwnedAddressPack.expectedCompressedBytesFor("QLD")!!
        val total = OwnedAddressPack.aggregateCompressedBytes(OwnedAddressPack.statePackSpecs())!!
        val pct = kotlin.math.round((qld * 100.0) / total.toDouble()).toInt()
        assertEquals(
            "Daniel's stuck badge '21% of 773 MB' must map to QLD's catalog size vs AU total",
            21,
            pct,
        )
        assertEquals(773, DataPackDownloadPillCatalog.bytesToDisplayMb(total))
        // Screenshot: packs stay 0 until first state fully imports; MB% moves during stream.
        assertEquals(
            "Downloading Data Packs\n0 of 8 Packs · 21% of 773 MB",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 0,
                totalPacks = 8,
                downloadedBytes = qld,
                totalBytes = total,
            ),
        )
        assertEquals(
            "QLD",
            AddressPackImportOrder.orderStates(
                location = GeoPoint(-27.47, 153.03), // Brisbane
            ).first(),
        )
    }

    @Test
    fun stalledStreamFailsInsteadOfHanging() {
        val clock = AtomicLong(1_000L)
        val sticky = object : InputStream() {
            private var first = true
            override fun read(): Int = read(ByteArray(1), 0, 1)
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (first) {
                    first = false
                    b[off] = 7
                    return 1
                }
                // Simulate elapsed wall time with no further bytes (socket stall).
                clock.set(clock.get() + 5_001L)
                AddressPackDownloadPolicy.checkStall(
                    lastProgressAtMs = 1_000L,
                    nowMs = clock.get(),
                    stallTimeoutMs = 5_000L,
                )
                fail("stall watchdog must throw before blocking forever")
                return -1
            }
        }
        val dest = File(
            RuntimeEnvironment.getApplication().cacheDir,
            "stall_${System.nanoTime()}.bin",
        )
        val result = UrlAddressPackDownloader(
            openStreamRaw = { sticky },
            stallTimeoutMs = 5_000L,
            clockMs = { clock.get() },
        ).downloadToFile(
            manifest = OwnedAddressPack.statePackSpecs().first { it.state == "QLD" }.toManifest(),
            dest = dest,
        )
        assertTrue(
            "stalled download must fail (was ${result.exceptionOrNull()?.message})",
            result.isFailure,
        )
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue(
            "failure must mention stall/timeout for CabView Retry copy: $message",
            message.contains("stall", ignoreCase = true) ||
                message.contains("timeout", ignoreCase = true),
        )
    }

    @Test
    fun downloadStallMarksImportFailedWithRetry() {
        val progress = AddressPackImportProgress()
        progress.begin(
            totalStates = 8,
            bytesTotal = OwnedAddressPack.aggregateCompressedBytes(OwnedAddressPack.statePackSpecs()),
        )
        progress.stateStarted(state = "QLD", completedStates = 0, totalStates = 8)
        progress.bytesProgress(OwnedAddressPack.expectedCompressedBytesFor("QLD")!!)
        progress.markFailed(failedState = "QLD", completedStates = 0, totalStates = 8)

        assertEquals(AddressPackImportPhase.Failed, progress.snapshot.phase)
        assertTrue(progress.snapshot.showsRetry())
        assertEquals("QLD", progress.snapshot.failedState)
        // Floating badge shows Failed so map-home can Retry (pack_download_badge.feature).
        assertTrue(
            DataPackDownloadPillCatalog.shouldShow(
                flags = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true)),
                snapshot = progress.snapshot,
            ),
        )
        assertEquals(
            DataPackDownloadPillCatalog.FAILED_TITLE,
            DataPackDownloadPillCatalog.formatFromSnapshot(progress.snapshot),
        )
    }

    @Test
    fun workerFailurePolicyDoesNotSilentRetry() {
        assertEquals(
            "Failed pack import must surface Retry instead of WorkManager silent retry loops",
            AddressPackImportWorkerFailurePolicy.WorkResult.Failure,
            AddressPackImportWorkerFailurePolicy.WORK_RESULT_ON_MARKED_FAILED,
        )
    }
}
