package com.truckie1.app.settings

import android.content.Context
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollPreferencePolicy

/**
 * Persisted Settings toll mode (ATNA-7).
 *
 * Key: [KEY] (`toll_preference`) in [PREFS_NAME] (shared with nav-app prefs).
 * Default: [TollPreferencePolicy.DEFAULT_MODE] = Allow some.
 *
 * Gherkin: features/toll_preferences.feature
 */
object TollPreferenceStore {
    const val KEY: String = "toll_preference"
    const val PREFS_NAME: String = NavigationAppPreference.PREFS_NAME
    val DEFAULT_VALUE: String = TollPreferencePolicy.DEFAULT_MODE.name
}

interface TollPreferenceRepository {
    fun mode(): TollPreference
    fun setMode(mode: TollPreference)
}

/** Unit-test store (no Android SharedPreferences). */
class InMemoryTollPreferenceStore(
    initial: String = TollPreferenceStore.DEFAULT_VALUE,
) : TollPreferenceRepository {
    private var stored: String = initial

    override fun mode(): TollPreference = TollPreferencePolicy.parseStored(stored)

    override fun setMode(mode: TollPreference) {
        stored = mode.name
    }
}

/** SharedPreferences-backed store for the app process. */
class SharedTollPreferenceStore(
    context: Context,
) : TollPreferenceRepository {
    private val prefs = context.applicationContext
        .getSharedPreferences(TollPreferenceStore.PREFS_NAME, Context.MODE_PRIVATE)

    override fun mode(): TollPreference =
        TollPreferencePolicy.parseStored(
            prefs.getString(TollPreferenceStore.KEY, TollPreferenceStore.DEFAULT_VALUE),
        )

    override fun setMode(mode: TollPreference) {
        prefs.edit().putString(TollPreferenceStore.KEY, mode.name).apply()
    }
}
