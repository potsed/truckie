package com.truckie1.app.settings

import android.content.Context

/** A verified place stored as the default start or end. */
data class DailyDefaultPlace(
    val label: String,
    val latitude: Double,
    val longitude: Double,
)

/**
 * Settings default for today's trip start and end.
 * Empty places mean the trip is only the stops the driver adds.
 */
data class DailyDefaultStops(
    val samePlace: Boolean = true,
    val start: DailyDefaultPlace? = null,
    val end: DailyDefaultPlace? = null,
) {
    val isSet: Boolean
        get() = start != null || end != null
}

interface DailyDefaultStopsRepository {
    fun current(): DailyDefaultStops
    fun save(stops: DailyDefaultStops)
    fun clear()
}

/** Unit-test store. */
class InMemoryDailyDefaultStopsStore(
    initial: DailyDefaultStops = DailyDefaultStops(),
) : DailyDefaultStopsRepository {
    private var stored: DailyDefaultStops = initial

    override fun current(): DailyDefaultStops = stored

    override fun save(stops: DailyDefaultStops) {
        stored = stops
    }

    override fun clear() {
        stored = DailyDefaultStops()
    }
}

/** SharedPreferences-backed store. Uses the settings prefs excluded from backup. */
class SharedDailyDefaultStopsStore(
    context: Context,
) : DailyDefaultStopsRepository {
    private val prefs = context.applicationContext
        .getSharedPreferences(NavigationAppPreference.PREFS_NAME, Context.MODE_PRIVATE)

    override fun current(): DailyDefaultStops = DailyDefaultStops(
        samePlace = prefs.getBoolean(KEY_SAME, true),
        start = place(KEY_START_LABEL, KEY_START_LAT, KEY_START_LON),
        end = place(KEY_END_LABEL, KEY_END_LAT, KEY_END_LON),
    )

    override fun save(stops: DailyDefaultStops) {
        prefs.edit()
            .putBoolean(KEY_SAME, stops.samePlace)
            .putPlace(KEY_START_LABEL, KEY_START_LAT, KEY_START_LON, stops.start)
            .putPlace(KEY_END_LABEL, KEY_END_LAT, KEY_END_LON, stops.end)
            .apply()
    }

    override fun clear() {
        prefs.edit()
            .remove(KEY_SAME)
            .remove(KEY_START_LABEL)
            .remove(KEY_START_LAT)
            .remove(KEY_START_LON)
            .remove(KEY_END_LABEL)
            .remove(KEY_END_LAT)
            .remove(KEY_END_LON)
            .apply()
    }

    private fun place(labelKey: String, latKey: String, lonKey: String): DailyDefaultPlace? {
        val label = prefs.getString(labelKey, null)?.trim().orEmpty()
        if (label.isEmpty() || !prefs.contains(latKey) || !prefs.contains(lonKey)) return null
        val lat = prefs.getString(latKey, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(lonKey, null)?.toDoubleOrNull() ?: return null
        return DailyDefaultPlace(label = label, latitude = lat, longitude = lon)
    }

    private fun android.content.SharedPreferences.Editor.putPlace(
        labelKey: String,
        latKey: String,
        lonKey: String,
        place: DailyDefaultPlace?,
    ): android.content.SharedPreferences.Editor {
        if (place == null) {
            return remove(labelKey).remove(latKey).remove(lonKey)
        }
        return putString(labelKey, place.label)
            .putString(latKey, place.latitude.toString())
            .putString(lonKey, place.longitude.toString())
    }

    private companion object {
        const val KEY_SAME = "daily_default_same_place"
        const val KEY_START_LABEL = "daily_default_start_label"
        const val KEY_START_LAT = "daily_default_start_lat"
        const val KEY_START_LON = "daily_default_start_lon"
        const val KEY_END_LABEL = "daily_default_end_label"
        const val KEY_END_LAT = "daily_default_end_lat"
        const val KEY_END_LON = "daily_default_end_lon"
    }
}
