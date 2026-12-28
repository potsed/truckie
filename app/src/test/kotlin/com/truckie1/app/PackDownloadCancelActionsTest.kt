package com.truckie1.app

import com.truckie1.app.trips.PackDownloadCancelSession
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Gherkin: features/cancel_pack_downloads.feature — automatic requests stay
 * blocked after Cancel; an explicit tile request may resume.
 */
class PackDownloadCancelActionsTest {

    @Before
    fun reset() {
        PackDownloadCancelSession.resetForTests()
    }

    @Test
    fun automaticRequestStaysBlockedAfterCancel() {
        PackDownloadCancelSession.cancel()
        assertFalse(PackDownloadCancelActions.prepareTileRequest(resumeAfterCancel = false))
        assertTrue(PackDownloadCancelSession.isCancelled())
    }

    @Test
    fun explicitRequestResumesAfterCancel() {
        PackDownloadCancelSession.cancel()
        assertTrue(PackDownloadCancelActions.prepareTileRequest(resumeAfterCancel = true))
        assertFalse(PackDownloadCancelSession.isCancelled())
    }
}
