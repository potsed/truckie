package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream

/**
 * Gherkin: features/cancel_pack_downloads.feature — in-progress HTTP stream stops.
 */
class PackDownloadCancelStreamTest {

    @Before
    fun reset() {
        PackDownloadCancelSession.resetForTests()
    }

    @Test
    fun streamCopyStopsWhenCancelled() {
        val payload = ByteArray(200_000) { 7 }
        val input = ByteArrayInputStream(payload)
        var reads = 0
        val thrown =
            runCatching {
                PackDownloadCancelSession.copyUntilCancelled(input) { _ ->
                    reads += 1
                    if (reads == 1) PackDownloadCancelSession.cancel()
                }
            }.exceptionOrNull()
        assertTrue(thrown is PackDownloadCancelledException)
        assertTrue(reads >= 1)
        assertTrue(reads < 8)
    }

    @Test
    fun streamCopyCompletesWhenNotCancelled() {
        val payload = ByteArray(80_000) { 3 }
        val copied = PackDownloadCancelSession.copyUntilCancelled(ByteArrayInputStream(payload))
        assertEquals(payload.size, copied)
    }
}
