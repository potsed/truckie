package com.truckie1.app.trips

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter ANR — rapid download/import publishes must not enqueue one
 * Main-looper runnable per 64 KiB chunk (Compose + NotificationManager.notify).
 *
 * Gherkin: features/maphome_sqlite_anr.feature
 */
class AddressPackImportProgressConflationTest {

    @Test
    fun rapidBytesProgressConflatesAsyncListenerCallbacks() {
        val holdFirst = CountDownLatch(1)
        val started = CountDownLatch(1)
        val executor = Executors.newSingleThreadExecutor()
        val progress = AddressPackImportProgress { runnable ->
            executor.execute {
                started.countDown()
                assertTrue(holdFirst.await(3, TimeUnit.SECONDS))
                runnable.run()
            }
        }
        val ticks = AtomicInteger(0)
        progress.addListener { ticks.incrementAndGet() }

        progress.begin(totalStates = 8, bytesTotal = 160L * 1024L * 1024L)
        assertTrue(started.await(2, TimeUnit.SECONDS))

        repeat(200) { i ->
            progress.bytesProgress((i + 1) * 64L * 1024L)
        }
        assertEquals(200L * 64L * 1024L, progress.snapshot.bytesDownloaded)

        holdFirst.countDown()
        executor.shutdown()
        assertTrue(executor.awaitTermination(3, TimeUnit.SECONDS))

        assertTrue(
            "async notifier must conflate flood (ticks=${ticks.get()}, expected << 201)",
            ticks.get() in 1..8,
        )
        assertEquals(200L * 64L * 1024L, progress.snapshot.bytesDownloaded)
    }

    @Test
    fun inlineNotifierStillDeliversEveryPublishForUnitTests() {
        val progress = AddressPackImportProgress()
        var ticks = 0
        progress.addListener { ticks += 1 }
        progress.begin(8)
        progress.bytesProgress(1_000L)
        progress.bytesProgress(2_000L)
        progress.stateStarted("QLD", 0, 8)
        assertTrue(ticks >= 4)
        assertEquals(2_000L, progress.snapshot.bytesDownloaded)
    }
}
