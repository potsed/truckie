package com.truckie1.app.trips

import com.truckie1.app.ui.DataPackDownloadPillCatalog
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gherkin: features/address_pack_first_run_start.feature
 */
class AddressPackFirstRunStartTest {

    @Test
    fun applicationOnCreateDoesNotEnqueueAddressImport() {
        val app = readRepoFile("app/src/main/kotlin/com/truckie1/app/TruckieApp.kt")
        val onCreate = app.substringAfter("override fun onCreate()").substringBefore("fun seedDefaultAddressPackSelection")
        assertFalse(
            "TruckieApp.onCreate must not enqueue AddressPackImportWorker",
            onCreate.contains("AddressPackImportWorker.enqueue"),
        )
    }

    @Test
    fun mainActivityStartsImportAfterAppLoad() {
        val activity = readRepoFile("app/src/main/kotlin/com/truckie1/app/MainActivity.kt")
        assertTrue(activity.contains("startAddressPackImportAfterAppLoad"))
        assertTrue(activity.contains("override fun onResume()"))
    }

    @Test
    fun enqueueFailureMarksFailedInsteadOfLogOnly() {
        val gate = readRepoFile(
            "app/src/main/kotlin/com/truckie1/app/trips/AddressPackImportStartGate.kt",
        )
        assertTrue(gate.contains("markFailed"))
        val app = readRepoFile("app/src/main/kotlin/com/truckie1/app/TruckieApp.kt")
        assertFalse(
            "First-run enqueue must not swallow failure as a log-only warning",
            app.contains("Pack import enqueue failed"),
        )
    }

    @Test
    fun failedImportShowsOnTheFloatingPill() {
        val on = LocalFeatureFlags(mapOf(FlagKeys.OWNED_ADDRESS_PACK to true))
        val failed = AddressPackImportSnapshot(
            phase = AddressPackImportPhase.Failed,
            completedStates = 0,
            totalStates = 8,
            failedState = "QLD",
        )
        assertTrue(DataPackDownloadPillCatalog.shouldShow(on, failed))
        assertEquals(
            DataPackDownloadPillCatalog.FAILED_TITLE,
            DataPackDownloadPillCatalog.formatFromSnapshot(failed),
        )
        val progress = AddressPackImportProgress()
        AddressPackImportStartGate.markEnqueueFailed(progress)
        assertEquals(AddressPackImportPhase.Failed, progress.snapshot.phase)
    }

    private fun readRepoFile(relativeFromRoot: String): String {
        val fromRoot = File(relativeFromRoot)
        if (fromRoot.isFile) return fromRoot.readText()
        val fromApp = File("../$relativeFromRoot")
        if (fromApp.isFile) return fromApp.canonicalFile.readText()
        error("Missing repo file: $relativeFromRoot")
    }
}
