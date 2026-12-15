package com.truckie1.app.packs

/**
 * Maps [PackUpdateFrequency] to WorkManager repeat / flex intervals.
 *
 * Flex ≈ 15% of the period (clamped to at least 1 day for Weekly/Monthly,
 * and to platform-safe values for Daily).
 */
object PackUpdateScheduleIntervals {
    private const val MS_PER_DAY: Long = 24L * 60L * 60L * 1000L
    private const val DAYS_DAILY: Long = 1L
    private const val DAYS_WEEKLY: Long = 7L
    private const val DAYS_MONTHLY: Long = 30L
    private const val FLEX_PERCENT: Long = 15L
    private const val PERCENT_BASE: Long = 100L
    private const val MIN_FLEX_DAYS_WHEN_MULTI_DAY: Long = 1L

    fun repeatIntervalDays(frequency: PackUpdateFrequency): Long = when (frequency) {
        PackUpdateFrequency.DAILY -> DAYS_DAILY
        PackUpdateFrequency.WEEKLY -> DAYS_WEEKLY
        PackUpdateFrequency.MONTHLY -> DAYS_MONTHLY
    }

    fun flexIntervalDays(frequency: PackUpdateFrequency): Long {
        val period = repeatIntervalDays(frequency)
        val fifteenPercent = (period * FLEX_PERCENT) / PERCENT_BASE
        return fifteenPercent.coerceAtLeast(
            if (period <= DAYS_DAILY) 0L else MIN_FLEX_DAYS_WHEN_MULTI_DAY,
        )
    }

    fun nextCheckAtMs(
        lastCheckedAtMs: Long,
        frequency: PackUpdateFrequency,
    ): Long = lastCheckedAtMs + repeatIntervalDays(frequency) * MS_PER_DAY
}
