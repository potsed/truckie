package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys

/**
 * Project Butter measurement tooling catalog — module wiring + budgets SoT
 * for unit tests (docs/project-butter.md).
 *
 * Macrobenchmark / Baseline Profile modules are Gradle `com.android.test`
 * producers; this catalog asserts their presence and documents run commands.
 */
object ButterToolingCatalog {
    const val APP_PACKAGE: String = "com.truckie1.app"
    const val MACROBENCHMARK_MODULE: String = ":macrobenchmark"
    const val BASELINE_PROFILE_MODULE: String = ":baselineprofile"

    const val GENERATE_BASELINE_PROFILE_TASK: String =
        ":app:generateReleaseBaselineProfile"
    const val MACROBENCHMARK_CONNECTED_TASK: String =
        ":macrobenchmark:connectedBenchmarkAndroidTest"
    const val MACROBENCHMARK_BUDGET_SMOKE_TEST: String =
        "com.truckie1.app.ui.ButterToolingCatalogTest"

    /** Budgets mirrored from docs/project-butter.md / :macrobenchmark ButterBudgets. */
    const val COLD_START_P50_MS: Long = 2_500L
    const val COLD_START_P95_MS: Long = 4_000L
    const val SCREEN_TRANSITION_MS: Long = 300L
    const val FRAME_BUDGET_MS: Double = 16.7
    const val JANK_FRAME_SHARE_MAX: Double = 0.05
    const val INPUT_LATENCY_MS: Long = 100L
    const val ADDRESS_SUGGEST_P50_MS: Long = 150L

    const val usesProfileInstaller: Boolean = true
    const val usesBaselineProfilePlugin: Boolean = true
    const val r8MinifyEnabledInThisPr: Boolean = false
    const val criticalJourney: String = "cold_startup_to_map_home"

    const val JANK_STATS_FLAG: String = FlagKeys.JANK_STATS
    const val JANK_STATS_DEFAULT_ENABLED: Boolean = false

    fun coldStartWithinP50(timeToInitialDisplayMs: Double): Boolean =
        timeToInitialDisplayMs <= COLD_START_P50_MS.toDouble()

    fun coldStartWithinP95(timeToInitialDisplayMs: Double): Boolean =
        timeToInitialDisplayMs <= COLD_START_P95_MS.toDouble()
}
