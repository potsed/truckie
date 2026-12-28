package com.truckie1.app.ui

import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/cancel_pack_downloads.feature — flag, visibility, copy.
 */
class PackDownloadCancelCatalogTest {

    @Test
    fun flagKeyAndCatalogDefaultsOn() {
        assertEquals("ff_cancel_pack_downloads", FlagKeys.CANCEL_PACK_DOWNLOADS)
        assertEquals(FlagKeys.CANCEL_PACK_DOWNLOADS, PackDownloadCancelCatalog.FLAG_KEY)
        assertTrue(PackDownloadCancelCatalog.DEFAULT_ENABLED)
        val flags = LocalFeatureFlags()
        assertFalse(PackDownloadCancelCatalog.isEnabled(flags))
        PackDownloadCancelCatalog.seedDefault(flags)
        assertTrue(PackDownloadCancelCatalog.isEnabled(flags))
        assertEquals("Cancel", PackDownloadCancelCatalog.CANCEL_LABEL)
        assertEquals("pack_download_cancel", PackDownloadCancelCatalog.TEST_TAG)
    }

    @Test
    fun cancelShowsForRunningAddressOrOtherPackDownload() {
        val on = flagsOn()
        assertTrue(shouldShow(on, AddressPackImportPhase.Running, other = false))
        assertTrue(shouldShow(on, AddressPackImportPhase.Idle, other = true))
        assertFalse(shouldShow(on, AddressPackImportPhase.Idle, other = false))
        assertFalse(shouldShow(on, AddressPackImportPhase.Done, other = false))
        assertFalse(shouldShow(on, AddressPackImportPhase.Failed, other = false))
    }

    @Test
    fun cancelHiddenWhenFlagOffOrFlagsMissing() {
        val off = LocalFeatureFlags(mapOf(FlagKeys.CANCEL_PACK_DOWNLOADS to false))
        assertFalse(shouldShow(off, AddressPackImportPhase.Running, other = true))
        assertFalse(shouldShow(null, AddressPackImportPhase.Running, other = true))
    }

    private fun flagsOn(): LocalFeatureFlags {
        val flags = LocalFeatureFlags()
        PackDownloadCancelCatalog.seedDefault(flags)
        return flags
    }

    private fun shouldShow(
        flags: LocalFeatureFlags?,
        phase: AddressPackImportPhase,
        other: Boolean,
    ): Boolean = PackDownloadCancelCatalog.shouldShow(flags, phase, other)

    @Test
    fun cancelDoesNotDeleteFinishedPacks() {
        assertFalse(PackDownloadCancelCatalog.DELETES_FINISHED_PACKS)
        val installedStates = setOf("QLD", "NSW")
        val installedTiles = setOf("g50_31_79")
        assertEquals(
            installedStates,
            PackDownloadCancelCatalog.installedAfterCancel(installedStates),
        )
        assertEquals(
            installedTiles,
            PackDownloadCancelCatalog.installedAfterCancel(installedTiles),
        )
    }
}
