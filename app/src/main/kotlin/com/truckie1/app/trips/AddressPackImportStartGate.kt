package com.truckie1.app.trips

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Starts first-run G-NAF address pack import after the app is interactive.
 *
 * Never call from [android.app.Application.onCreate]. Enqueue failure marks
 * [AddressPackImportProgress] Failed so map-home and Settings can Retry.
 *
 * Gherkin: features/address_pack_first_run_start.feature
 */
object AddressPackImportStartGate {
    private val startedThisProcess = AtomicBoolean(false)

    /** Test hook — resets the process-once guard. */
    fun resetForTests() {
        startedThisProcess.set(false)
    }

    fun markEnqueueFailed(progress: AddressPackImportProgress) {
        val snap = progress.snapshot
        progress.markFailed(
            failedState = snap.failedState ?: snap.currentState,
            completedStates = snap.completedStates,
            totalStates = snap.totalStates,
        )
    }

    /**
     * Enqueue unique import work once per process. On success, Idle/Failed
     * progress becomes Running so the download pill can show immediately.
     * On failure, progress is Failed and the next resume may try again.
     */
    fun ensureStartedAfterAppLoad(
        progress: AddressPackImportProgress,
        enabled: Boolean,
        enqueue: () -> Unit,
    ): Boolean {
        if (!enabled) return false
        if (!startedThisProcess.compareAndSet(false, true)) return false
        return try {
            enqueue()
            val phase = progress.snapshot.phase
            if (phase == AddressPackImportPhase.Idle ||
                phase == AddressPackImportPhase.Failed
            ) {
                progress.begin(totalStates = 0)
            }
            true
        } catch (_: Throwable) {
            startedThisProcess.set(false)
            markEnqueueFailed(progress)
            false
        }
    }
}
