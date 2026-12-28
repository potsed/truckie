package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gherkin: features/cancel_pack_downloads.feature — app cancel path keeps
 * finished packs and does not retry cancelled unique work.
 */
class PackDownloadCancelAppContractTest {

    @Test
    fun truckieAppCancelStopsWorkWithoutDeletingPacks() {
        val app = readMain("com/truckie1/app/TruckieApp.kt")
        val actions = readMain("com/truckie1/app/PackDownloadCancelActions.kt")
        assertTrue(app.contains("fun cancelPackDownloads()"))
        assertTrue(app.contains("PackDownloadCancelCatalog.seedDefault"))
        assertTrue(actions.contains("AddressPackImportWorker.cancel"))
        assertFalse(app.contains("deleteDatabase"))
        assertFalse(actions.contains("deleteDatabase"))
        assertFalse(app.contains("clearInstalled"))
    }

    @Test
    fun workerCancelDoesNotRetryUserCancel() {
        val worker = readMain("com/truckie1/app/trips/AddressPackImportWorker.kt")
        assertTrue(worker.contains("fun cancel("))
        assertTrue(worker.contains("cancelUniqueWork"))
        assertTrue(worker.contains("PackDownloadCancelSession"))
        assertTrue(worker.contains("shouldRetryStoppedWork"))
    }

    @Test
    fun automaticTileRequestsStayBlockedAfterCancel() {
        val requests = readMain("com/truckie1/app/PackDownloadAddressTileRequests.kt")
        val actions = readMain("com/truckie1/app/PackDownloadCancelActions.kt")
        assertTrue(actions.contains("allowsAutomaticEnqueue"))
        assertTrue(requests.contains("packDownloadRequestTilesForViewport"))
        assertTrue(requests.contains("packDownloadRequestTilesForTravel"))
        val app = readMain("com/truckie1/app/TruckieApp.kt")
        assertTrue(app.contains("requestTilesForViewport"))
        assertTrue(app.contains("requestTilesForTravel"))
        assertTrue(requests.contains("resumeAfterCancel = false"))
    }

    @Test
    fun emptyTileRequestDoesNotResumeCancelledDownloads() {
        val app = readMain("com/truckie1/app/TruckieApp.kt")
        val request = app.substringAfter("fun requestAddressPackTiles(")
            .substringBefore("fun requestTilesForViewport(")
        val emptyIds = request.indexOf("ids.isEmpty()")
        val prepare = request.indexOf("prepareTileRequest")
        assertTrue(emptyIds >= 0)
        assertTrue(prepare >= 0)
        assertTrue(emptyIds < prepare)
    }

    @Test
    fun cancelledWorkDoesNotStartAgain() {
        val worker = readMain("com/truckie1/app/trips/AddressPackImportWorker.kt")
        val enqueue = worker.substringAfter("fun enqueue(").substringBefore("}")
        assertTrue(enqueue.contains("allowsAutomaticEnqueue"))
        val doWork = worker.substringAfter("override suspend fun doWork()")
            .substringBefore("private fun resolveImportSpecs")
        val cancelledAtStart = doWork.indexOf("PackDownloadCancelSession.isCancelled()")
        val beginForeground = doWork.indexOf("setForeground")
        assertTrue(cancelledAtStart >= 0)
        assertTrue(beginForeground >= 0)
        assertTrue(cancelledAtStart < beginForeground)
    }

    @Test
    fun rootNavHostsOneCancelControl() {
        val nav = readMain("com/truckie1/app/ui/TruckieRootNav.kt")
        assertTrue(nav.contains("PackDownloadCancelControl"))
        assertTrue(nav.contains("cancelPackDownloads"))
    }

    private fun readMain(relative: String): String {
        val roots = listOf(
            File("src/main/kotlin"),
            File("app/src/main/kotlin"),
        )
        val file = roots.map { File(it, relative) }.first { it.isFile }
        return file.readText()
    }
}
