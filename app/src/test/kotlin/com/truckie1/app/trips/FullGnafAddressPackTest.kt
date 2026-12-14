package com.truckie1.app.trips

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPOutputStream

/**
 * Gherkin: features/owned_au_address_pack.feature — ATNA-146 full G-NAF packs.
 *
 * Extends #100 national catalog/remote wiring: remote assets are **full**
 * per-state G-NAF Release packs (`.json.gz`), not tiny bootstrap samples.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class FullGnafAddressPackTest {

    @Test
    fun remoteCatalogAdvertisesFullNonSampleStatePacks() {
        assertTrue(OwnedAddressPack.DEFAULT_ENABLED)
        assertEquals(AddressPackCoverage.FULL, OwnedAddressPack.COVERAGE)
        assertFalse(OwnedAddressPack.REMOTE_VERSION.endsWith("-sample"))
        assertEquals("1.0.0", OwnedAddressPack.REMOTE_VERSION)
        assertTrue(OwnedAddressPack.DOWNLOAD_URL.endsWith(".json.gz"))
        assertTrue(OwnedAddressPack.DOWNLOAD_URL.contains("address-pack-v1.0.0"))

        val specs = OwnedAddressPack.statePackSpecs()
        assertEquals(OwnedAddressPack.AU_STATES, specs.map { it.state })
        specs.forEach { spec ->
            assertEquals(OwnedAddressPack.REMOTE_VERSION, spec.remoteVersion)
            assertTrue(spec.downloadUrl.startsWith("https://"))
            assertTrue(
                "expected .json.gz asset for ${spec.state}, got ${spec.downloadUrl}",
                spec.downloadUrl.endsWith(".json.gz"),
            )
            assertTrue(spec.downloadUrl.contains("address-pack-v${OwnedAddressPack.REMOTE_VERSION}"))
            assertTrue(spec.downloadUrl.contains("${spec.state.lowercase()}-gnaf-"))
            assertEquals(AddressPackCoverage.FULL, spec.coverage)
        }
    }

    @Test
    fun gzipDownloaderInflatesJsonGzPayload() {
        val json = """
            {
              "manifest": {
                "region": "ACT",
                "version": "1.0.0",
                "generatedAt": "2026-12-04",
                "schemaVersion": 1,
                "recordCount": 1,
                "source": {
                  "name": "Geoscape G-NAF",
                  "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                  "retrievedAt": "2026-12-04"
                }
              },
              "addresses": [
                {
                  "id": "GAACT714848679",
                  "lat": -35.1987871,
                  "lon": 149.01377563,
                  "formatted": "19 Westall Place Dunlop ACT 2615",
                  "number": "19",
                  "street": "Westall Place",
                  "locality": "Dunlop",
                  "state": "ACT",
                  "postcode": "2615",
                  "precision": "house",
                  "source": {
                    "name": "Geoscape G-NAF",
                    "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                    "retrievedAt": "2026-12-04"
                  }
                }
              ]
            }
        """.trimIndent()
        val gzipped = gzip(json.toByteArray(Charsets.UTF_8))
        val downloader = UrlAddressPackDownloader(openStream = { gzipped })
        val manifest = OwnedAddressPack.statePackSpecs()
            .first { it.state == "ACT" }
            .toManifest()
        val bytes = downloader.download(manifest).getOrThrow()
        val pack = AddressPackJson.parse(bytes.toString(Charsets.UTF_8))
        assertEquals("ACT", pack.manifest.region)
        assertEquals("GAACT714848679", pack.addresses.single().id)
    }

    @Test
    fun refreshAllStatePacksStoresEveryAuStateLocally() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "address_packs_full_${System.nanoTime()}")
        val payloads = OwnedAddressPack.AU_STATES.associateWith { state ->
            gzip(
                """
                {
                  "manifest": {
                    "region": "$state",
                    "version": "1.0.0",
                    "generatedAt": "2026-12-04",
                    "schemaVersion": 1,
                    "recordCount": 1,
                    "source": {
                      "name": "Geoscape G-NAF",
                      "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                      "retrievedAt": "2026-12-04"
                    }
                  },
                  "addresses": [
                    {
                      "id": "GA${state}100000001",
                      "lat": -27.0,
                      "lon": 153.0,
                      "formatted": "1 Full Street Sample $state 4000",
                      "number": "1",
                      "street": "Full Street",
                      "locality": "Sample",
                      "state": "$state",
                      "postcode": "4000",
                      "precision": "house",
                      "source": {
                        "name": "Geoscape G-NAF",
                        "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                        "retrievedAt": "2026-12-04"
                      }
                    }
                  ]
                }
                """.trimIndent().toByteArray(Charsets.UTF_8),
            )
        }
        var downloads = 0
        val downloader = AddressPackDownloader { manifest ->
            downloads += 1
            val state = manifest.region.trim().uppercase()
            Result.success(payloads.getValue(state))
        }
        val repo = CachedAddressPackRepository(
            context = context,
            downloader = downloader,
            cacheDir = dir,
        )
        val seeded = repo.loadActive()
        assertTrue(seeded.manifest.version.endsWith("-sample"))

        val results = repo.refreshAllStatePacks(OwnedAddressPack.statePackSpecs())
        assertEquals(OwnedAddressPack.AU_STATES.size, results.size)
        assertTrue(results.all { it is AddressPackRefreshResult.Updated })
        assertEquals(OwnedAddressPack.AU_STATES.size, downloads)

        val active = repo.loadActive()
        assertEquals("AU", active.manifest.region)
        assertEquals("1.0.0", active.manifest.version)
        assertFalse(active.manifest.version.endsWith("-sample"))
        assertEquals(
            OwnedAddressPack.AU_STATES.toSet(),
            active.addresses.map { it.state.uppercase() }.toSet(),
        )
        assertEquals(OwnedAddressPack.AU_STATES.size, active.addresses.size)
        val downloadsBeforeReload = downloads
        repo.loadActive()
        assertEquals("loadActive must not network", downloadsBeforeReload, downloads)

        val index = AddressPackIndex.fromPack(active)
        val qldHits = index.suggest("1 Full Street Sample QLD", limit = 8)
            .filter { it.placeId == "GAQLD100000001" }
        assertTrue("expected QLD full-pack row in suggestions", qldHits.isNotEmpty())
        assertEquals("GAQLD100000001", qldHits.first().placeId)

        val flags = LocalFeatureFlags()
        flags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, true)
        assertTrue(OwnedAddressPack.isEnabled(flags))
    }

    private fun gzip(raw: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(raw) }
        return out.toByteArray()
    }
}
