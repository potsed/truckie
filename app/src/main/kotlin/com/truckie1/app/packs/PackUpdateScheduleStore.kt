package com.truckie1.app.packs

import android.content.Context

/** Persisted global pack-update schedule prefs (ATNA-187). */
interface PackUpdateScheduleStore {
    fun frequency(): PackUpdateFrequency

    fun setFrequency(frequency: PackUpdateFrequency)

    fun unmeteredOnly(): Boolean

    fun setUnmeteredOnly(enabled: Boolean)

    fun lastCheckedAtMs(): Long?

    fun setLastCheckedAtMs(epochMs: Long)
}

class InMemoryPackUpdateScheduleStore(
    initialFrequency: PackUpdateFrequency = PackUpdateScheduleCatalog.DEFAULT_FREQUENCY,
    initialUnmeteredOnly: Boolean = PackUpdateScheduleCatalog.DEFAULT_UNMETERED_ONLY,
    initialLastCheckedAtMs: Long? = null,
) : PackUpdateScheduleStore {
    private var frequency = initialFrequency
    private var unmeteredOnly = initialUnmeteredOnly
    private var lastCheckedAtMs: Long? = initialLastCheckedAtMs

    override fun frequency(): PackUpdateFrequency = frequency

    override fun setFrequency(frequency: PackUpdateFrequency) {
        this.frequency = frequency
    }

    override fun unmeteredOnly(): Boolean = unmeteredOnly

    override fun setUnmeteredOnly(enabled: Boolean) {
        unmeteredOnly = enabled
    }

    override fun lastCheckedAtMs(): Long? = lastCheckedAtMs

    override fun setLastCheckedAtMs(epochMs: Long) {
        lastCheckedAtMs = epochMs
    }
}

object PackUpdateSchedulePreference {
    const val PREFS_NAME: String = "truckie_settings"
    const val KEY_FREQUENCY: String = "pack_update_frequency"
    const val KEY_UNMETERED_ONLY: String = "pack_update_unmetered_only"
    const val KEY_LAST_CHECKED_MS: String = "pack_update_last_checked_ms"
}

class SharedPackUpdateScheduleStore(
    context: Context,
) : PackUpdateScheduleStore {
    private val prefs =
        context.applicationContext
            .getSharedPreferences(PackUpdateSchedulePreference.PREFS_NAME, Context.MODE_PRIVATE)

    override fun frequency(): PackUpdateFrequency = PackUpdateFrequency.parse(
        prefs.getString(
            PackUpdateSchedulePreference.KEY_FREQUENCY,
            PackUpdateScheduleCatalog.DEFAULT_FREQUENCY.name,
        ),
        PackUpdateScheduleCatalog.DEFAULT_FREQUENCY,
    )

    override fun setFrequency(frequency: PackUpdateFrequency) {
        prefs.edit().putString(PackUpdateSchedulePreference.KEY_FREQUENCY, frequency.name).apply()
    }

    override fun unmeteredOnly(): Boolean = prefs.getBoolean(
        PackUpdateSchedulePreference.KEY_UNMETERED_ONLY,
        PackUpdateScheduleCatalog.DEFAULT_UNMETERED_ONLY,
    )

    override fun setUnmeteredOnly(enabled: Boolean) {
        prefs.edit().putBoolean(PackUpdateSchedulePreference.KEY_UNMETERED_ONLY, enabled).apply()
    }

    override fun lastCheckedAtMs(): Long? {
        if (!prefs.contains(PackUpdateSchedulePreference.KEY_LAST_CHECKED_MS)) return null
        return prefs.getLong(PackUpdateSchedulePreference.KEY_LAST_CHECKED_MS, 0L)
    }

    override fun setLastCheckedAtMs(epochMs: Long) {
        prefs.edit().putLong(PackUpdateSchedulePreference.KEY_LAST_CHECKED_MS, epochMs).apply()
    }
}
