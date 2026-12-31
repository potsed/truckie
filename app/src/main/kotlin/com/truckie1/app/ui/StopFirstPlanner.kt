package com.truckie1.app.ui

import com.truckie1.app.trips.AddressSuggestion
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.routing.LatLngPoint
import com.truckie1.trips.DayTripCatalog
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
 * Adds verified daily stops without creating a saved route.
 * A named route is used only after the driver opens or creates one.
 */
class StopFirstPlanner(
    private val routes: RouteRepository,
    private val flags: FeatureFlags,
    private val location: () -> LatLngPoint?,
    private val vehicleRego: () -> String? = { null },
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    val start: RouteEndpoint?
        get() = savedRoute()?.start

    val end: RouteEndpoint?
        get() = savedRoute()?.end

    val roundTrip: Boolean
        get() = savedRoute()?.isRoundTrip == true

    val canUseCurrentLocation: Boolean
        get() = currentEndpoint() != null

    fun dayTripId(): String = DayTripCatalog.idFor(today().toEpochDay())

    fun addStop(suggestion: AddressSuggestion?, kind: StopKind): Boolean {
        if (!writable() || !StopFirstCatalog.isGnafVerified(suggestion)) return false
        val selected = suggestion ?: return false
        if (!ensureStopTarget()) return false
        routes.addStop(
            RouteStop(
                id = UUID.randomUUID().toString(),
                addressLabel = selected.label.trim(),
                latitude = selected.latitude,
                longitude = selected.longitude,
                kind = kind,
            ),
        )
        return true
    }

    fun setStart(suggestion: AddressSuggestion?): Boolean {
        val endpoint = verifiedEndpoint(suggestion) ?: return false
        return applySavedEndpoints { route ->
            route.copy(start = endpoint, end = if (route.isRoundTrip) endpoint else route.end)
        }
    }

    fun useCurrentLocation(): Boolean {
        val endpoint = currentEndpoint() ?: return false
        return applySavedEndpoints { route ->
            route.copy(start = endpoint, end = if (route.isRoundTrip) endpoint else route.end)
        }
    }

    fun setEnd(suggestion: AddressSuggestion?): Boolean {
        val endpoint = verifiedEndpoint(suggestion) ?: return false
        return applySavedEndpoints { route -> route.copy(end = endpoint) }
    }

    fun setRoundTrip(enabled: Boolean): Boolean = applySavedEndpoints { route ->
        route.copy(end = if (enabled) route.start else null)
    }

    /** Shows today's stops again and leaves saved routes in the library. */
    fun startNewStops(): Boolean {
        if (!writable()) return false
        val id = dayTripId()
        if (routes.routeById(id) != null) {
            routes.openRoute(id)
        } else {
            routes.replaceActive(null)
        }
        return true
    }

    private fun ensureStopTarget(): Boolean {
        val active = routes.activeRoute()
        if (active != null && !DayTripCatalog.isDayTrip(active)) return true
        val id = dayTripId()
        if (routes.routeById(id) != null) return routes.openRoute(id)
        routes.replaceActive(
            Route(
                id = id,
                name = null,
                dateEpochDay = today().toEpochDay(),
                status = RouteStatus.ACTIVE,
                vehicleRego = vehicleRego()?.trim()?.takeIf { it.isNotEmpty() },
            ),
        )
        return routes.activeRoute()?.id == id
    }

    private fun savedRoute(): Route? = routes.activeRoute()?.takeUnless { DayTripCatalog.isDayTrip(it) }

    private fun applySavedEndpoints(update: (Route) -> Route): Boolean {
        val route = savedRoute() ?: return false
        if (!writable()) return false
        routes.replaceActive(update(route))
        return true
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
}

/** Latest home-map fix used to route daily stops without saving a route. */
internal object StopFirstMapLocation {
    @Volatile
    var latest: LatLngPoint? = null
}

/** Routing view of a day trip. Endpoints are not saved on the day trip. */
object DayTripRouting {
    fun routeForGeometry(route: Route, location: LatLngPoint?): Route? {
        if (route.hasEndpoints) return route
        if (!DayTripCatalog.isDayTrip(route)) return null
        val stops = route.stops.filter { it.latitude != null && it.longitude != null }
        if (stops.isEmpty()) return null
        val origin = locationEndpoint(location) ?: endpointOf(stops.first()) ?: return null
        val destination = if (locationEndpoint(location) != null) origin else endpointOf(stops.last())
        val middle = if (locationEndpoint(location) != null) stops else stops.drop(1).dropLast(1)
        return route.copy(start = origin, end = destination, stops = middle)
    }

    private fun locationEndpoint(location: LatLngPoint?): RouteEndpoint? {
        val point = location ?: return null
        if (!StopFirstCatalog.validCoordinates(point.latitude, point.longitude)) return null
        return RouteEndpoint(StopFirstCatalog.CURRENT_LOCATION, point.latitude, point.longitude)
    }

    private fun endpointOf(stop: RouteStop): RouteEndpoint? {
        val lat = stop.latitude ?: return null
        val lon = stop.longitude ?: return null
        return RouteEndpoint(stop.addressLabel, lat, lon)
    }
}
