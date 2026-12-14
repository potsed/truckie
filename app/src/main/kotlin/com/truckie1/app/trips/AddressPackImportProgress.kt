package com.truckie1.app.trips

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Observable cold-start / retry progress for full AU G-NAF address packs.
 *
 * Settings keeps the compact per-state indicator + Retry. Map chrome uses the
 * floating [com.truckie1.app.ui.DataPackDownloadPill] (packs + MB) — not the drawer.
 *
 * Listener delivery is conflated when [notifyListeners] is async (Main Handler):
 * rapid download ticks (64 KiB) must not enqueue one runnable per chunk.
 *
 * Gherkin: features/owned_au_address_pack.feature, features/pack_download_badge.feature,
 * features/maphome_sqlite_anr.feature
 */
enum class AddressPackImportPhase {
    Idle,
    Running,
    Done,
    Failed,
}

data class AddressPackImportSnapshot(
    val phase: AddressPackImportPhase = AddressPackImportPhase.Idle,
    val completedStates: Int = 0,
    val totalStates: Int = 0,
    val currentState: String? = null,
    val failedState: String? = null,
    /** Bytes downloaded so far across queued packs (0 when unknown / idle). */
    val bytesDownloaded: Long = 0L,
    /** Aggregate expected download size; null when any pack size is unknown. */
    val bytesTotal: Long? = null,
    /** Rows committed for the current state's SQLite import (0 when not importing). */
    val importRowsCommitted: Int = 0,
    /** Catalog expected rows for [currentState]; null when unknown. */
    val importRowsExpected: Int? = null,
) {
    val fraction: Float
        get() = when {
            totalStates <= 0 -> 0f
            phase == AddressPackImportPhase.Done -> 1f
            else -> (completedStates.toFloat() / totalStates.toFloat()).coerceIn(0f, 1f)
        }

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)

    /** Compact status: `QLD · 15k · 0/8` / `QLD · 3/8` / `8/8` — no prose. */
    fun progressLabel(): String {
        if (totalStates <= 0) return "0/0"
        val counts = "$completedStates/$totalStates"
        val state = when (phase) {
            AddressPackImportPhase.Failed -> failedState
            AddressPackImportPhase.Running -> currentState
            else -> null
        }?.trim()?.takeIf { it.isNotEmpty() }
        if (state == null) return counts
        val rows = importRowsCommitted.takeIf { it > 0 }?.let { formatRowCount(it) }
        return if (rows != null) "$state · $rows · $counts" else "$state · $counts"
    }

    fun isVisible(): Boolean = phase != AddressPackImportPhase.Idle

    fun showsRetry(): Boolean = phase == AddressPackImportPhase.Failed

    companion object {
        fun idle(): AddressPackImportSnapshot = AddressPackImportSnapshot()

        internal fun formatRowCount(rows: Int): String = when {
            rows >= 1_000_000 -> "${rows / 1_000_000}m"
            rows >= 1_000 -> "${rows / 1_000}k"
            else -> rows.toString()
        }
    }
}

class AddressPackImportProgress(
    /**
     * Where listener callbacks run. Production posts to the main looper so
     * Compose state updates are never applied from the import worker thread.
     * Unit tests keep the default (inline) for determinism.
     */
    private val notifyListeners: (Runnable) -> Unit = { it.run() },
) {
    @Volatile
    var snapshot: AddressPackImportSnapshot = AddressPackImportSnapshot.idle()
        private set

    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    /** True while a listener notify is scheduled or running (async conflation). */
    private val notifyScheduled = AtomicBoolean(false)

    /** Bumped on every [publish]; delivery loops until caught up. */
    private val publishGeneration = AtomicInteger(0)

    fun addListener(listener: () -> Unit): () -> Unit {
        listeners += listener
        return { listeners -= listener }
    }

    fun begin(totalStates: Int, bytesTotal: Long? = null) {
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Running,
                completedStates = 0,
                totalStates = totalStates.coerceAtLeast(0),
                currentState = null,
                failedState = null,
                bytesDownloaded = 0L,
                bytesTotal = bytesTotal?.takeIf { it > 0L },
                importRowsCommitted = 0,
                importRowsExpected = null,
            ),
        )
    }

    fun stateStarted(state: String, completedStates: Int, totalStates: Int) {
        val current = snapshot
        publish(
            current.copy(
                phase = AddressPackImportPhase.Running,
                completedStates = completedStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = state.trim().uppercase(),
                failedState = null,
                importRowsCommitted = 0,
                importRowsExpected = OwnedAddressPack.expectedRecordCountFor(state),
            ),
        )
    }

    fun stateCompleted(completedStates: Int, totalStates: Int, currentState: String? = null) {
        val current = snapshot
        publish(
            current.copy(
                phase = AddressPackImportPhase.Running,
                completedStates = completedStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = currentState?.trim()?.uppercase(),
                failedState = null,
                importRowsCommitted = 0,
                importRowsExpected = null,
            ),
        )
    }

    /**
     * Per-checkpoint SQLite import progress so the badge keeps moving after the
     * HTTPS stream ends (ATNA-173). Does not invent row totals.
     */
    fun importRowsProgress(rowsCommitted: Int, rowsExpected: Int? = snapshot.importRowsExpected) {
        val current = snapshot
        if (current.phase != AddressPackImportPhase.Running) return
        publish(
            current.copy(
                importRowsCommitted = rowsCommitted.coerceAtLeast(0),
                importRowsExpected = rowsExpected?.takeIf { it > 0 },
            ),
        )
    }

    /** Absolute downloaded-byte progress for the badge MB figure. */
    fun bytesProgress(bytesDownloaded: Long) {
        val current = snapshot
        if (current.phase != AddressPackImportPhase.Running) return
        publish(
            current.copy(bytesDownloaded = bytesDownloaded.coerceAtLeast(0L)),
        )
    }

    fun markDone(totalStates: Int) {
        val current = snapshot
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Done,
                completedStates = totalStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = null,
                failedState = null,
                bytesDownloaded = current.bytesTotal ?: current.bytesDownloaded,
                bytesTotal = current.bytesTotal,
                importRowsCommitted = 0,
                importRowsExpected = null,
            ),
        )
    }

    fun markFailed(failedState: String?, completedStates: Int, totalStates: Int) {
        val current = snapshot
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Failed,
                completedStates = completedStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = null,
                failedState = failedState?.trim()?.uppercase(),
                bytesDownloaded = current.bytesDownloaded,
                bytesTotal = current.bytesTotal,
                importRowsCommitted = current.importRowsCommitted,
                importRowsExpected = current.importRowsExpected,
            ),
        )
    }

    fun reset() {
        publish(AddressPackImportSnapshot.idle())
    }

    private fun publish(next: AddressPackImportSnapshot) {
        snapshot = next
        publishGeneration.incrementAndGet()
        if (listeners.isEmpty()) return
        // Conflate async notifiers (Main Handler): at most one outstanding runnable.
        // Inline notifiers still deliver once per publish — the runnable clears the
        // flag before the next [publish] returns.
        if (!notifyScheduled.compareAndSet(false, true)) return
        notifyListeners {
            var deliveredGen = 0
            try {
                while (true) {
                    val gen = publishGeneration.get()
                    if (gen == deliveredGen) break
                    listeners.forEach { it.invoke() }
                    deliveredGen = gen
                }
            } finally {
                notifyScheduled.set(false)
                // Race: a publish may have lost CAS while we held the flag.
                if (publishGeneration.get() != deliveredGen &&
                    notifyScheduled.compareAndSet(false, true)
                ) {
                    notifyListeners {
                        try {
                            listeners.forEach { it.invoke() }
                        } finally {
                            notifyScheduled.set(false)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Drives [AddressPackImportProgress] from [AddressPackRepository.refreshAllStatePacks].
 * Fail-fast: first Failed state marks Failed and leaves remaining states for Retry.
 */
object AddressPackImportRunner {
    fun refreshAll(
        repository: AddressPackRepository,
        progress: AddressPackImportProgress,
        specs: List<OwnedAddressPack.StatePackSpec> = OwnedAddressPack.statePackSpecs(),
    ): List<AddressPackRefreshResult> {
        progress.begin(
            totalStates = specs.size,
            bytesTotal = OwnedAddressPack.aggregateCompressedBytes(specs),
        )
        var failed = false
        var completedBytes = 0L
        val results = repository.refreshAllStatePacks(specs) { event ->
            when (event) {
                is AddressPackImportEvent.StateStarted -> {
                    if (!failed) {
                        progress.stateStarted(
                            state = event.state,
                            completedStates = event.index,
                            totalStates = event.total,
                        )
                    }
                }
                is AddressPackImportEvent.StateFinished -> {
                    when (event.result) {
                        is AddressPackRefreshResult.Failed -> {
                            failed = true
                            progress.markFailed(
                                failedState = event.state,
                                completedStates = event.index,
                                totalStates = event.total,
                            )
                        }
                        else -> {
                            if (!failed) {
                                val specBytes = specs.getOrNull(event.index)
                                    ?.expectedCompressedBytes
                                if (specBytes != null) {
                                    completedBytes += specBytes
                                    progress.bytesProgress(completedBytes)
                                }
                                progress.stateCompleted(
                                    completedStates = event.index + 1,
                                    totalStates = event.total,
                                    currentState = event.state,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (!failed) {
            progress.markDone(specs.size)
        }
        return results
    }
}
