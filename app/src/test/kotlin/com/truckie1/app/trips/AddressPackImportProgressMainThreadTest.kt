package com.truckie1.app.trips

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Project Butter — progress listeners must not run on the import worker thread
 * when a main notifier is supplied (Compose state updates).
 */
class AddressPackImportProgressMainThreadTest {

    @Test
    fun listenerRunsOnNotifierThreadNotPublisher() {
        val notifierThread = AtomicReference<Thread?>(null)
        val latch = CountDownLatch(1)
        val executor = Executors.newSingleThreadExecutor()
        val progress = AddressPackImportProgress { runnable ->
            executor.execute {
                notifierThread.set(Thread.currentThread())
                runnable.run()
            }
        }
        val listenerSawNotifier = AtomicBoolean(false)
        progress.addListener {
            listenerSawNotifier.set(Thread.currentThread() === notifierThread.get())
            latch.countDown()
        }

        val publisher = Thread(
            {
                progress.begin(8)
            },
            "import-publisher",
        )
        publisher.start()
        assertTrue(latch.await(2, TimeUnit.SECONDS))
        publisher.join(2_000)
        assertTrue(listenerSawNotifier.get())
        assertFalse(notifierThread.get() === publisher)
        assertEquals(AddressPackImportPhase.Running, progress.snapshot.phase)
        executor.shutdownNow()
    }
}
