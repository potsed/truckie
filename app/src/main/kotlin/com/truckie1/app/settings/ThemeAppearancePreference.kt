package com.truckie1.app.settings

import android.content.Context

/**
 * CabView Appearance override: System / Light / Dark (Settings segmented control).
 * Default follows the system when CabView is on.
 */
enum class ThemeAppearanceMode {
    SYSTEM,
    LIGHT,
    DARK,
}

object ThemeAppearancePreference {
    const val KEY: String = "theme_appearance_mode"
    const val PREFS_NAME: String = "truckie_settings"
    val DEFAULT: ThemeAppearanceMode = ThemeAppearanceMode.SYSTEM
}

interface ThemeAppearanceStore {
    fun mode(): ThemeAppearanceMode
    fun setMode(mode: ThemeAppearanceMode)
}

class InMemoryThemeAppearanceStore(
    initial: ThemeAppearanceMode = ThemeAppearancePreference.DEFAULT,
) : ThemeAppearanceStore {
    private var stored = initial

    override fun mode(): ThemeAppearanceMode = stored

    override fun setMode(mode: ThemeAppearanceMode) {
        stored = mode
    }
}

class SharedThemeAppearanceStore(
    context: Context,
) : ThemeAppearanceStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(ThemeAppearancePreference.PREFS_NAME, Context.MODE_PRIVATE)

    override fun mode(): ThemeAppearanceMode {
        val raw = prefs.getString(
            ThemeAppearancePreference.KEY,
            ThemeAppearancePreference.DEFAULT.name,
        )
        return runCatching { ThemeAppearanceMode.valueOf(raw!!) }
            .getOrDefault(ThemeAppearancePreference.DEFAULT)
    }

    override fun setMode(mode: ThemeAppearanceMode) {
        prefs.edit().putString(ThemeAppearancePreference.KEY, mode.name).apply()
    }
}
