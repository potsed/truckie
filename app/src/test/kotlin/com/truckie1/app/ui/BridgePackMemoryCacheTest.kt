package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BridgePackMemoryCacheTest {

    @Test
    fun loadActiveReturnsCachedInstanceOnSecondCall() {
        val context = RuntimeEnvironment.getApplication()
        val repo = CachedBridgePackRepository(context)
        val first = repo.loadActive()
        val second = repo.loadActive()
        assertTrue(first.bridges.isNotEmpty())
        assertSame(first, second)
        assertEquals(1, repo.diskLoadCount)
    }
}
