package com.truckie1.app.packs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Gherkin: features/pack_atomic_install.feature — stage .tmp then rename.
 */
class AtomicFilesTest {
    @get:Rule
    val tmp: TemporaryFolder = TemporaryFolder()

    @Test
    fun writeTextStagesThenRenamesLeavingNoTmp() {
        val target = File(tmp.root, "pack.json")
        AtomicFiles.writeText(target, """{"version":"1.0.0"}""")
        assertTrue(target.isFile)
        assertEquals("""{"version":"1.0.0"}""", target.readText())
        assertFalse(File(tmp.root, "pack.json.tmp").exists())
        assertFalse(File(tmp.root, "pack.json.old").exists())
    }

    @Test
    fun replaceKeepsPreviousPackWhenStagedMissing() {
        val target = File(tmp.root, "bridges.json")
        target.writeText("""[{"id":"kept"}]""")
        val staged = File(tmp.root, "bridges.json.tmp")
        // Staged never created — replace must fail closed and keep previous.
        val ok = AtomicFiles.replace(staged, target)
        assertFalse(ok)
        assertEquals("""[{"id":"kept"}]""", target.readText())
        assertFalse(File(tmp.root, "bridges.json.old").exists())
    }

    @Test
    fun replaceSwapsStagedOverExistingAndRemovesOld() {
        val target = File(tmp.root, "manifest.json")
        target.writeText("""{"version":"0.1.0-sample"}""")
        val staged = File(tmp.root, "manifest.json.tmp")
        staged.writeText("""{"version":"1.0.0"}""")
        assertTrue(AtomicFiles.replace(staged, target))
        assertEquals("""{"version":"1.0.0"}""", target.readText())
        assertFalse(staged.exists())
        assertFalse(File(tmp.root, "manifest.json.old").exists())
    }

    @Test
    fun writeBytesCreatesParentDirs() {
        val target = File(tmp.root, "nested/dir/pack.json")
        AtomicFiles.writeBytes(target, "ok".toByteArray())
        assertTrue(target.isFile)
        assertEquals("ok", target.readText())
    }
}
