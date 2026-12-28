package com.truckie1.app.packs

import com.truckie1.app.trips.PackDownloadCancelSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Gherkin: features/cancel_pack_downloads.feature — cancel skips remaining
 * bridge / toll / address update downloads.
 */
class PackUpdateCheckerCancelTest {

    @Before
    fun reset() {
        PackDownloadCancelSession.resetForTests()
    }

    @Test
    fun cancelledCheckRequestsNoDownloads() {
        PackDownloadCancelSession.cancel()
        val requests = mutableListOf<PackUpdatePackType>()
        val checker =
            PackUpdateChecker(
                bridgeEnabled = true,
                tollEnabled = true,
                addressEnabled = true,
                bridgeNeedsUpdate = { true },
                tollNeedsUpdate = { true },
                addressNeedsUpdate = { true },
                requestDownload = { type -> requests.add(type) },
                isCancelled = { PackDownloadCancelSession.isCancelled() },
            )
        val result = checker.runCheck()
        assertTrue(requests.isEmpty())
        assertTrue(result.downloadRequested.isEmpty())
    }

    @Test
    fun cancelBetweenPacksStopsRemainingDownloads() {
        val requests = mutableListOf<PackUpdatePackType>()
        val checker =
            PackUpdateChecker(
                bridgeEnabled = true,
                tollEnabled = true,
                addressEnabled = true,
                bridgeNeedsUpdate = { true },
                tollNeedsUpdate = { true },
                addressNeedsUpdate = { true },
                requestDownload = { type ->
                    requests.add(type)
                    PackDownloadCancelSession.cancel()
                },
                isCancelled = { PackDownloadCancelSession.isCancelled() },
            )
        checker.runCheck()
        assertEquals(listOf(PackUpdatePackType.BRIDGE), requests)
    }
}
