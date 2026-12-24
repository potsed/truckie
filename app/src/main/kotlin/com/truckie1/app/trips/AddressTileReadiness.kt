package com.truckie1.app.trips

/**
 * Tiled-pack readiness: every planned tile must have matching `tile_meta`.
 */
object AddressTileReadiness {
    fun plannedTilesReady(
        plannedTileIds: Collection<String>,
        completedVersions: Map<String, String>,
        targetVersion: String,
    ): Boolean {
        if (plannedTileIds.isEmpty()) return false
        val target = targetVersion.trim()
        if (target.isEmpty()) return false
        val versions = completedVersions.mapKeys { it.key.trim() }
        return plannedTileIds.all { tileId ->
            versions[tileId.trim()] == target
        }
    }
}
