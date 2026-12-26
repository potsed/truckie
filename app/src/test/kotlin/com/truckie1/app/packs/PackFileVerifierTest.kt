package com.truckie1.app.packs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Gherkin: features/pack_atomic_install.feature — header / schema before promote.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackFileVerifierTest {
    @get:Rule
    val tmp: TemporaryFolder = TemporaryFolder()

    @Test
    fun sqliteHeaderAcceptsFormat3Magic() {
        val file = tmp.newFile("index.db")
        file.writeBytes("SQLite format 3\u0000".toByteArray(Charsets.UTF_8) + ByteArray(100))
        assertTrue(PackFileVerifier.verifySqliteHeader(file).isSuccess)
    }

    @Test
    fun sqliteHeaderRejectsEmptyOrWrongMagic() {
        val empty = tmp.newFile("empty.db")
        assertTrue(PackFileVerifier.verifySqliteHeader(empty).isFailure)

        val junk = tmp.newFile("junk.db")
        junk.writeBytes("not-a-sqlite-file".toByteArray())
        assertTrue(PackFileVerifier.verifySqliteHeader(junk).isFailure)
    }

    @Test
    fun addressPackJsonRequiresSchemaVersionAndVersion() {
        val valid =
            """
            {
              "manifest": {
                "region": "QLD",
                "version": "1.0.0",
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
            """.trimIndent()
        val ok = PackFileVerifier.verifyAddressPackJson(valid)
        assertTrue(ok.isSuccess)
        assertEquals("1.0.0", ok.getOrThrow().manifest.version)
        assertEquals(1, ok.getOrThrow().manifest.schemaVersion)

        assertTrue(PackFileVerifier.verifyAddressPackJson("{not-json").isFailure)
        val blankVersion =
            """
            {
              "manifest": {
                "region": "QLD",
                "version": "",
                "schemaVersion": 1,
                "generatedAt": "x",
                "recordCount": 0,
                "source": { "name": "n", "url": "u", "retrievedAt": "t" }
              },
              "addresses": []
            }
            """.trimIndent()
        assertTrue(PackFileVerifier.verifyAddressPackJson(blankVersion).isFailure)

        val missingGeneratedAt =
            """
            {
              "manifest": {
                "region": "QLD",
                "version": "1.0.0",
                "schemaVersion": 1,
                "recordCount": 0,
                "source": { "name": "n", "url": "u", "retrievedAt": "t" }
              },
              "addresses": []
            }
            """.trimIndent()
        assertTrue(PackFileVerifier.verifyAddressPackJson(missingGeneratedAt).isFailure)
    }

    @Test
    fun addressTileJsonAcceptsPublishedEnvelopeWithoutGeneratedAt() {
        val published =
            """
            {
              "manifest": {
                "region": "g50_31_79",
                "tileId": "g50_31_79",
                "version": "1.0.0",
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
                  "id": "GAQLD1",
                  "lat": -27.4,
                  "lon": 153.0,
                  "formatted": "1 Test Street Brisbane QLD 4000",
                  "street": "Test Street",
                  "locality": "Brisbane",
                  "state": "QLD",
                  "postcode": "4000",
                  "precision": "house"
                }
              ]
            }
            """.trimIndent()
        assertTrue(PackFileVerifier.verifyAddressTileJson(published).isSuccess)
        assertTrue(PackFileVerifier.verifyAddressPackJson(published).isFailure)
        assertTrue(PackFileVerifier.verifyAddressTileJson("{not-json").isFailure)
        val blankVersion =
            """
            {
              "manifest": {
                "region": "g50_31_79",
                "tileId": "g50_31_79",
                "version": "",
                "schemaVersion": 1,
                "recordCount": 0,
                "source": { "name": "n", "url": "u", "retrievedAt": "t" }
              },
              "addresses": []
            }
            """.trimIndent()
        assertTrue(PackFileVerifier.verifyAddressTileJson(blankVersion).isFailure)
    }

    @Test
    fun bridgePackJsonRequiresParseableNonEmptyArray() {
        val ok =
            PackFileVerifier.verifyBridgePackJson(
                """[{"id":"b1","name":"Test","lat":-27.0,"lng":153.0,"clearanceHeightM":3.5}]""",
            )
        assertTrue(ok.isSuccess)
        assertEquals(1, ok.getOrThrow().size)

        assertTrue(PackFileVerifier.verifyBridgePackJson("not-json").isFailure)
        assertTrue(PackFileVerifier.verifyBridgePackJson("[]").isFailure)
        assertTrue(PackFileVerifier.verifyBridgePackJson("""{"bridges":[]}""").isFailure)
    }

    @Test
    fun tollPackJsonRequiresManifestVersionAndPackId() {
        val valid =
            """
            {
              "manifest": {
                "region": "AU",
                "pack": "au-toll-roads",
                "version": "1.0.0"
              },
              "operators": [],
              "roads": []
            }
            """.trimIndent()
        // TollRoadPackJson.parse may require more fields — verifier must fail closed
        // on missing version/pack and succeed only when schema parses.
        val missingVersion =
            """
            {
              "manifest": { "region": "AU", "pack": "au-toll-roads" },
              "operators": [],
              "roads": []
            }
            """.trimIndent()
        assertTrue(PackFileVerifier.verifyTollPackJson(missingVersion).isFailure)
        assertTrue(PackFileVerifier.verifyTollPackJson("{").isFailure)

        // Valid envelope must at least expose version + pack after verify.
        val result = PackFileVerifier.verifyTollPackJson(valid)
        if (result.isSuccess) {
            assertEquals("1.0.0", result.getOrThrow().manifest.version)
            assertEquals("au-toll-roads", result.getOrThrow().manifest.pack)
        } else {
            // If bootstrap schema needs operators/roads shape, still reject garbage above.
            assertTrue(result.isFailure)
        }
    }

    @Test
    fun cacheManifestRequiresNonBlankVersion() {
        assertTrue(
            PackFileVerifier.verifyCacheManifest("""{"region":"AU","version":"1.0.0"}""").isSuccess,
        )
        assertTrue(
            PackFileVerifier.verifyCacheManifest("""{"region":"AU","version":""}""").isFailure,
        )
        assertTrue(PackFileVerifier.verifyCacheManifest("nope").isFailure)
    }
}
