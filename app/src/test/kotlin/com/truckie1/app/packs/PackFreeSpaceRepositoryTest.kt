package com.truckie1.app.packs

import com.truckie1.app.trips.AddressPackDownloader
import com.truckie1.app.trips.AddressPackRefreshResult
import com.truckie1.app.trips.CachedAddressPackRepository
import com.truckie1.app.trips.OwnedAddressPack
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Gherkin: features/pack_free_space.feature — refresh refuses before download
 * when usable space is under 1.3× expected compressed size.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackFreeSpaceRepositoryTest {
    private fun tinyStateJson(state: String): ByteArray =
        """
        {
          "manifest": {
            "region": "$state",
            "version": "1.0.0",
            "generatedAt": "2026-12-15",
            "schemaVersion": 1,
            "recordCount": 1,
            "source": {
              "name": "Geoscape G-NAF",
              "url": "https://example.test/gnaf",
              "retrievedAt": "2026-12-15"
            }
          },
          "addresses": [
            {
              "id": "GA${state}1",
              "lat": -27.0,
              "lon": 153.0,
              "formatted": "1 Tiny St Sample $state 4000",
              "number": "1",
              "street": "Tiny Street",
              "locality": "Sample",
              "state": "$state",
              "postcode": "4000",
              "precision": "house",
              "source": {
                "name": "Geoscape G-NAF",
                "url": "https://example.test/gnaf",
                "retrievedAt": "2026-12-15"
              }
            }
          ]
        }
        """.trimIndent().toByteArray()

    @Test
    fun refreshRefusesWhenFreeSpaceBelowOnePointThreeTimesExpected() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "addr_free_${System.nanoTime()}")
        val downloaded = AtomicBoolean(false)
        val expected = OwnedAddressPack.expectedCompressedBytesFor("QLD")!!
        val required = PackFreeSpaceGate.requiredBytes(expected)
        val downloader =
            AddressPackDownloader {
                downloaded.set(true)
                Result.success(tinyStateJson("QLD"))
            }
        val repo =
            CachedAddressPackRepository(
                context = context,
                downloader = downloader,
                cacheDir = dir,
                freeSpaceEnabled = true,
                usableBytes = { required - 1L },
            )
        repo.loadActive()
        val result =
            repo.refresh(
                OwnedAddressPack.statePackSpecs().first { it.state == "QLD" }.toManifest(),
            )
        assertTrue(result is AddressPackRefreshResult.Failed)
        assertTrue(
            (result as AddressPackRefreshResult.Failed).reason.contains("Not enough free space"),
        )
        assertFalse("download must not start when free-space gate refuses", downloaded.get())
    }

    @Test
    fun refreshAllowsWhenFlagOffEvenWithZeroUsableSpace() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "addr_free_off_${System.nanoTime()}")
        val downloader =
            AddressPackDownloader {
                Result.success(tinyStateJson("ACT"))
            }
        val repo =
            CachedAddressPackRepository(
                context = context,
                downloader = downloader,
                cacheDir = dir,
                freeSpaceEnabled = false,
                usableBytes = { 0L },
            )
        repo.loadActive()
        val result =
            repo.refresh(
                OwnedAddressPack.statePackSpecs().first { it.state == "ACT" }.toManifest(),
            )
        assertTrue(result is AddressPackRefreshResult.Updated)
    }
}
