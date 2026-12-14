package com.truckie1.app.ui

/**
 * Skips redundant MapLibre GeoJsonSource.setGeoJson when the payload for a
 * source id is unchanged (Project Butter map-home overlay budget).
 */
class OverlayGeoJsonApplyGate {
    private val lastPayload = mutableMapOf<String, String>()
    private val applied = mutableMapOf<String, Int>()
    private val skipped = mutableMapOf<String, Int>()

    fun shouldApply(sourceId: String, geoJson: String): Boolean {
        if (lastPayload[sourceId] == geoJson) {
            skipped[sourceId] = (skipped[sourceId] ?: 0) + 1
            return false
        }
        lastPayload[sourceId] = geoJson
        applied[sourceId] = (applied[sourceId] ?: 0) + 1
        return true
    }

    fun applyCount(sourceId: String): Int = applied[sourceId] ?: 0

    fun skipCount(sourceId: String): Int = skipped[sourceId] ?: 0

    fun clear() {
        lastPayload.clear()
        applied.clear()
        skipped.clear()
    }
}
