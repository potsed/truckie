package com.truckie1.trips

import java.time.LocalDate

/**
 * Active [Route] store for the map-first home drag sheet, plus the saved-routes
 * library used by Routes list (`ff_view_cancel_routes`, ATNA-161).
 * Real and demo modes share this contract — only the backing dataset differs.
 * Implemented by [ActiveTourFacade] / [ActiveTourSession] (ATNA-86 / ATNA-89).
 */
interface RouteRepository {
    fun activeRoute(): Route?

    /** Saved / planned routes (newest date first). Excludes cancelled. */
    fun listRoutes(): List<Route>

    fun routeById(id: String): Route?

    fun countRoutesOnDate(epochDay: Long): Int

    fun createRoute(
        name: String?,
        dateChoice: RouteDateChoice,
        today: LocalDate = LocalDate.now(),
        customDate: LocalDate? = null,
        start: RouteEndpoint? = null,
        end: RouteEndpoint? = null,
        vehicleRego: String? = null,
    ): Route

    fun addStop(stop: RouteStop)
    fun removeStop(id: String)

    /**
     * Updates an existing stop by id (address, coords, kind, cargo).
     * Preserves list position ([RouteStop.order] from the previous row).
     */
    fun updateStop(stop: RouteStop)

    fun clear()

    /** Replaces the active route in one shot. Pass null to clear the active pointer only. */
    fun replaceActive(route: Route?)

    /** Makes [id] the active route. Returns false when unknown. */
    fun openRoute(id: String): Boolean

    /**
     * Cancels [id]: clears active when it matches, removes the route from the library.
     * Returns false when unknown.
     */
    fun cancelRoute(id: String): Boolean

    /**
     * Deletes [id] from the library. Clears active when it matches.
     * Returns false when unknown.
     */
    fun deleteRoute(id: String): Boolean
}
