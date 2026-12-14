package com.truckie1.app.profiles

import com.truckie1.trips.ActiveTourFacade
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.Route
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStop
import com.truckie1.trips.TripStop
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * Room-backed [ActiveTourFacade] (ATNA-89 / P1-4 / ATNA-161).
 *
 * [ActiveTourSession] remains the in-process editable SoT (active + saved library);
 * every mutation write-throughs to [ActiveTourDao] on [io]. Hydrates once at
 * construction so process death restores saved routes and the active pointer.
 * Demo mode does **not** use this.
 *
 * Gherkin: features/room_route_persist.feature, features/view_cancel_routes.feature
 */
class RoomActiveTour(
    private val dao: ActiveTourDao,
    private val session: ActiveTourSession = ActiveTourSession(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ActiveTourFacade {

    init {
        hydrate()
    }

    private fun hydrate() {
        val snapshot = db { dao.loadActiveTour() }
        session.replaceLibrary(snapshot.routes, snapshot.route?.id)
        session.lastOptimizeMode = snapshot.lastOptimizeMode
    }

    private fun persist() {
        db {
            dao.persistLibrary(
                routes = session.listRoutes(),
                activeRouteId = session.activeRoute()?.id,
                lastOptimizeMode = session.lastOptimizeMode,
            )
        }
    }

    private fun <T> db(block: suspend () -> T): T = runBlocking(io) { block() }

    // --- RouteRepository ---

    override fun activeRoute(): Route? = session.activeRoute()

    override fun listRoutes(): List<Route> = session.listRoutes()

    override fun routeById(id: String): Route? = session.routeById(id)

    override fun countRoutesOnDate(epochDay: Long): Int = session.countRoutesOnDate(epochDay)

    override fun createRoute(
        name: String?,
        dateChoice: RouteDateChoice,
        today: LocalDate,
        customDate: LocalDate?,
        start: RouteEndpoint?,
        end: RouteEndpoint?,
        vehicleRego: String?,
    ): Route {
        val route = session.createRoute(
            name = name,
            dateChoice = dateChoice,
            today = today,
            customDate = customDate,
            start = start,
            end = end,
            vehicleRego = vehicleRego,
        )
        persist()
        return route
    }

    override fun addStop(stop: RouteStop) {
        session.addStop(stop)
        persist()
    }

    override fun removeStop(id: String) {
        session.removeStop(id)
        persist()
    }

    override fun updateStop(stop: RouteStop) {
        session.updateStop(stop)
        persist()
    }

    override fun clear() {
        session.clear()
        persist()
    }

    override fun replaceActive(route: Route?) {
        session.replaceActive(route)
        persist()
    }

    override fun openRoute(id: String): Boolean {
        val ok = session.openRoute(id)
        if (ok) persist()
        return ok
    }

    override fun cancelRoute(id: String): Boolean {
        val ok = session.cancelRoute(id)
        if (ok) persist()
        return ok
    }

    override fun deleteRoute(id: String): Boolean {
        val ok = session.deleteRoute(id)
        if (ok) persist()
        return ok
    }

    // --- TripRepository ---

    override var lastOptimizeMode: OptimizeMode?
        get() = session.lastOptimizeMode
        set(value) {
            session.lastOptimizeMode = value
            persist()
        }

    override fun stops(): List<TripStop> = session.stops()

    override fun addStop(stop: TripStop) {
        session.addStop(stop)
        persist()
    }

    override fun moveStop(fromIndex: Int, toIndex: Int) {
        session.moveStop(fromIndex, toIndex)
        persist()
    }

    override fun replaceStops(newStops: List<TripStop>) {
        session.replaceStops(newStops)
        persist()
    }

    override fun updateStop(stop: TripStop) {
        session.updateStop(stop)
        persist()
    }
}
