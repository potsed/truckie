package com.truckie1.app.trips

/**
 * Timeouts and stall detection for G-NAF pack download/import (ATNA-173).
 *
 * Daniel (Brisbane): badge sat at `0 of 8 Packs · 21% of 773 MB` for ~6 minutes
 * then advanced to `1 of 8 · 52%` — that was **legitimately slow QLD gunzip/SQLite
 * import**, not a dead hang. Stall → Failed must **not** kill slow-but-progressing
 * imports. Heartbeats (download bytes + per-5 000-row checkpoints) reset the timer.
 *
 * Gherkin: features/pack_download_stuck.feature
 */
object AddressPackDownloadPolicy {
    /** TCP connect budget for GitHub Release assets. */
    const val CONNECT_TIMEOUT_MS: Int = 30_000

    /**
     * Max idle time between socket reads. A dead connection that never delivers
     * the next chunk fails instead of hanging the WorkManager worker.
     */
    const val READ_TIMEOUT_MS: Int = 60_000

    /**
     * Download-only watchdog: no streamed-byte progress for this long → stall.
     * Does **not** apply to gunzip/SQLite import (use [IMPORT_HEARTBEAT_STALL_MS]).
     */
    const val STALL_TIMEOUT_MS: Long = 120_000L

    /**
     * Last-resort import watchdog: no checkpoint / progress heartbeat for this
     * long → Failed + Retry. Must stay **well above** a healthy QLD import pause
     * (Daniel observed ~6 min with no badge movement before checkpoints existed
     * in the UI). Checkpoints every 5 000 rows normally beat far more often.
     */
    const val IMPORT_HEARTBEAT_STALL_MS: Long = 15L * 60L * 1_000L

    /**
     * Throws [AddressPackDownloadStallException] when [nowMs] is more than
     * [stallTimeoutMs] after [lastProgressAtMs].
     */
    fun checkStall(
        lastProgressAtMs: Long,
        nowMs: Long,
        stallTimeoutMs: Long = STALL_TIMEOUT_MS,
    ) {
        if (stallTimeoutMs <= 0L) return
        val idle = nowMs - lastProgressAtMs
        if (idle > stallTimeoutMs) {
            throw AddressPackDownloadStallException(
                "Address pack download stalled after ${idle}ms without progress " +
                    "(timeout ${stallTimeoutMs}ms)",
            )
        }
    }

    /** Import-phase heartbeat stall (generous; see [IMPORT_HEARTBEAT_STALL_MS]). */
    fun checkImportHeartbeat(
        lastHeartbeatAtMs: Long,
        nowMs: Long,
        stallTimeoutMs: Long = IMPORT_HEARTBEAT_STALL_MS,
    ) {
        if (stallTimeoutMs <= 0L) return
        val idle = nowMs - lastHeartbeatAtMs
        if (idle > stallTimeoutMs) {
            throw AddressPackDownloadStallException(
                "Address pack import stalled after ${idle}ms without checkpoint " +
                    "heartbeat (timeout ${stallTimeoutMs}ms)",
            )
        }
    }
}

/** Visible failure reason when download/import stops advancing. */
class AddressPackDownloadStallException(message: String) : java.io.IOException(message)

/**
 * WorkManager result after [AddressPackImportProgress.markFailed].
 *
 * Prefer [WorkResult.Failure] so the UI stays on Failed + Retry instead of
 * silently looping [androidx.work.ListenableWorker.Result.retry].
 */
object AddressPackImportWorkerFailurePolicy {
    enum class WorkResult { Failure, Retry }

    val WORK_RESULT_ON_MARKED_FAILED: WorkResult = WorkResult.Failure
}
