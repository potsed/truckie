package com.truckie1.app.trips

import android.os.SystemClock

/**
 * Monotonic last-user-interaction clock for import throttle (Project Butter).
 *
 * UI calls [noteInteraction] on map pan, drawer drag, and address typing.
 * Import worker reads [lastInteractionElapsedMs] against [elapsedRealtime].
 */
class UserInteractionClock(
    private val elapsedRealtime: () -> Long = { SystemClock.elapsedRealtime() },
) {
    @Volatile
    var lastInteractionElapsedMs: Long? = null
        private set

    fun noteInteraction() {
        lastInteractionElapsedMs = elapsedRealtime()
    }

    fun nowElapsedMs(): Long = elapsedRealtime()
}
