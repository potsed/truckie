package com.truckie1.app.ui

import com.truckie1.app.packs.PackManifestRead
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Gherkin: features/pack_ready_complete.feature — bridge empty body / corrupt manifest.
 * Tiny fixtures only — no full bridge packs or network.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BridgePackReadyCompleteTest {
    @Test
    fun corruptManifestIsUnreadable() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "bridge_ready_${System.nanoTime()}")
        dir.mkdirs()
        File(dir, CachedBridgePackRepository.MANIFEST_FILE).writeText("{broken")
        val repo =
            CachedBridgePackRepository(
                context = context,
                cacheDir = dir,
                readyComplete = true,
            )
        assertTrue(repo.readManifest() is PackManifestRead.Unreadable)
    }

    @Test
    fun refreshEmptyRemoteBodyKeepsPrevious() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "bridge_empty_${System.nanoTime()}")
        val repo =
            CachedBridgePackRepository(
                context = context,
                downloader = FixedPayloadBridgePackDownloader("[]".toByteArray()),
                cacheDir = dir,
                readyComplete = true,
            )
        val seeded = repo.loadActive()
        assertTrue(seeded.bridges.isNotEmpty())
        val before = seeded.bridges.size
        val result =
            repo.refresh(
                BridgePackManifest(
                    region = "AU",
                    version = "9.9.9",
                    downloadUrl = "https://example.invalid/empty.json",
                ),
            )
        assertTrue(result is BridgePackRefreshResult.Failed)
        assertEquals(before, repo.loadActive().bridges.size)
    }
}
