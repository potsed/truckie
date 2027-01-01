package com.truckie1.app.ui

import android.content.Context
import com.truckie1.app.settings.DailyDefaultPlace
import com.truckie1.app.settings.DailyDefaultStops
import com.truckie1.app.settings.DailyDefaultStopsRepository
import com.truckie1.app.settings.SharedDailyDefaultStopsStore
import com.truckie1.app.trips.AddressSuggestion

/**
 * Settings default start and end for today's trip.
 * Places must be verified G-NAF addresses.
 *
 * Gherkin: features/daily_start_end.feature
 */
object DailyDefaultStopsCatalog {
    const val SECTION_TAG: String = "settings_daily_default_stops"
    const val SAME_PLACE_TAG: String = "settings_daily_default_same_place"
    const val PLACE_FIELD_TAG: String = "settings_daily_default_place_field"
    const val START_FIELD_TAG: String = "settings_daily_default_start_field"
    const val END_FIELD_TAG: String = "settings_daily_default_end_field"
    const val CLEAR_TAG: String = "settings_daily_default_clear"

    @Volatile
    private var shared: DailyDefaultStopsRepository? = null

    fun shared(context: Context): DailyDefaultStopsRepository {
        shared?.let { return it }
        return synchronized(this) {
            shared ?: SharedDailyDefaultStopsStore(context.applicationContext).also { shared = it }
        }
    }

    fun placeOf(suggestion: AddressSuggestion?): DailyDefaultPlace? {
        if (!StopFirstCatalog.isGnafVerified(suggestion)) return null
        val selected = suggestion ?: return null
        val lat = selected.latitude ?: return null
        val lon = selected.longitude ?: return null
        return DailyDefaultPlace(selected.label.trim(), lat, lon)
    }

    fun saveSamePlace(store: DailyDefaultStopsRepository, suggestion: AddressSuggestion?): Boolean {
        val place = placeOf(suggestion) ?: return false
        store.save(DailyDefaultStops(samePlace = true, start = place, end = place))
        return true
    }

    fun saveStart(store: DailyDefaultStopsRepository, suggestion: AddressSuggestion?): Boolean {
        val place = placeOf(suggestion) ?: return false
        val current = store.current()
        store.save(current.copy(samePlace = false, start = place))
        return true
    }

    fun saveEnd(store: DailyDefaultStopsRepository, suggestion: AddressSuggestion?): Boolean {
        val place = placeOf(suggestion) ?: return false
        val current = store.current()
        store.save(current.copy(samePlace = false, end = place))
        return true
    }

    fun setSamePlace(store: DailyDefaultStopsRepository, samePlace: Boolean) {
        val current = store.current()
        if (samePlace) {
            val place = current.start ?: current.end
            store.save(DailyDefaultStops(samePlace = true, start = place, end = place))
        } else {
            store.save(current.copy(samePlace = false))
        }
    }
}
