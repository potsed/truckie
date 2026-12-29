package com.truckie1.app.ui

import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.routing.LatLngPoint
import com.truckie1.trips.DefaultRouteName
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteRepository
import com.truckie1.trips.RouteStatus
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import java.time.LocalDate
import java.util.UUID

/** Gherkin: features/stop_first_pullup.feature */
object StopFirstCatalog {
    const val FLAG_KEY: String = FlagKeys.STOP_FIRST_PULLUP
    const val CURRENT_LOCATION = "Current location"
    private const val GNAF = "gnaf"
    private const val MAX_LATITUDE = 90.0
    private const val MAX_LONGITUDE = 180.0

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun isGnafVerified(suggestion: AddressSuggestion?): Boolean {
        if (suggestion == null || !suggestion.isVerified || suggestion.source != GNAF) return false
        val lat = suggestion.latitude ?: return false
        val lon = suggestion.longitude ?: return false
        return validCoordinates(lat, lon)
    }

    fun validCoordinates(lat: Double, lon: Double): Boolean = lat.isFinite() && lon.isFinite() &&
        lat in -MAX_LATITUDE..MAX_LATITUDE && lon in -MAX_LONGITUDE..MAX_LONGITUDE
}

/**
 * Creates a route when the driver adds the first verified stop.
 * Choices made before that stop stay in memory; existing saved routes are retained.
 */
class StopFirstPlanner(
    private val routes: RouteRepository,
    private val flags: FeatureFlags,
    private val location: () -> LatLngPoint?,
    private val vehicleRego: () -> String? = { null },
    private val waiting: StopFirstWaitingStarts = MemoryStopFirstWaitingStarts(),
) {
    private var draftStart: RouteEndpoint? = null
    private var draftEnd: RouteEndpoint? = null
    private var draftRoundTrip = true

    val start: RouteEndpoint?
        get() {
            val route = routes.activeRoute()
            return if (route != null) route.start else draftStart ?: currentEndpoint()
        }

    val end: RouteEndpoint?
        get() {
            val route = routes.activeRoute()
            return when {
                route != null -> route.end
                draftRoundTrip -> start
                else -> draftEnd
            }
        }

    val roundTrip: Boolean
        get() {
            val route = routes.activeRoute() ?: return draftRoundTrip
            val s = route.start
            val e = route.end
            return when {
                s != null && e != null -> s.samePlaceAs(e)
                s == null && e == null -> waiting.get(route.id) == true
                else -> false
            }
        }

    val canUseCurrentLocation: Boolean
        get() = currentEndpoint() != null

    fun addStop(suggestion: AddressSuggestion?, kind: StopKind): Boolean {
        if (!writable() || !StopFirstCatalog.isGnafVerified(suggestion)) return false
        val selected = suggestion ?: return false
        val stop = RouteStop(
            id = UUID.randomUUID().toString(),
            addressLabel = selected.label.trim(),
            latitude = selected.latitude,
            longitude = selected.longitude,
            kind = kind,
        )
        if (routes.activeRoute() != null) {
            routes.addStop(stop)
        } else {
            val today = LocalDate.now()
            val initialStart = start
            val route = Route(
                id = UUID.randomUUID().toString(),
                name = DefaultRouteName.format(today, routes.countRoutesOnDate(today.toEpochDay())),
                dateEpochDay = today.toEpochDay(),
                status = RouteStatus.ACTIVE,
                start = initialStart,
                end = if (draftRoundTrip) initialStart else draftEnd,
                stops = listOf(stop),
                vehicleRego = vehicleRego()?.trim()?.takeIf { it.isNotEmpty() },
            )
            routes.replaceActive(route)
            if (initialStart == null) {
                waiting.set(route.id, draftRoundTrip)
            }
            resetDraft()
        }
        return true
    }

    fun setStart(suggestion: AddressSuggestion?): Boolean {
        val endpoint = verifiedEndpoint(suggestion)
        if (!writable() || endpoint == null) return false
        applyStart(endpoint)
        return true
    }

    fun useCurrentLocation(): Boolean {
        val endpoint = currentEndpoint()
        if (!writable() || endpoint == null) return false
        applyStart(endpoint)
        return true
    }

    fun setEnd(suggestion: AddressSuggestion?): Boolean {
        val endpoint = verifiedEndpoint(suggestion)
        if (!writable() || endpoint == null) return false
        val route = routes.activeRoute()
        if (route == null) {
            draftEnd = endpoint
            draftRoundTrip = false
        } else {
            routes.replaceActive(route.copy(end = endpoint))
            if (waiting.get(route.id) != null) waiting.set(route.id, false)
        }
        return true
    }

    fun setRoundTrip(enabled: Boolean): Boolean {
        if (!writable()) return false
        if (roundTrip == enabled) return true
        val route = routes.activeRoute()
        if (route == null) {
            draftRoundTrip = enabled
            draftEnd = null
        } else {
            routes.replaceActive(route.copy(end = if (enabled) route.start else null))
            if (waiting.get(route.id) != null) waiting.set(route.id, enabled)
        }
        return true
    }

    /** Fill a start that was unavailable when the driver added the first stop. */
    fun onLocationAvailable(): Boolean {
        val route = routes.activeRoute()
        val endpoint = currentEndpoint()
        if (!writable() || route == null || endpoint == null) return false
        if (waiting.get(route.id) == null || route.start != null) return false
        applyStart(endpoint)
        return true
    }

    /** Leaves every saved route in the library and opens an empty stop list. */
    fun startNewStops(): Boolean {
        if (!writable()) return false
        routes.replaceActive(null)
        resetDraft()
        return true
    }

    private fun applyStart(endpoint: RouteEndpoint) {
        val route = routes.activeRoute()
        if (route == null) {
            draftStart = endpoint
            return
        }
        val loop = roundTrip
        waiting.set(route.id, null)
        routes.replaceActive(route.copy(start = endpoint, end = if (loop) endpoint else route.end))
    }

    private fun writable(): Boolean = StopFirstCatalog.isEnabled(flags) && !DemoModeCatalog.isEnabled(flags)

    private fun currentEndpoint(): RouteEndpoint? {
        val point = location() ?: return null
        if (!StopFirstCatalog.validCoordinates(point.latitude, point.longitude)) return null
        return RouteEndpoint(StopFirstCatalog.CURRENT_LOCATION, point.latitude, point.longitude)
    }

    private fun verifiedEndpoint(suggestion: AddressSuggestion?): RouteEndpoint? {
        if (suggestion == null || !StopFirstCatalog.isGnafVerified(suggestion)) return null
        val lat = suggestion.latitude ?: return null
        val lon = suggestion.longitude ?: return null
        return RouteEndpoint(suggestion.label.trim(), lat, lon)
    }

    private fun resetDraft() {
        draftStart = null
        draftEnd = null
        draftRoundTrip = true
    }
}

/** Remembers routes whose start is waiting for the first location fix. */
interface StopFirstWaitingStarts {
    /** Round-trip choice, or null when the route is not waiting. */
    fun get(routeId: String): Boolean?
    fun set(routeId: String, roundTrip: Boolean?)
}

class MemoryStopFirstWaitingStarts : StopFirstWaitingStarts {
    private val values = mutableMapOf<String, Boolean>()
    override fun get(routeId: String): Boolean? = values[routeId]
    override fun set(routeId: String, roundTrip: Boolean?) {
        if (roundTrip == null) values.remove(routeId) else values[routeId] = roundTrip
    }
}

internal class SharedStopFirstWaitingStarts(context: android.content.Context) : StopFirstWaitingStarts {
    private val prefs = context.applicationContext.getSharedPreferences(
        "stop_first_waiting_starts",
        android.content.Context.MODE_PRIVATE,
    )

    override fun get(routeId: String): Boolean? = if (prefs.contains(routeId)) prefs.getBoolean(routeId, true) else null

    override fun set(routeId: String, roundTrip: Boolean?) {
        prefs.edit().apply {
            if (roundTrip == null) remove(routeId) else putBoolean(routeId, roundTrip)
        }.apply()
    }
}
