package com.truckie1.app.trips

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Nearest-first AU state pack import order (Project Butter).
 *
 * 1. Driver current / last-known location → states by distance to centroid
 * 2. Else vehicle registration state → that state first, then others by distance
 * 3. Else [OwnedAddressPack.AU_STATES] default order
 *
 * Finished states remain searchable immediately; incomplete states resume later.
 */
data class GeoPoint(val lat: Double, val lon: Double)

object AddressPackImportOrder {
    /**
     * Capital / primary city points (not geometric centroids) so drivers in
     * Brisbane/Perth/Melbourne get their home state first.
     */
    val STATE_CENTROIDS: Map<String, GeoPoint> = mapOf(
        "ACT" to GeoPoint(-35.2809, 149.1300), // Canberra
        "NSW" to GeoPoint(-33.8688, 151.2093), // Sydney
        "NT" to GeoPoint(-12.4634, 130.8456), // Darwin
        "QLD" to GeoPoint(-27.4698, 153.0251), // Brisbane
        "SA" to GeoPoint(-34.9285, 138.6007), // Adelaide
        "TAS" to GeoPoint(-42.8821, 147.3272), // Hobart
        "VIC" to GeoPoint(-37.8136, 144.9631), // Melbourne
        "WA" to GeoPoint(-31.9523, 115.8613), // Perth
    )

    fun orderStates(
        states: List<String> = OwnedAddressPack.AU_STATES,
        location: GeoPoint? = null,
        registrationState: String? = null,
    ): List<String> {
        val normalized = states.map { it.trim().uppercase() }.distinct()
        if (normalized.isEmpty()) return emptyList()

        val origin = when {
            location != null -> location
            !registrationState.isNullOrBlank() ->
                STATE_CENTROIDS[registrationState.trim().uppercase()]
            else -> null
        }
        if (origin == null) {
            // Preserve catalog order (ACT…WA).
            return OwnedAddressPack.AU_STATES.filter { it in normalized } +
                normalized.filter { it !in OwnedAddressPack.AU_STATES }
        }

        val reg = registrationState?.trim()?.uppercase()
        return normalized.sortedWith(
            compareBy<String> { state ->
                // Registration state wins a tiny bump only when no GPS — already
                // handled by origin=centroid. With GPS, pure distance.
                haversineKm(origin, STATE_CENTROIDS[state] ?: origin)
            }.thenBy { state ->
                // Stable tie-break: preferred rego first, then catalog index.
                when {
                    reg != null && state == reg -> -1
                    else -> OwnedAddressPack.AU_STATES.indexOf(state).takeIf { it >= 0 } ?: 99
                }
            },
        )
    }

    fun orderSpecs(
        specs: List<OwnedAddressPack.StatePackSpec>,
        location: GeoPoint? = null,
        registrationState: String? = null,
    ): List<OwnedAddressPack.StatePackSpec> {
        val order = orderStates(
            states = specs.map { it.state },
            location = location,
            registrationState = registrationState,
        )
        val byState = specs.associateBy { it.state.trim().uppercase() }
        return order.mapNotNull { byState[it] }
    }

    fun haversineKm(a: GeoPoint, b: GeoPoint): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }
}
