package com.truckie1.app.ui

import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/pack_download_badge.feature — badge visibility + compact format.
 */
class DataPackDownloadPillCatalogTest {

    @Test
    fun titleAndTestTagMatchProductCopy() {
        assertEquals("Downloading Data Packs", DataPackDownloadPillCatalog.TITLE)
        assertEquals("data_pack_download_pill", DataPackDownloadPillCatalog.TEST_TAG)
    }

    @Test
    fun shouldShowWhenFlagOnAndRunningOrFailed() {
        val off = LocalFeatureFlags()
        val on = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true))
        val running = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Running,
            completedStates = 1,
            totalStates = 8,
        )
        val done = running.copy(phase = AddressPackImportPhase.Done)
        val failed = running.copy(phase = AddressPackImportPhase.Failed)
        val idle = AddressPackImportSnapshot.idle()

        assertFalse(DataPackDownloadPillCatalog.shouldShow(null, running))
        assertFalse(DataPackDownloadPillCatalog.shouldShow(off, running))
        assertTrue(OwnedAddressPack.isEnabled(on))
        assertTrue(DataPackDownloadPillCatalog.shouldShow(on, running))
        assertFalse(DataPackDownloadPillCatalog.shouldShow(on, idle))
        assertFalse(DataPackDownloadPillCatalog.shouldShow(on, done))
        assertTrue(DataPackDownloadPillCatalog.shouldShow(on, failed))
        assertEquals(
            DataPackDownloadPillCatalog.FAILED_TITLE,
            DataPackDownloadPillCatalog.formatFromSnapshot(failed),
        )
    }

    @Test
    fun formatLabelTitleOnlyWhenFiguresUnknown() {
        assertEquals(
            "Downloading Data Packs",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = null,
                totalPacks = null,
                downloadedBytes = null,
                totalBytes = null,
            ),
        )
        assertEquals(
            "Downloading Data Packs",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 2,
                totalPacks = 0,
                downloadedBytes = 10L,
                totalBytes = 0L,
            ),
        )
        assertEquals(
            "Downloading Data Packs",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 1,
                totalPacks = null,
                downloadedBytes = 50L,
                totalBytes = null,
            ),
        )
    }

    @Test
    fun formatLabelShowsPacksAndMbWhenKnown() {
        // 130 / 310 MiB ≈ 42%
        val downloaded = 130L * 1024L * 1024L
        val total = 310L * 1024L * 1024L
        assertEquals(
            "Downloading Data Packs\n3 of 8 Packs · 42% of 310 MB",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 3,
                totalPacks = 8,
                downloadedBytes = downloaded,
                totalBytes = total,
            ),
        )
    }

    @Test
    fun formatLabelOmitsMbWhenTotalUnknown() {
        assertEquals(
            "Downloading Data Packs\n3 of 8 Packs",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 3,
                totalPacks = 8,
                downloadedBytes = 50L,
                totalBytes = null,
            ),
        )
    }

    @Test
    fun formatLabelOmitsPacksWhenTotalUnknown() {
        val total = 100L * 1024L * 1024L
        assertEquals(
            "Downloading Data Packs\n50% of 100 MB",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 2,
                totalPacks = null,
                downloadedBytes = 50L * 1024L * 1024L,
                totalBytes = total,
            ),
        )
    }

    @Test
    fun formatLabelClampsPercentAndPacks() {
        val total = 10L * 1024L * 1024L
        assertEquals(
            "Downloading Data Packs\n8 of 8 Packs · 100% of 10 MB",
            DataPackDownloadPillCatalog.formatLabel(
                completedPacks = 99,
                totalPacks = 8,
                downloadedBytes = total * 2,
                totalBytes = total,
            ),
        )
    }

    @Test
    fun formatFromSnapshotUsesPackCountsAndBytes() {
        val snap = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Running,
            completedStates = 3,
            totalStates = 8,
            bytesDownloaded = 130L * 1024L * 1024L,
            bytesTotal = 310L * 1024L * 1024L,
        )
        assertEquals(
            "Downloading Data Packs\n3 of 8 Packs · 42% of 310 MB",
            DataPackDownloadPillCatalog.formatFromSnapshot(snap),
        )
    }

    @Test
    fun formatFromSnapshotOmitsMbWhenBytesTotalNull() {
        val snap = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Running,
            completedStates = 1,
            totalStates = 8,
            bytesDownloaded = 0L,
            bytesTotal = null,
        )
        assertEquals(
            "Downloading Data Packs\n1 of 8 Packs",
            DataPackDownloadPillCatalog.formatFromSnapshot(snap),
        )
    }

    @Test
    fun aggregateCompressedBytesNullWhenAnyUnknown() {
        val known = OwnedAddressPack.statePackSpecs()
        assertTrue(known.all { it.expectedCompressedBytes != null })
        assertTrue(OwnedAddressPack.aggregateCompressedBytes(known)!! > 0L)

        val mixed = known + OwnedAddressPack.StatePackSpec(
            state = "XX",
            downloadUrl = "https://example.test/xx.json.gz",
            expectedCompressedBytes = null,
        )
        assertNull(OwnedAddressPack.aggregateCompressedBytes(mixed))
    }

    @Test
    fun bytesToDisplayMbRoundsNearestMib() {
        assertEquals(310, DataPackDownloadPillCatalog.bytesToDisplayMb(310L * 1024L * 1024L))
        assertEquals(1, DataPackDownloadPillCatalog.bytesToDisplayMb(1L))
        assertEquals(0, DataPackDownloadPillCatalog.bytesToDisplayMb(0L))
    }
}
