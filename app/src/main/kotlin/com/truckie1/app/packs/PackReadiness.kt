package com.truckie1.app.packs

/**
 * Address-pack readiness: every planned state must have a matching SQLite
 * `state_meta` version before Done / Installed claims are honest.
 *
 * [plannedStates] is the capability set (all AU, or nearest-only subset).
 * Tiny fixtures only in unit tests — never full G-NAF.
 */
object PackReadiness {
    fun plannedStatesReady(
        plannedStates: Collection<String>,
        completedVersions: Map<String, String>,
        targetVersion: String,
    ): Boolean {
        if (plannedStates.isEmpty()) return false
        val target = targetVersion.trim()
        if (target.isEmpty()) return false
        val versions = completedVersions.mapKeys { it.key.trim().uppercase() }
        return plannedStates.all { state ->
            versions[state.trim().uppercase()] == target
        }
    }
}
