package com.truckie1.app.trips

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Gherkin: features/cancel_pack_downloads.feature — cancel session and enqueue policy.
 */
class PackDownloadCancelSessionTest {

    @Before
    fun reset() {
        PackDownloadCancelSession.resetForTests()
    }

    @Test
    fun cancelMarksSessionCancelledUntilExplicitResume() {
        assertFalse(PackDownloadCancelSession.isCancelled())
        PackDownloadCancelSession.cancel()
        assertTrue(PackDownloadCancelSession.isCancelled())
        assertFalse(PackDownloadCancelSession.allowsAutomaticEnqueue())
        PackDownloadCancelSession.clear()
        assertFalse(PackDownloadCancelSession.isCancelled())
        assertTrue(PackDownloadCancelSession.allowsAutomaticEnqueue())
    }

    @Test
    fun stoppedWorkRetriesUnlessTheDriverCancelled() {
        assertTrue(PackDownloadCancelSession.shouldRetryStoppedWork(userCancelled = false))
        assertFalse(PackDownloadCancelSession.shouldRetryStoppedWork(userCancelled = true))
    }
}
