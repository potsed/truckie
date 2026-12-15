package com.truckie1.app.trips

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists which G-NAF state packs the driver has requested (default location
 * selection + Settings / missing-pack prompts). Import workers plan against
 * this set when [NearestAddressPackCatalog] is enabled.
 *
 * Also mirrors **installed** states in prefs so Settings / stop prompts never
 * open SQLite on the main thread (ATNA-175 ANR lesson).
 */
interface AddressPackSelectionStore {
    fun requestedStates(): Set<String>
    fun installedStates(): Set<String>
    fun ensureRequested(states: Collection<String>)
    fun requestState(state: String)
    fun markInstalled(state: String)
    fun syncInstalled(states: Collection<String>)
    fun clear()
}

class PrefsAddressPackSelectionStore(
    context: Context,
) : AddressPackSelectionStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun requestedStates(): Set<String> = readSet(KEY_REQUESTED)

    override fun installedStates(): Set<String> = readSet(KEY_INSTALLED)

    override fun ensureRequested(states: Collection<String>) {
        mergeInto(KEY_REQUESTED, states)
    }

    override fun requestState(state: String) {
        ensureRequested(listOf(state))
    }

    override fun markInstalled(state: String) {
        mergeInto(KEY_INSTALLED, listOf(state))
        ensureRequested(listOf(state))
    }

    override fun syncInstalled(states: Collection<String>) {
        val normalized = states.map { it.trim().uppercase() }
            .filter { it in OwnedAddressPack.AU_STATES }
            .toSet()
        prefs.edit().putStringSet(KEY_INSTALLED, normalized).apply()
        if (normalized.isNotEmpty()) {
            ensureRequested(normalized)
        }
    }

    override fun clear() {
        prefs.edit()
            .remove(KEY_REQUESTED)
            .remove(KEY_INSTALLED)
            .apply()
    }

    private fun readSet(key: String): Set<String> {
        val raw = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return raw.map { it.trim().uppercase() }
            .filter { it in OwnedAddressPack.AU_STATES }
            .toSet()
    }

    private fun mergeInto(key: String, states: Collection<String>) {
        if (states.isEmpty()) return
        val next = readSet(key).toMutableSet()
        var changed = false
        for (raw in states) {
            val state = raw.trim().uppercase()
            if (state in OwnedAddressPack.AU_STATES && next.add(state)) {
                changed = true
            }
        }
        if (changed) {
            prefs.edit().putStringSet(key, next).apply()
        }
    }

    companion object {
        const val PREFS: String = "truckie_address_pack_selection"
        const val KEY_REQUESTED: String = "requested_states"
        const val KEY_INSTALLED: String = "installed_states"
    }
}
