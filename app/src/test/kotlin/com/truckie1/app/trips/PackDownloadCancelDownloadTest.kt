package com.truckie1.app.trips

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.InputStream

/**
 * Gherkin: features/cancel_pack_downloads.feature — cancel stops the HTTP
 * stream and leaves a previously finished pack file in place.
 */
class PackDownloadCancelDownloadTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Before
    fun reset() {
        PackDownloadCancelSession.resetForTests()
    }

    @Test
    fun downloadToFileStopsOnCancelAndKeepsFinishedDest() {
        val dest = temp.newFile("tile.json.gz")
        val finished = byteArrayOf(1, 2, 3, 4)
        dest.writeBytes(finished)
        val payload = ByteArray(200_000) { 9 }
        val downloader = UrlAddressPackDownloader(
            openStreamRaw = {
                object : InputStream() {
                    private var offset = 0
                    private var reads = 0
                    override fun read(): Int {
                        val one = ByteArray(1)
                        val n = read(one, 0, 1)
                        return if (n <= 0) -1 else one[0].toInt() and 0xff
                    }

                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        if (offset >= payload.size) return -1
                        val n = minOf(len, payload.size - offset)
                        payload.copyInto(b, off, offset, offset + n)
                        offset += n
                        reads += 1
                        if (reads == 1) PackDownloadCancelSession.cancel()
                        return n
                    }
                }
            },
        )
        val result = downloader.downloadToFile(
            manifest = AddressPackManifest(
                region = "AU",
                version = "1.0.0",
                generatedAt = "2026-01-01T00:00:00Z",
                source = AddressSource(
                    name = "G-NAF",
                    url = "https://example.test/gnaf",
                    retrievedAt = "2026-01-01",
                ),
                recordCount = 1,
                downloadUrl = "https://example.test/tile.json.gz",
            ),
            dest = dest,
            atomicInstall = true,
        )
        assertTrue(result.isFailure)
        assertTrue(PackDownloadCancelSession.isCancelled())
        assertArrayEquals(finished, dest.readBytes())
        val staged = File(dest.parentFile, dest.name + ".tmp")
        assertFalse(staged.exists())
    }
}
