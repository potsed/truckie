package com.truckie1.trips

import java.time.LocalDate
import java.util.UUID

/**
 * Single active-tour facade for map-home [Route] + Plan Trip / Optimise
 * [TripStop] projection (`ff_active_tour`, ATNA-86 / P1-1), plus a saved-routes
 * library for Routes list (`ff_view_cancel_routes`, ATNA-161).
 *
 * [Route] is the editable source of truth. [TripRepository] methods project
 * through [TripStopProjection] so Optimise and clearance helpers keep their
 * existing [TripStop] surface without a parallel stop list.
 *
 * Gherkin: features/active_tour.feature, features/view_cancel_routes.feature
 */
class ActiveTourSession : ActiveTourFacade {
    private val byId = linkedMapOf<String, Route>()
    private var activeId: String? = null

    override var lastOptimizeMode: OptimizeMode? = null

    // --- RouteRepository ---

    override fun activeRoute(): Route? = activeId?.let { byId[it] }

    override fun listRoutes(): List<Route> = storedRoutes().filterNot { DayTripCatalog.isDayTrip(it) }

    /** Library rows including the current day trip, for Room persistence. */
    fun storedRoutes(): List<Route> = byId.values
        .filter { it.status != RouteStatus.CANCELLED }
        .sortedWith(
            compareByDescending<Route> { it.dateEpochDay }
                .thenBy { it.name.orEmpty() },
        )

    override fun routeById(id: String): Route? = byId[id]

    override fun countRoutesOnDate(epochDay: Long): Int = listRoutes().count { it.dateEpochDay == epochDay }

    override fun createRoute(
        name: String?,
        dateChoice: RouteDateChoice,
        today: LocalDate,
        customDate: LocalDate?,
        start: RouteEndpoint?,
        end: RouteEndpoint?,
        vehicleRego: String?,
    ): Route {
        val date = when (dateChoice) {
            RouteDateChoice.TODAY -> today

            RouteDateChoice.TOMORROW -> today.plusDays(1)

            RouteDateChoice.CUSTOM -> requireNotNull(customDate) {
                "customDate required when dateChoice is CUSTOM"
            }
        }
        val route = Route(
            id = UUID.randomUUID().toString(),
            name = name?.trim()?.takeIf { it.isNotEmpty() },
            dateEpochDay = date.toEpochDay(),
            status = RouteStatus.DRAFT,
            start = start,
            end = end,
            stops = emptyList(),
            vehicleRego = vehicleRego?.trim()?.takeIf { it.isNotEmpty() },
        )
        byId[route.id] = route
        activeId = route.id
        return route
    }

    override fun addStop(stop: RouteStop) {
        val route = requireNotNull(activeRoute()) { "Create a route before adding stops" }
        require(route.stops.none { it.id == stop.id }) { "Duplicate stop id: ${stop.id}" }
        val ordered = stop.copy(order = route.stops.size)
        putActive(route.copy(stops = route.stops + ordered, status = RouteStatus.ACTIVE))
    }

    override fun removeStop(id: String) {
        val route = activeRoute() ?: return
        val remaining = route.stops.filterNot { it.id == id }
            .mapIndexed { index, stop -> stop.copy(order = index) }
        putActive(route.copy(stops = remaining))
    }

    override fun updateStop(stop: RouteStop) {
        val route = requireNotNull(activeRoute()) { "Create a route before updating stops" }
        val index = route.stops.indexOfFirst { it.id == stop.id }
        require(index >= 0) { "Unknown stop id: ${stop.id}" }
        val previous = route.stops[index]
        val next = route.stops.toMutableList()
        next[index] = stop.copy(order = previous.order)
        putActive(route.copy(stops = next))
    }

    override fun clear() {
        val id = activeId
        activeId = null
        lastOptimizeMode = null
        if (id != null) {
            byId.remove(id)
        }
    }

    override fun replaceActive(route: Route?) {
        if (route == null) {
            activeId = null
            lastOptimizeMode = null
            return
        }
        byId[route.id] = route
        activeId = route.id
    }

    override fun openRoute(id: String): Boolean {
        val route = byId[id] ?: return false
        if (route.status == RouteStatus.CANCELLED) return false
        activeId = id
        return true
    }

    override fun cancelRoute(id: String): Boolean = removeRoute(id)

    override fun deleteRoute(id: String): Boolean = removeRoute(id)

    private fun removeRoute(id: String): Boolean {
        if (!byId.containsKey(id)) return false
        byId.remove(id)
        if (activeId == id) {
            activeId = null
            lastOptimizeMode = null
        }
        return true
    }

    private fun putActive(route: Route) {
        byId[route.id] = route
        activeId = route.id
    }

    /** Test / Room hydrate: replace the in-memory library and active pointer. */
    fun replaceLibrary(routes: List<Route>, activeRouteId: String?) {
        byId.clear()
        routes.forEach { byId[it.id] = it }
        activeId = activeRouteId?.takeIf { byId.containsKey(it) }
        if (activeId == null) {
            lastOptimizeMode = null
        }
    }

    // --- TripRepository (projection over active Route.stops) ---

    override fun stops(): List<TripStop> = TripStopProjection.toTripStops(activeRoute()?.stops.orEmpty())

    override fun addStop(stop: TripStop) {
        ensureDraftRoute()
        val route = requireNotNull(activeRoute())
        require(route.stops.none { it.id == stop.id }) { "Duplicate stop id: ${stop.id}" }
        addStop(
            TripStopProjection.toRouteStop(
                stop = stop,
                order = route.stops.size,
            ),
        )
    }

    override fun moveStop(fromIndex: Int, toIndex: Int) {
        val route = activeRoute() ?: return
        val current = route.stops.toMutableList()
        require(fromIndex in current.indices) { "fromIndex out of range" }
        require(toIndex in current.indices) { "toIndex out of range" }
        if (fromIndex == toIndex) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        putActive(
            route.copy(
                stops = current.mapIndexed { index, stop -> stop.copy(order = index) },
            ),
        )
    }

    override fun replaceStops(newStops: List<TripStop>) {
        ensureDraftRoute()
        val previous = activeRoute()?.stops.orEmpty()
        val restored = TripStopProjection.toRouteStops(newStops, previous = previous)
        putActive(
            activeRoute()!!.copy(
                stops = restored,
                status = if (restored.isEmpty()) RouteStatus.DRAFT else RouteStatus.ACTIVE,
            ),
        )
    }

    override fun updateStop(stop: TripStop) {
        val route = requireNotNull(activeRoute()) { "Create a route before updating stops" }
        val index = route.stops.indexOfFirst { it.id == stop.id }
        require(index >= 0) { "Unknown stop id: ${stop.id}" }
        val previous = route.stops[index]
        val updated = TripStopProjection.toRouteStop(
            stop = stop,
            order = previous.order,
            kind = previous.kind,
        )
        val next = route.stops.toMutableList()
        next[index] = updated
        putActive(route.copy(stops = next))
    }

    private fun ensureDraftRoute() {
        if (activeRoute() != null) return
        createRoute(
            name = null,
            dateChoice = RouteDateChoice.TODAY,
            today = LocalDate.now(),
            customDate = null,
            start = null,
            end = null,
            vehicleRego = null,
        )
    }
}
