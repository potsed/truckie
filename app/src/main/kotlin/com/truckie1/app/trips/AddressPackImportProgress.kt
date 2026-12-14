package com.truckie1.app.trips

import java.util.concurrent.CopyOnWriteArrayList

/**
 * Observable cold-start / retry progress for full AU G-NAF address packs.
 *
 * Shown in CabView Settings and while adding a stop — compact per-state /
 * percent status only (no commentary). Failed exposes Retry.
 *
 * Gherkin: features/owned_au_address_pack.feature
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
) {
    val fraction: Float
        get() = when {
            totalStates <= 0 -> 0f
            phase == AddressPackImportPhase.Done -> 1f
            else -> (completedStates.toFloat() / totalStates.toFloat()).coerceIn(0f, 1f)
        }

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)

    /** Compact status: `QLD · 3/8` / `8/8` / `NSW · 2/8` — no prose. */
    fun progressLabel(): String {
        if (totalStates <= 0) return "0/0"
        val counts = "$completedStates/$totalStates"
        val state = when (phase) {
            AddressPackImportPhase.Failed -> failedState
            AddressPackImportPhase.Running -> currentState
            else -> null
        }?.trim()?.takeIf { it.isNotEmpty() }
        return if (state != null) "$state · $counts" else counts
    }

    fun isVisible(): Boolean = phase != AddressPackImportPhase.Idle

    fun showsRetry(): Boolean = phase == AddressPackImportPhase.Failed

    companion object {
        fun idle(): AddressPackImportSnapshot = AddressPackImportSnapshot()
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

    fun addListener(listener: () -> Unit): () -> Unit {
        listeners += listener
        return { listeners -= listener }
    }

    fun begin(totalStates: Int) {
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Running,
                completedStates = 0,
                totalStates = totalStates.coerceAtLeast(0),
                currentState = null,
                failedState = null,
            ),
        )
    }

    fun stateStarted(state: String, completedStates: Int, totalStates: Int) {
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Running,
                completedStates = completedStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = state.trim().uppercase(),
                failedState = null,
            ),
        )
    }

    fun stateCompleted(completedStates: Int, totalStates: Int, currentState: String? = null) {
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Running,
                completedStates = completedStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = currentState?.trim()?.uppercase(),
                failedState = null,
            ),
        )
    }

    fun markDone(totalStates: Int) {
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Done,
                completedStates = totalStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = null,
                failedState = null,
            ),
        )
    }

    fun markFailed(failedState: String?, completedStates: Int, totalStates: Int) {
        publish(
            AddressPackImportSnapshot(
                phase = AddressPackImportPhase.Failed,
                completedStates = completedStates.coerceAtLeast(0),
                totalStates = totalStates.coerceAtLeast(0),
                currentState = null,
                failedState = failedState?.trim()?.uppercase(),
            ),
        )
    }

    fun reset() {
        publish(AddressPackImportSnapshot.idle())
    }

    private fun publish(next: AddressPackImportSnapshot) {
        snapshot = next
        if (listeners.isEmpty()) return
        notifyListeners {
            listeners.forEach { it.invoke() }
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
        progress.begin(specs.size)
        var failed = false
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
