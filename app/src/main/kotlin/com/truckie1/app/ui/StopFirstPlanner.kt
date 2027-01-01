package com.truckie1.app.ui

import com.truckie1.app.trips.AddressStreetTokens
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

    /** True when every specific query token appears in the verified address label. */
    fun matchesQuery(label: String, query: String): Boolean {
        val tokens = AddressStreetTokens.queryTokens(query)
        if (tokens.isEmpty()) return label.contains(query.trim(), ignoreCase = true)
        val haystack = label.lowercase()
        val specific = tokens.filter { it !in AddressStreetTokens.streetTypeWords }
        val required = specific.ifEmpty { tokens }
        return required.all { token -> haystack.contains(token) }
    }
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
    private val defaults: com.truckie1.app.settings.DailyDefaultStopsRepository? = null,
) {
    val start: RouteEndpoint?
        get() = savedRoute()?.start

    val end: RouteEndpoint?
        get() = savedRoute()?.end

    val roundTrip: Boolean
        get() {
            val saved = savedRoute()
            if (saved != null) return saved.isRoundTrip
            val trip = dayTrip() ?: return false
            return DailyStartEndCatalog.isEnabled(flags) && DayTripCatalog.isRoundTrip(trip)
        }

    val canUseCurrentLocation: Boolean
        get() = savedRoute() != null && currentEndpoint() != null

    fun dayTripId(): String = DayTripCatalog.idFor(today().toEpochDay())

    fun addStop(suggestion: AddressSuggestion?, kind: StopKind): Boolean {
        if (!writable() || !StopFirstCatalog.isGnafVerified(suggestion)) return false
        val selected = suggestion ?: return false
        if (kind == StopKind.START || kind == StopKind.END) return false
        if (dayTripActive()) applyDefaults()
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
        pinDayTripOrder()
        return true
    }

    fun setStart(suggestion: AddressSuggestion?): Boolean {
        val endpoint = verifiedEndpoint(suggestion) ?: return false
        return applySavedEndpoints { route ->
            route.copy(start = endpoint, end = if (route.isRoundTrip) endpoint else route.end)
        }
    }

    fun useCurrentLocation(): Boolean {
        if (dayTripActive()) return false
        val endpoint = currentEndpoint() ?: return false
        return applySavedEndpoints { route ->
            route.copy(start = endpoint, end = if (route.isRoundTrip) endpoint else route.end)
        }
    }

    fun setEnd(suggestion: AddressSuggestion?): Boolean {
        val endpoint = verifiedEndpoint(suggestion) ?: return false
        return applySavedEndpoints { route -> route.copy(end = endpoint) }
    }

    fun setRoundTrip(enabled: Boolean): Boolean {
        val saved = savedRoute()
        if (saved != null) {
            return applySavedEndpoints { route ->
                route.copy(end = if (enabled) route.start else null)
            }
        }
        return false
    }

    /**
     * Adds the Settings default start and end to today's trip.
     * Does nothing for a named route, demo data, or when the flag is off.
     */
    fun applyDefaults(): Boolean {
        if (!writable() || !DailyStartEndCatalog.isEnabled(flags) || !dayTripActive()) return false
        val chosen = defaults?.current() ?: return false
        if (!chosen.isSet) return clearDayTerminals()
        if (!ensureStopTarget()) return false
        val trip = dayTrip() ?: return false
        val stops = trip.stops.filterNot { it.kind == StopKind.START || it.kind == StopKind.END }
        val next = DayTripCatalog.orderedStops(
            stops + terminalStops(trip, chosen.start, chosen.end),
        )
        if (next == trip.stops && trip.start == null && trip.end == null) return false
        routes.replaceActive(trip.copy(start = null, end = null, stops = next))
        return true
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
        applyDefaults()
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

    private fun dayTrip(): Route? = routes.activeRoute()?.takeIf { DayTripCatalog.isDayTrip(it) }
        ?: routes.routeById(dayTripId())

    private fun dayTripActive(): Boolean {
        val active = routes.activeRoute()
        return active == null || DayTripCatalog.isDayTrip(active)
    }

    private fun clearDayTerminals(): Boolean {
        val trip = dayTrip() ?: return false
        val kept = trip.stops.filterNot { it.kind == StopKind.START || it.kind == StopKind.END }
        if (kept == trip.stops && trip.start == null && trip.end == null) return false
        routes.replaceActive(trip.copy(start = null, end = null, stops = kept))
        return true
    }

    private fun terminalStops(
        trip: Route,
        start: com.truckie1.app.settings.DailyDefaultPlace?,
        end: com.truckie1.app.settings.DailyDefaultPlace?,
    ): List<RouteStop> = listOfNotNull(
        start?.let { terminalStop(trip, it, StopKind.START) },
        end?.let { terminalStop(trip, it, StopKind.END) },
    )

    private fun terminalStop(
        trip: Route,
        place: com.truckie1.app.settings.DailyDefaultPlace,
        kind: StopKind,
    ): RouteStop {
        val existing = trip.stops.firstOrNull { it.kind == kind }
        return RouteStop(
            id = existing?.id ?: UUID.randomUUID().toString(),
            addressLabel = place.label,
            latitude = place.latitude,
            longitude = place.longitude,
            kind = kind,
        )
    }

    private fun pinDayTripOrder() {
        val trip = routes.activeRoute()?.takeIf { DayTripCatalog.isDayTrip(it) } ?: return
        val ordered = DayTripCatalog.orderedStops(trip.stops)
        if (ordered != trip.stops || trip.start != null || trip.end != null) {
            routes.replaceActive(trip.copy(start = null, end = null, stops = ordered))
        }
    }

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

/** Routing view of a day trip. Named-route endpoints are not saved on the day trip. */
object DayTripRouting {
    fun routeForGeometry(route: Route, location: LatLngPoint?): Route? {
        if (route.hasEndpoints) return route
        if (!DayTripCatalog.isDayTrip(route)) return null
        val startStop = DayTripCatalog.startStop(route)
        val endStop = DayTripCatalog.endStop(route)
        return when {
            startStop != null && endStop != null -> completeTerminals(route, startStop, endStop)
            startStop == null && endStop == null -> locationFallback(route, location)
            else -> partialTerminals(route, location, startStop, endStop)
        }
    }

    private fun completeTerminals(route: Route, startStop: RouteStop, endStop: RouteStop): Route? {
        val origin = endpointOf(startStop) ?: return null
        val destination = endpointOf(endStop) ?: return null
        return route.copy(start = origin, end = destination, stops = mappableWorkStops(route))
    }

    private fun locationFallback(route: Route, location: LatLngPoint?): Route? {
        val stops = mappableStops(route.stops)
        if (stops.isEmpty()) return null
        val locationOrigin = locationEndpoint(location)
        val origin = locationOrigin ?: endpointOf(stops.first()) ?: return null
        val destination = locationOrigin ?: endpointOf(stops.last())
        val middle = if (locationOrigin != null) stops else stops.drop(1).dropLast(1)
        return route.copy(start = origin, end = destination, stops = middle)
    }

    private fun partialTerminals(
        route: Route,
        location: LatLngPoint?,
        startStop: RouteStop?,
        endStop: RouteStop?,
    ): Route? {
        val work = mappableWorkStops(route)
        val stops = work.ifEmpty { mappableStops(route.stops) }
        if (stops.isEmpty() && startStop == null) return null
        val origin = startStop?.let(::endpointOf)
            ?: locationEndpoint(location)
            ?: stops.firstOrNull()?.let(::endpointOf)
            ?: return null
        val destination = endStop?.let(::endpointOf)
            ?: locationEndpoint(location)
            ?: stops.lastOrNull()?.let(::endpointOf)
            ?: origin
        return route.copy(start = origin, end = destination, stops = work)
    }

    private fun mappableWorkStops(route: Route): List<RouteStop> = mappableStops(DayTripCatalog.workStops(route))

    private fun mappableStops(stops: List<RouteStop>): List<RouteStop> = stops.filter { it.latitude != null && it.longitude != null }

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
