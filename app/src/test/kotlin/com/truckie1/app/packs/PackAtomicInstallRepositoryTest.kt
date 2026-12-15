package com.truckie1.app.packs

import com.truckie1.app.trips.AddressPackRefreshResult
import com.truckie1.app.trips.CachedAddressPackRepository
import com.truckie1.app.trips.FixedPayloadAddressPackDownloader
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.app.ui.BridgePackManifest
import com.truckie1.app.ui.BridgePackRefreshResult
import com.truckie1.app.ui.CachedBridgePackRepository
import com.truckie1.app.ui.CachedTollRoadPackRepository
import com.truckie1.app.ui.FixedPayloadBridgePackDownloader
import com.truckie1.app.ui.FixedPayloadTollRoadPackDownloader
import com.truckie1.app.ui.TollRoadPackManifest
import com.truckie1.app.ui.TollRoadPackRefreshResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Gherkin: features/pack_atomic_install.feature — promote only after verify;
 * keep previous pack on bad payload.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackAtomicInstallRepositoryTest {
    @Test
    fun addressRefreshRejectsCorruptJsonAndKeepsPreviousCache() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "addr_atomic_${System.nanoTime()}")
        val good =
            CachedAddressPackRepository(
                context = context,
                downloader =
                    FixedPayloadAddressPackDownloader(
                        """
                        {
                          "manifest": {
                            "region": "AU",
                            "version": "0.3.0",
                            "generatedAt": "2026-12-15",
                            "schemaVersion": 1,
                            "recordCount": 0,
                            "source": {
                              "name": "Geoscape G-NAF",
                              "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                              "retrievedAt": "2026-12-15"
                            }
                          },
                          "addresses": []
                        }
                        """.trimIndent().toByteArray(),
                    ),
                cacheDir = dir,
                atomicInstall = true,
            )
        good.loadActive()
        good.refresh(OwnedAddressPack.remoteManifest().copy(version = "0.3.0"))
        assertEquals("0.3.0", good.cachedVersion())

        val corrupt =
            CachedAddressPackRepository(
                context = context,
                downloader = FixedPayloadAddressPackDownloader("NOT-JSON".toByteArray()),
                cacheDir = dir,
                atomicInstall = true,
            )
        val result = corrupt.refresh(OwnedAddressPack.remoteManifest().copy(version = "0.4.0"))
        assertTrue(result is AddressPackRefreshResult.Failed)
        assertEquals("0.3.0", corrupt.cachedVersion())
    }

    @Test
    fun bridgeRefreshRejectsCorruptJsonAndKeepsPreviousCache() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "bridge_atomic_${System.nanoTime()}")
        val seeded =
            CachedBridgePackRepository(
                context = context,
                cacheDir = dir,
                atomicInstall = true,
            )
        seeded.loadActive()
        val previous = seeded.cachedVersion()

        val corrupt =
            CachedBridgePackRepository(
                context = context,
                downloader = FixedPayloadBridgePackDownloader("NOT-A-BRIDGE-ARRAY".toByteArray()),
                cacheDir = dir,
                atomicInstall = true,
            )
        val result =
            corrupt.refresh(
                BridgePackManifest(
                    region = "AU",
                    version = "9.9.9",
                    downloadUrl = "https://example.invalid/bad.json",
                ),
            )
        assertTrue(result is BridgePackRefreshResult.Failed)
        assertEquals(previous, corrupt.cachedVersion())
    }

    @Test
    fun tollRefreshRejectsCorruptJsonAndKeepsPreviousCache() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "toll_atomic_${System.nanoTime()}")
        val seeded =
            CachedTollRoadPackRepository(
                context = context,
                cacheDir = dir,
                atomicInstall = true,
            )
        seeded.loadActive()
        val previous = seeded.cachedVersion()

        val corrupt =
            CachedTollRoadPackRepository(
                context = context,
                downloader = FixedPayloadTollRoadPackDownloader("NOT-TOLL-JSON".toByteArray()),
                cacheDir = dir,
                atomicInstall = true,
            )
        val result =
            corrupt.refresh(
                TollRoadPackManifest(
                    region = "AU",
                    pack = "au-toll-roads",
                    version = "9.9.9",
                    downloadUrl = "https://example.invalid/bad.json",
                ),
            )
        assertTrue(result is TollRoadPackRefreshResult.Failed)
        assertEquals(previous, corrupt.cachedVersion())
    }

    @Test
    fun streamingDownloadUsesTmpThenAtomicPromote() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "dl_atomic_${System.nanoTime()}")
        dir.mkdirs()
        val dest = File(dir, "qld-1.0.0.json.gz")
        dest.writeText("previous-good")
        val downloader =
            com.truckie1.app.trips.UrlAddressPackDownloader(
                openStream = { "fresh-bytes".toByteArray() },
            )
        val result =
            downloader.downloadToFile(
                manifest = OwnedAddressPack.statePackSpecs().first().toManifest(),
                dest = dest,
                atomicInstall = true,
            )
        assertTrue(result.isSuccess)
        assertEquals("fresh-bytes", dest.readText())
        assertTrue(!File(dir, "qld-1.0.0.json.gz.tmp").exists())
    }
}
