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
import java.io.File

/**
 * Gherkin: features/owned_au_address_pack.feature — ATNA-115 national G-NAF packs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class NationalAddressPackTest {

    private val source = AddressSource(
        name = "Geoscape G-NAF",
        url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
        retrievedAt = "2026-12-04",
    )

    private fun record(
        id: String,
        state: String,
        locality: String,
        street: String,
        number: String,
        postcode: String,
        lat: Double,
        lon: Double,
        unit: String? = null,
    ): AddressPackRecord = AddressPackRecord(
        id = id,
        lat = lat,
        lon = lon,
        formatted = listOfNotNull(
            unit?.let { "U$it" },
            number,
            street,
            locality,
            state,
            postcode,
        ).joinToString(" "),
        number = number,
        street = street,
        locality = locality,
        state = state,
        postcode = postcode,
        precision = if (unit != null) AddressPrecisionLevel.UNIT else AddressPrecisionLevel.HOUSE,
        source = source,
        unit = unit,
        gnafPid = id,
    )

    @Test
    fun defaultsOnAndListsEveryAuState() {
        assertTrue(OwnedAddressPack.DEFAULT_ENABLED)
        assertTrue(OwnedAddressPack.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertEquals("AU", OwnedAddressPack.REGION)
        assertEquals(
            listOf("ACT", "NSW", "NT", "QLD", "SA", "TAS", "VIC", "WA"),
            OwnedAddressPack.AU_STATES,
        )
        val specs = OwnedAddressPack.statePackSpecs()
        assertEquals(OwnedAddressPack.AU_STATES.size, specs.size)
        specs.forEach { spec ->
            assertTrue(spec.state in OwnedAddressPack.AU_STATES)
            assertTrue(spec.downloadUrl.startsWith("https://"))
            assertTrue(spec.downloadUrl.contains("${spec.state.lowercase()}-gnaf-"))
            assertTrue(OwnedAddressPack.isValidPackRegion(spec.state))
        }
        assertTrue(OwnedAddressPack.isValidPackRegion("AU"))
        assertFalse(OwnedAddressPack.isValidPackRegion("NZ"))
        val flags = LocalFeatureFlags()
        flags.seedIfAbsent(FlagKeys.OWNED_ADDRESS_PACK, OwnedAddressPack.DEFAULT_ENABLED)
        assertTrue(OwnedAddressPack.isEnabled(flags))
    }

    @Test
    fun nationalBootstrapAssetCoversEveryAuStateAndKallangurU21() {
        val context = RuntimeEnvironment.getApplication()
        val json = context.assets.open(OwnedAddressPack.ASSET_PATH).bufferedReader().use { it.readText() }
        val pack = AddressPackJson.parse(json)
        assertEquals("AU", pack.manifest.region)
        assertEquals(OwnedAddressPack.BOOTSTRAP_VERSION, pack.manifest.version)
        val states = pack.addresses.map { it.state.uppercase() }.toSet()
        assertEquals(OwnedAddressPack.AU_STATES.toSet(), states)
        assertTrue(pack.addresses.all { it.isPremisePrecise })
        assertTrue(pack.addresses.all { it.id.startsWith("GA") })
        val u21 = pack.addresses.single { it.id == "GAQLD163067541" }
        assertEquals("QLD", u21.state)
        assertEquals(-27.25532783, u21.lat, 1e-8)
        assertEquals(152.99620218, u21.lon, 1e-8)
    }

    @Test
    fun mergeStateSliceReplacesOnlyThatState() {
        val base = AddressPack(
            manifest = AddressPackManifest(
                region = "AU",
                version = "0.2.0-national-sample",
                generatedAt = "2026-12-04",
                source = source,
                recordCount = 2,
            ),
            addresses = listOf(
                record(
                    id = "GAQLD163067541",
                    state = "QLD",
                    locality = "Kallangur",
                    street = "Elsie Street",
                    number = "1-31",
                    postcode = "4503",
                    lat = -27.25532783,
                    lon = 152.99620218,
                    unit = "21",
                ),
                record(
                    id = "GANSW000000001",
                    state = "NSW",
                    locality = "Sydney",
                    street = "George Street",
                    number = "1",
                    postcode = "2000",
                    lat = -33.8,
                    lon = 151.2,
                ),
            ),
            source = AddressPackSource.BUNDLED_SAMPLE,
        )
        val nswRemote = AddressPack(
            manifest = AddressPackManifest(
                region = "NSW",
                version = "0.2.0",
                generatedAt = "2026-12-04",
                source = source,
                recordCount = 1,
                downloadUrl = OwnedAddressPack.statePackSpecs().first { it.state == "NSW" }.downloadUrl,
            ),
            addresses = listOf(
                record(
                    id = "GANSW999999999",
                    state = "NSW",
                    locality = "Parramatta",
                    street = "Church Street",
                    number = "10",
                    postcode = "2150",
                    lat = -33.81,
                    lon = 151.0,
                ),
            ),
            source = AddressPackSource.CACHE,
        )
        val merged = AddressPackMerge.mergeStateSlice(base, nswRemote)
        assertEquals("AU", merged.manifest.region)
        assertEquals("0.2.0", merged.manifest.version)
        assertEquals(2, merged.addresses.size)
        assertTrue(merged.addresses.any { it.id == "GAQLD163067541" })
        assertTrue(merged.addresses.any { it.id == "GANSW999999999" })
        assertFalse(merged.addresses.any { it.id == "GANSW000000001" })
        assertEquals(AddressPackSource.CACHE, merged.source)
    }

    @Test
    fun refreshStateSliceMergesIntoAuCache() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "address_packs_national_${System.nanoTime()}")
        val nswJson = """
            {
              "manifest": {
                "region": "NSW",
                "version": "0.2.0",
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
                  "id": "GANSW999999999",
                  "lat": -33.81,
                  "lon": 151.0,
                  "formatted": "10 Church Street Parramatta NSW 2150",
                  "number": "10",
                  "street": "Church Street",
                  "locality": "Parramatta",
                  "state": "NSW",
                  "postcode": "2150",
                  "precision": "house",
                  "source": {
                    "name": "Geoscape G-NAF",
                    "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                    "retrievedAt": "2026-12-04"
                  }
                }
              ]
            }
        """.trimIndent().toByteArray()
        val repo = CachedAddressPackRepository(
            context = context,
            downloader = FixedPayloadAddressPackDownloader(nswJson),
            cacheDir = dir,
        )
        val seeded = repo.loadActive()
        assertEquals("AU", seeded.manifest.region)
        assertTrue(seeded.addresses.any { it.id == "GAQLD163067541" })

        val nswSpec = OwnedAddressPack.statePackSpecs().first { it.state == "NSW" }
        val result = repo.refresh(nswSpec.toManifest())
        assertTrue(result is AddressPackRefreshResult.Updated)
        val updated = (result as AddressPackRefreshResult.Updated).pack
        assertEquals("AU", updated.manifest.region)
        assertTrue(updated.addresses.any { it.id == "GANSW999999999" })
        assertTrue(updated.addresses.any { it.state == "QLD" })
        assertTrue(updated.addresses.none { it.state == "NSW" && it.id != "GANSW999999999" })

        val index = AddressPackIndex.fromPack(updated)
        assertTrue(index.suggest("10 Church Street Parramatta").isNotEmpty())
        assertEquals("GANSW999999999", index.suggest("10 Church Street Parramatta").first().placeId)
    }
}
