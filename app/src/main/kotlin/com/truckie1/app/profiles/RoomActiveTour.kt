package com.truckie1.app.profiles

import com.truckie1.trips.ActiveTourFacade
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.Route
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStop
import com.truckie1.trips.TripStop
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

/**
 * Room-backed [ActiveTourFacade] (ATNA-89 / P1-4 / ATNA-161).
 *
 * [ActiveTourSession] remains the in-process editable SoT (active + saved library);
 * every mutation write-throughs to [ActiveTourDao] on [io]. Hydrates **lazily on
 * first read/write** (Project Butter) so [com.truckie1.app.TruckieApp.onCreate]
 * construction does not block the first frame on Room. Demo mode does **not**
 * use this.
 *
 * Gherkin: features/room_route_persist.feature, features/view_cancel_routes.feature,
 * features/startup_defer.feature
 */
class RoomActiveTour(
    private val dao: ActiveTourDao,
    private val session: ActiveTourSession = ActiveTourSession(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ActiveTourFacade {

    @Volatile
    private var hydrated: Boolean = false
    private val hydrateLock = Any()

    /** True after the first Room snapshot has been applied. */
    val isHydrated: Boolean
        get() = hydrated

    private fun ensureHydrated() {
        if (hydrated) return
        synchronized(hydrateLock) {
            if (hydrated) return
            hydrate()
            hydrated = true
        }
    }

    private fun hydrate() {
        val snapshot = db { dao.loadActiveTour() }
        session.replaceLibrary(snapshot.routes, snapshot.route?.id)
        session.lastOptimizeMode = snapshot.lastOptimizeMode
    }

    private fun persist() {
        db {
            dao.persistLibrary(
                routes = session.storedRoutes(),
                activeRouteId = session.activeRoute()?.id,
                lastOptimizeMode = session.lastOptimizeMode,
            )
        }
    }

    private fun <T> db(block: suspend () -> T): T = runBlocking(io) { block() }

    // --- RouteRepository ---

    override fun activeRoute(): Route? {
        ensureHydrated()
        return session.activeRoute()
    }

    override fun listRoutes(): List<Route> {
        ensureHydrated()
        return session.listRoutes()
    }

    override fun routeById(id: String): Route? {
        ensureHydrated()
        return session.routeById(id)
    }

    override fun countRoutesOnDate(epochDay: Long): Int {
        ensureHydrated()
        return session.countRoutesOnDate(epochDay)
    }

    override fun createRoute(
        name: String?,
        dateChoice: RouteDateChoice,
        today: LocalDate,
        customDate: LocalDate?,
        start: RouteEndpoint?,
        end: RouteEndpoint?,
        vehicleRego: String?,
    ): Route {
        ensureHydrated()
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
        ensureHydrated()
        session.addStop(stop)
        persist()
    }

    override fun removeStop(id: String) {
        ensureHydrated()
        session.removeStop(id)
        persist()
    }

    override fun updateStop(stop: RouteStop) {
        ensureHydrated()
        session.updateStop(stop)
        persist()
    }

    override fun clear() {
        ensureHydrated()
        session.clear()
        persist()
    }

    override fun replaceActive(route: Route?) {
        ensureHydrated()
        session.replaceActive(route)
        persist()
    }

    override fun openRoute(id: String): Boolean {
        ensureHydrated()
        val ok = session.openRoute(id)
        if (ok) persist()
        return ok
    }

    override fun cancelRoute(id: String): Boolean {
        ensureHydrated()
        val ok = session.cancelRoute(id)
        if (ok) persist()
        return ok
    }

    override fun deleteRoute(id: String): Boolean {
        ensureHydrated()
        val ok = session.deleteRoute(id)
        if (ok) persist()
        return ok
    }

    // --- TripRepository ---

    override var lastOptimizeMode: OptimizeMode?
        get() {
            ensureHydrated()
            return session.lastOptimizeMode
        }
        set(value) {
            ensureHydrated()
            session.lastOptimizeMode = value
            persist()
        }

    override fun stops(): List<TripStop> {
        ensureHydrated()
        return session.stops()
    }

    override fun addStop(stop: TripStop) {
        ensureHydrated()
        session.addStop(stop)
        persist()
    }

    override fun moveStop(fromIndex: Int, toIndex: Int) {
        ensureHydrated()
        session.moveStop(fromIndex, toIndex)
        persist()
    }

    override fun replaceStops(newStops: List<TripStop>) {
        ensureHydrated()
        session.replaceStops(newStops)
        persist()
    }

    override fun updateStop(stop: TripStop) {
        ensureHydrated()
        session.updateStop(stop)
        persist()
    }
}
