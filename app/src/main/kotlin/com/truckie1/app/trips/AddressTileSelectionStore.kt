package com.truckie1.app.trips

import android.content.Context
import android.content.SharedPreferences

/**
 * Requested / installed G-NAF tile ids. Prefs mirror so UI never opens SQLite
 * on the main thread.
 */
interface AddressTileSelectionStore {
    fun requestedTileIds(): Set<String>
    fun installedTileIds(): Set<String>
    fun ensureRequested(tileIds: Collection<String>)
    fun requestTile(tileId: String)
    fun markInstalled(tileId: String)
    fun syncInstalled(tileIds: Collection<String>)
}

class PrefsAddressTileSelectionStore(
    context: Context,
) : AddressTileSelectionStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun requestedTileIds(): Set<String> = readSet(KEY_REQUESTED)

    override fun installedTileIds(): Set<String> = readSet(KEY_INSTALLED)

    override fun ensureRequested(tileIds: Collection<String>) {
        mergeInto(KEY_REQUESTED, tileIds)
    }

    override fun requestTile(tileId: String) {
        ensureRequested(listOf(tileId))
    }

    override fun markInstalled(tileId: String) {
        mergeInto(KEY_INSTALLED, listOf(tileId))
        ensureRequested(listOf(tileId))
    }

    override fun syncInstalled(tileIds: Collection<String>) {
        val normalized = tileIds.map { it.trim() }.filter { it.startsWith("g50_") }.toSet()
        prefs.edit().putStringSet(KEY_INSTALLED, normalized).apply()
        if (normalized.isNotEmpty()) {
            ensureRequested(normalized)
        }
    }

    private fun readSet(key: String): Set<String> {
        val raw = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return raw.map { it.trim() }.filter { it.startsWith("g50_") }.toSet()
    }

    private fun mergeInto(key: String, tileIds: Collection<String>) {
        if (tileIds.isEmpty()) return
        val next = readSet(key).toMutableSet()
        var changed = false
        for (raw in tileIds) {
            val id = raw.trim()
            if (id.startsWith("g50_") && next.add(id)) {
                changed = true
            }
        }
        if (changed) {
            prefs.edit().putStringSet(key, next).apply()
        }
    }

    companion object {
        const val PREFS: String = "truckie_address_tile_selection"
        const val KEY_REQUESTED: String = "requested_tiles"
        const val KEY_INSTALLED: String = "installed_tiles"
    }
}
