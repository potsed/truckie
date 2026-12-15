package com.truckie1.app.trips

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
 * Gherkin: features/pack_ready_complete.feature — tiny fixtures only.
 * No full G-NAF / network downloads.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackReadyCompleteTest {
    private fun tinyStateJson(
        state: String,
        version: String = "1.0.0",
    ): ByteArray =
        """
        {
          "manifest": {
            "region": "$state",
            "version": "$version",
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
    fun corruptManifestIsUnreadableNotMissing() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "addr_ready_${System.nanoTime()}")
        dir.mkdirs()
        File(dir, CachedAddressPackRepository.MANIFEST_FILE).writeText("{not-json")
        val repo =
            CachedAddressPackRepository(
                context = context,
                cacheDir = dir,
                readyComplete = true,
            )
        assertTrue(repo.readManifest() is PackManifestRead.Unreadable)
    }

    @Test
    fun smallSliceImportFailureReturnsFailed() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "addr_fail_${System.nanoTime()}")
        val downloader =
            AddressPackDownloader {
                Result.success(tinyStateJson("QLD"))
            }
        val repo =
            CachedAddressPackRepository(
                context = context,
                downloader = downloader,
                cacheDir = dir,
                sqliteStoreFactory = {
                    error("SQLite import boom")
                },
                readyComplete = true,
            )
        repo.loadActive()
        val result =
            repo.refresh(
                OwnedAddressPack.statePackSpecs().first { it.state == "QLD" }.toManifest(),
            )
        assertTrue(result is AddressPackRefreshResult.Failed)
        assertEquals(
            "SQLite import boom",
            (result as AddressPackRefreshResult.Failed).reason,
        )
    }
}
