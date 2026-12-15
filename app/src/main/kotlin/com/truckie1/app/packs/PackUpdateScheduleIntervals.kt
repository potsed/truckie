package com.truckie1.app.packs

/**
 * Maps [PackUpdateFrequency] to WorkManager repeat / flex intervals.
 *
 * Flex ≈ 15% of the period (clamped to at least 1 day for Weekly/Monthly,
 * and to platform-safe values for Daily).
 */
object PackUpdateScheduleIntervals {
    private const val MS_PER_DAY: Long = 24L * 60L * 60L * 1000L

    fun repeatIntervalDays(frequency: PackUpdateFrequency): Long = when (frequency) {
        PackUpdateFrequency.DAILY -> 1L
        PackUpdateFrequency.WEEKLY -> 7L
        PackUpdateFrequency.MONTHLY -> 30L
    }

    fun flexIntervalDays(frequency: PackUpdateFrequency): Long {
        val period = repeatIntervalDays(frequency)
        val fifteenPercent = (period * 15L) / 100L
        return fifteenPercent.coerceAtLeast(if (period <= 1L) 0L else 1L)
    }

    fun nextCheckAtMs(
        lastCheckedAtMs: Long,
        frequency: PackUpdateFrequency,
    ): Long = lastCheckedAtMs + repeatIntervalDays(frequency) * MS_PER_DAY
}
