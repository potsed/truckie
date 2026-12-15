package com.truckie1.app.packs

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
 * Robolectric filesDir paths are stricter than JUnit TemporaryFolder — guard
 * AtomicFiles against File.renameTo / sync flakes seen in CI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AtomicFilesRobolectricTest {
    @Test
    fun writeTextPromotesUnderRobolectricFilesDir() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "atomic_robo_${System.nanoTime()}")
        val target = File(dir, "manifest.json")
        AtomicFiles.writeText(target, """{"version":"1.0.0"}""")
        assertTrue(target.isFile)
        assertEquals("""{"version":"1.0.0"}""", target.readText())
        assertFalse(File(dir, "manifest.json.tmp").exists())
        assertFalse(File(dir, "manifest.json.old").exists())
    }

    @Test
    fun writeTextReplacesExistingUnderRobolectricFilesDir() {
        val context = RuntimeEnvironment.getApplication()
        val dir = File(context.filesDir, "atomic_robo_${System.nanoTime()}")
        val target = File(dir, "bridges.json")
        AtomicFiles.writeText(target, """[{"id":"a"}]""")
        AtomicFiles.writeText(target, """[{"id":"b"}]""")
        assertEquals("""[{"id":"b"}]""", target.readText())
        assertFalse(File(dir, "bridges.json.tmp").exists())
        assertFalse(File(dir, "bridges.json.old").exists())
    }
}
