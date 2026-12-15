package com.truckie1.app.packs

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gherkin: Application.onCreate must not start bridge/toll raw Threads
 * or enqueue pack-update periodic work.
 */
class PackUpdateNoOnCreateThreadTest {
    @Test
    fun truckieAppDoesNotStartPackRefreshThreads() {
        val text = readRepoFile("app/src/main/kotlin/com/truckie1/app/TruckieApp.kt")
        assertFalse(
            "TruckieApp must not start au-low-bridges-pack-refresh Thread",
            text.contains("au-low-bridges-pack-refresh"),
        )
        assertFalse(
            "TruckieApp must not start au-toll-roads-pack-refresh Thread",
            text.contains("au-toll-roads-pack-refresh"),
        )
        assertFalse(
            "TruckieApp must not enqueue pack-update-check from onCreate",
            text.contains("PackUpdateScheduler.enqueue"),
        )
        assertFalse(
            "TruckieApp must not call PackUpdateScheduleGate from onCreate",
            text.contains("PackUpdateScheduleGate"),
        )
    }

    @Test
    fun mainActivitySchedulesAfterResume() {
        val text = readRepoFile("app/src/main/kotlin/com/truckie1/app/MainActivity.kt")
        assertTrue(text.contains("PackUpdateScheduleGate.ensureScheduledAfterAppLoad"))
        assertTrue(text.contains("override fun onResume()"))
    }

    private fun readRepoFile(relativeFromRoot: String): String {
        val fromRoot = File(relativeFromRoot)
        if (fromRoot.isFile) return fromRoot.readText()
        val fromApp = File("../$relativeFromRoot")
        if (fromApp.isFile) return fromApp.canonicalFile.readText()
        error("Missing repo file: $relativeFromRoot")
    }
}
