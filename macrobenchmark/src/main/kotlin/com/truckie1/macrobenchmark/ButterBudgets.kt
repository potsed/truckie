package com.truckie1.macrobenchmark

/**
 * Performance budgets mirrored from docs/project-butter.md.
 *
 * Macrobenchmarks use these as assert thresholds once device runs are stable.
 * [assertBudgetsEnabled] stays false until dogfood baselines are recorded —
 * structure is ready; enable when CI has a device farm.
 */
object ButterBudgets {
    const val TARGET_PACKAGE: String = "com.truckie1.app"

    /** Cold start → interactive map-home (P50 dogfood phone). */
    const val COLD_START_P50_MS: Long = 2_500L

    /** Cold start → interactive map-home (P95 dogfood phone). */
    const val COLD_START_P95_MS: Long = 4_000L

    /** Screen transition (tab / Settings) perceived budget. */
    const val SCREEN_TRANSITION_MS: Long = 300L

    /** Frame time budget at 60 Hz. */
    const val FRAME_BUDGET_MS: Double = 16.7

    /** Jank: share of frames slower than 32 ms. */
    const val JANK_FRAME_SHARE_MAX: Double = 0.05

    /** Input → first UI response. */
    const val INPUT_LATENCY_MS: Long = 100L

    /** Local SQLite address suggest P50 after debounce. */
    const val ADDRESS_SUGGEST_P50_MS: Long = 150L

    /**
     * When true, [StartupBenchmark] fails if TTID exceeds [COLD_START_P95_MS].
     * Kept off until Macrobenchmark device runs establish a stable baseline.
     */
    const val assertBudgetsEnabled: Boolean = false

    fun coldStartWithinP95(timeToInitialDisplayMs: Double): Boolean =
        timeToInitialDisplayMs <= COLD_START_P95_MS.toDouble()

    fun coldStartWithinP50(timeToInitialDisplayMs: Double): Boolean =
        timeToInitialDisplayMs <= COLD_START_P50_MS.toDouble()
}
