package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Gherkin: features/project_butter_baseline.feature —
 * Macrobenchmark + Baseline Profile module wiring (no emulator required).
 */
class ButterToolingCatalogTest {

    @Test
    fun modulesAndTasksAreDocumented() {
        assertEquals("com.truckie1.app", ButterToolingCatalog.APP_PACKAGE)
        assertEquals(":macrobenchmark", ButterToolingCatalog.MACROBENCHMARK_MODULE)
        assertEquals(":baselineprofile", ButterToolingCatalog.BASELINE_PROFILE_MODULE)
        assertEquals(
            ":app:generateReleaseBaselineProfile",
            ButterToolingCatalog.GENERATE_BASELINE_PROFILE_TASK,
        )
        assertEquals(
            ":macrobenchmark:connectedBenchmarkAndroidTest",
            ButterToolingCatalog.MACROBENCHMARK_CONNECTED_TASK,
        )
        assertTrue(ButterToolingCatalog.usesProfileInstaller)
        assertTrue(ButterToolingCatalog.usesBaselineProfilePlugin)
        assertFalse(ButterToolingCatalog.r8MinifyEnabledInThisPr)
        assertEquals("cold_startup_to_map_home", ButterToolingCatalog.criticalJourney)
    }

    @Test
    fun budgetsMatchDocsAndMacrobenchmarkConstants() {
        assertEquals(2_500L, ButterToolingCatalog.COLD_START_P50_MS)
        assertEquals(4_000L, ButterToolingCatalog.COLD_START_P95_MS)
        assertEquals(300L, ButterToolingCatalog.SCREEN_TRANSITION_MS)
        assertEquals(16.7, ButterToolingCatalog.FRAME_BUDGET_MS, 0.001)
        assertEquals(0.05, ButterToolingCatalog.JANK_FRAME_SHARE_MAX, 0.0001)
        assertEquals(100L, ButterToolingCatalog.INPUT_LATENCY_MS)
        assertEquals(150L, ButterToolingCatalog.ADDRESS_SUGGEST_P50_MS)
    }

    @Test
    fun gradleSettingsIncludesMeasurementModules() {
        val settings = File("../settings.gradle.kts").takeIf { it.isFile }
            ?: File("settings.gradle.kts")
        val text = settings.readText()
        assertTrue(text.contains("\":macrobenchmark\""))
        assertTrue(text.contains("\":baselineprofile\""))
    }

    @Test
    fun measurementModuleBuildFilesExist() {
        fun moduleBuild(name: String): File =
            File("../$name/build.gradle.kts").takeIf { it.isFile }
                ?: File("$name/build.gradle.kts")
        assertTrue(moduleBuild("macrobenchmark").isFile)
        assertTrue(moduleBuild("baselineprofile").isFile)
    }

    @Test
    fun jankStatsFlagDefaultsOff() {
        assertEquals(FlagKeys.JANK_STATS, ButterToolingCatalog.JANK_STATS_FLAG)
        assertEquals("ff_jank_stats", FlagKeys.JANK_STATS)
        assertFalse(ButterToolingCatalog.JANK_STATS_DEFAULT_ENABLED)
        val flags = LocalFeatureFlags()
        assertFalse(JankStatsCatalog.isEnabled(flags))
        JankStatsCatalog.seedDefaults(flags)
        assertFalse(flags.isEnabled(FlagKeys.JANK_STATS))
        flags.setEnabled(FlagKeys.JANK_STATS, true)
        assertTrue(JankStatsCatalog.isEnabled(flags))
    }

    @Test
    fun budgetHelpersClassifySamples() {
        assertTrue(ButterToolingCatalog.coldStartWithinP50(2_400.0))
        assertFalse(ButterToolingCatalog.coldStartWithinP50(2_600.0))
        assertTrue(ButterToolingCatalog.coldStartWithinP95(3_900.0))
        assertFalse(ButterToolingCatalog.coldStartWithinP95(4_100.0))
    }
}
