package com.truckie1.app.trips

import android.content.Context
import android.content.SharedPreferences

/**
 * Last-known coarse location + optional vehicle registration state for
 * nearest-first pack import. Never blocks on a fresh GPS fix.
 */
interface AddressPackImportLocationSource {
    fun lastKnownLocation(): GeoPoint?
    fun registrationState(): String?
}

class PrefsAddressPackImportLocationSource(
    context: Context,
    private val registrationStateProvider: () -> String? = { null },
) : AddressPackImportLocationSource {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun lastKnownLocation(): GeoPoint? {
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LON)) return null
        val lat = prefs.getFloat(KEY_LAT, Float.NaN)
        val lon = prefs.getFloat(KEY_LON, Float.NaN)
        if (lat.isNaN() || lon.isNaN()) return null
        return GeoPoint(lat.toDouble(), lon.toDouble())
    }

    override fun registrationState(): String? = registrationStateProvider()

    fun remember(location: GeoPoint) {
        prefs.edit()
            .putFloat(KEY_LAT, location.lat.toFloat())
            .putFloat(KEY_LON, location.lon.toFloat())
            .apply()
    }

    companion object {
        const val PREFS: String = "truckie_address_pack_import"
        const val KEY_LAT: String = "last_lat"
        const val KEY_LON: String = "last_lon"
    }
}
