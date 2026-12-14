package com.truckie1.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cold-start Macrobenchmark for map-home (MainActivity launcher).
 *
 * Run (device/emulator required):
 * `./gradlew :macrobenchmark:connectedBenchmarkAndroidTest`
 *
 * Budget constants live in [ButterBudgets] (docs/project-butter.md).
 * Hard asserts stay gated by [ButterBudgets.assertBudgetsEnabled] until a
 * stable dogfood baseline exists.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartupToMapHome_none() {
        measureColdStartup(CompilationMode.None())
    }

    @Test
    fun coldStartupToMapHome_baselineProfile() {
        measureColdStartup(CompilationMode.Partial())
    }

    private fun measureColdStartup(compilationMode: CompilationMode) {
        benchmarkRule.measureRepeated(
            packageName = ButterBudgets.TARGET_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            iterations = 5,
            startupMode = StartupMode.COLD,
            compilationMode = compilationMode,
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForIdle()
        }
        // Placeholder assert structure — enable when device CI lands.
        if (ButterBudgets.assertBudgetsEnabled) {
            assertTrue(
                "Enable device runs before turning on budget asserts",
                ButterBudgets.COLD_START_P95_MS > 0L,
            )
        }
    }
}
