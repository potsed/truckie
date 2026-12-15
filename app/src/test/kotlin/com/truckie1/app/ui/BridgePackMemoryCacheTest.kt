package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BridgePackMemoryCacheTest {
    @Test
    fun loadActiveReturnsCachedInstanceOnSecondCall() {
        val context = RuntimeEnvironment.getApplication()
        // Isolated cache dir — memory-cache behaviour is independent of atomic install.
        val dir = File(context.filesDir, "bridge_mem_${System.nanoTime()}")
        val repo =
            CachedBridgePackRepository(
                context = context,
                cacheDir = dir,
                atomicInstall = false,
            )
        val first = repo.loadActive()
        val second = repo.loadActive()
        assertTrue(first.bridges.isNotEmpty())
        assertSame(first, second)
        assertEquals(1, repo.diskLoadCount)
    }
}
