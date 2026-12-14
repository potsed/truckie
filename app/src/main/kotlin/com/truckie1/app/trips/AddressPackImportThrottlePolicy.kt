package com.truckie1.app.trips

/**
 * Pure decision for [AddressPackImportThrottle] (Project Butter).
 *
 * Priority (first match wins after charging short-circuit):
 * 1. Charging → FullSpeed
 * 2. Recent user interaction → Pause
 * 3. Battery saver (not charging) → Pause
 * 4. Low battery (not charging) → Slow
 * 5. Else → FullSpeed
 */
enum class AddressPackImportThrottleMode {
    FullSpeed,
    Slow,
    Pause,
}

data class AddressPackImportThrottleSignals(
    val nowMs: Long,
    val lastUserInteractionMs: Long?,
    val powerSaveMode: Boolean,
    val charging: Boolean,
    val batteryPercent: Int?,
)

object AddressPackImportThrottlePolicy {
    fun decide(
        signals: AddressPackImportThrottleSignals,
        interactionQuietMs: Long = AddressPackImportThrottleCatalog.INTERACTION_QUIET_MS,
        lowBatteryPercent: Int = AddressPackImportThrottleCatalog.LOW_BATTERY_PERCENT,
    ): AddressPackImportThrottleMode {
        if (signals.charging) return AddressPackImportThrottleMode.FullSpeed
        val last = signals.lastUserInteractionMs
        if (last != null && signals.nowMs - last < interactionQuietMs) {
            return AddressPackImportThrottleMode.Pause
        }
        if (signals.powerSaveMode) return AddressPackImportThrottleMode.Pause
        val pct = signals.batteryPercent
        if (pct != null && pct <= lowBatteryPercent) {
            return AddressPackImportThrottleMode.Slow
        }
        return AddressPackImportThrottleMode.FullSpeed
    }

    fun delayMs(mode: AddressPackImportThrottleMode): Long = when (mode) {
        AddressPackImportThrottleMode.FullSpeed -> 0L
        AddressPackImportThrottleMode.Slow -> AddressPackImportThrottleCatalog.SLOW_BACKOFF_MS
        AddressPackImportThrottleMode.Pause -> AddressPackImportThrottleCatalog.PAUSE_POLL_MS
    }
}
