package com.truckie1.app.packs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Gherkin: features/pack_ready_complete.feature — Missing ≠ Unreadable. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PackManifestReaderTest {
    @Test
    fun missingFileIsMissing() {
        val dir = File(RuntimeEnvironment.getApplication().filesDir, "mf_${System.nanoTime()}")
        val file = File(dir, "manifest.json")
        assertEquals(PackManifestRead.Missing, PackManifestReader.read(file))
    }

    @Test
    fun validJsonIsOk() {
        val dir = File(RuntimeEnvironment.getApplication().filesDir, "mf_${System.nanoTime()}")
        dir.mkdirs()
        val file = File(dir, "manifest.json")
        file.writeText("""{"region":"AU","version":"1.0.0"}""")
        val read = PackManifestReader.read(file)
        assertTrue(read is PackManifestRead.Ok)
        assertEquals("1.0.0", (read as PackManifestRead.Ok).json.getString("version"))
    }

    @Test
    fun corruptJsonIsUnreadableNotMissing() {
        val dir = File(RuntimeEnvironment.getApplication().filesDir, "mf_${System.nanoTime()}")
        dir.mkdirs()
        val file = File(dir, "manifest.json")
        file.writeText("{not-json")
        val read = PackManifestReader.read(file)
        assertTrue(read is PackManifestRead.Unreadable)
    }
}
