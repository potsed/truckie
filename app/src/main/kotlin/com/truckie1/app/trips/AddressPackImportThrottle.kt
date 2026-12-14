package com.truckie1.app.trips

/**
 * Applies [AddressPackImportThrottlePolicy] at import yield points only
 * (between packs / after SQLite checkpoints). Never called from insertBatch.
 *
 * Gherkin: features/butter_import_throttle.feature
 */
class AddressPackImportThrottle(
    private val enabled: Boolean,
    private val signals: () -> AddressPackImportThrottleSignals,
    private val sleeper: (delayMs: Long) -> Unit = { ms ->
        if (ms > 0L) Thread.sleep(ms)
    },
) {
    /** One delay slice for the current mode (0 when FullSpeed / disabled). */
    fun yieldOnce() {
        if (!enabled) return
        val mode = AddressPackImportThrottlePolicy.decide(signals())
        val delay = AddressPackImportThrottlePolicy.delayMs(mode)
        if (delay > 0L) sleeper(delay)
    }

    /**
     * Poll while Pause (interaction / power-save). Stops when FullSpeed/Slow
     * (then applies that mode's delay once) or [isStopped] becomes true.
     */
    fun yieldUntilRunnable(isStopped: () -> Boolean) {
        if (!enabled) return
        while (!isStopped()) {
            val mode = AddressPackImportThrottlePolicy.decide(signals())
            when (mode) {
                AddressPackImportThrottleMode.Pause -> {
                    sleeper(AddressPackImportThrottlePolicy.delayMs(mode))
                }
                AddressPackImportThrottleMode.Slow -> {
                    sleeper(AddressPackImportThrottlePolicy.delayMs(mode))
                    return
                }
                AddressPackImportThrottleMode.FullSpeed -> return
            }
        }
    }
}
