package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPOutputStream

/**
 * Gherkin: features/tiled_address_pack_import.feature
 *
 * Published tile envelopes omit generatedAt. Atomic inflate must accept that
 * shape so first-run import is not marked Failed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressTileAtomicRefreshTest {

    @Test
    fun refreshTileAcceptsPublishedEnvelopeWithoutGeneratedAt() {
        val context = RuntimeEnvironment.getApplication()
        val json = AddressTileSqliteImportTest.tileAJson()
        val gzipped = gzip(json)
        val sha = AddressTileIntegrity.sha256Hex(gzipped)
        val store = AddressPackSqliteStore(
            context,
            dbName = "tile_atomic_${System.nanoTime()}.db",
        )
        val repo = CachedAddressPackRepository(
            context = context,
            downloader = UrlAddressPackDownloader(
                openStreamRaw = { ByteArrayInputStream(gzipped) },
            ),
            cacheDir = File(context.filesDir, "tile_atomic_${System.nanoTime()}"),
            sqliteStoreFactory = { store },
            atomicInstall = true,
            readyComplete = true,
            freeSpaceEnabled = false,
        )
        val spec = AddressTileSpec(
            tileId = AddressTileSqliteImportTest.TILE_A,
            minLat = -27.4,
            minLon = 152.9,
            maxLat = -27.1,
            maxLon = 153.1,
            version = "1.0.0",
            url = "https://example.invalid/${AddressTileSqliteImportTest.TILE_A}.json.gz",
            bytes = gzipped.size.toLong(),
            sha256 = sha,
            recordCount = 1,
        )

        val result = repo.refreshTile(spec)

        assertTrue(
            "published tile envelope must import, got $result",
            result is AddressPackRefreshResult.Updated,
        )
        assertEquals("1.0.0", store.tileVersion(AddressTileSqliteImportTest.TILE_A))
        store.close()
    }

    @Test
    fun refreshTileRejectsInvalidTileJsonWhenAtomicInstallOn() {
        val context = RuntimeEnvironment.getApplication()
        val gzipped = gzip("{not-json".toByteArray())
        val store = AddressPackSqliteStore(
            context,
            dbName = "tile_atomic_bad_${System.nanoTime()}.db",
        )
        val repo = CachedAddressPackRepository(
            context = context,
            downloader = UrlAddressPackDownloader(
                openStreamRaw = { ByteArrayInputStream(gzipped) },
            ),
            cacheDir = File(context.filesDir, "tile_atomic_bad_${System.nanoTime()}"),
            sqliteStoreFactory = { store },
            atomicInstall = true,
            readyComplete = true,
            freeSpaceEnabled = false,
        )
        val spec = AddressTileSpec(
            tileId = AddressTileSqliteImportTest.TILE_A,
            minLat = -27.4,
            minLon = 152.9,
            maxLat = -27.1,
            maxLon = 153.1,
            version = "1.0.0",
            url = "https://example.invalid/${AddressTileSqliteImportTest.TILE_A}.json.gz",
            bytes = gzipped.size.toLong(),
            sha256 = AddressTileIntegrity.sha256Hex(gzipped),
            recordCount = 1,
        )

        val result = repo.refreshTile(spec)

        assertTrue(result is AddressPackRefreshResult.Failed)
        assertEquals(null, store.tileVersion(AddressTileSqliteImportTest.TILE_A))
        store.close()
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }
}
