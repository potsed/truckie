package com.truckie1.app.ui

import com.truckie1.app.routing.ActiveTourPath
import com.truckie1.app.routing.GeographicTourOrderCatalog
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.LatLngPoint
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.OptimizeResult
import com.truckie1.routing.RoutePath
import com.truckie1.trips.Route
import com.truckie1.trips.RouteRepository
import com.truckie1.trips.TripRepository
import com.truckie1.trips.TripStopProjection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Optimises the active stop list off the main thread through the existing tour composer.
 * Results are applied only if the same route and data source are still active.
 * Gherkin: features/stop_first_pullup.feature
 */
class StopFirstOptimizer(
    private val routes: () -> RouteRepository,
    private val trips: () -> TripRepository,
    private val flags: FeatureFlags,
    private val composer: () -> MultiStopTourComposer,
    private val vehicle: () -> Vehicle?,
    private val bufferM: () -> Double,
    private val polyline: MapRoutePolylineSession,
    private val routingContext: () -> Any? = { null },
    private val location: () -> LatLngPoint? = { StopFirstMapLocation.latest },
) {
    sealed class Result {
        data object Done : Result()
        data object Skipped : Result()
        data object Stale : Result()
        data class Blocked(val reason: String) : Result()
    }

    private data class Key(
        val route: Route,
        val vehicle: Vehicle,
        val buffer: Double,
        val context: Any?,
    )

    private data class Cached(
        val repository: RouteRepository,
        val key: Key,
        val path: RoutePath?,
        val result: Result,
    )

    private var cached: Cached? = null

    /** True until the current route has an optimisation result. */
    fun isPending(): Boolean {
        if (!StopFirstCatalog.isEnabled(flags) || !flags.isEnabled(FlagKeys.ROUTE_OPTIMIZE)) return false
        val repository = routes()
        val route = repository.activeRoute() ?: return false
        val activeVehicle = vehicle() ?: return false
        if (!canOptimize(route)) return false
        val previous = cached
        val key = Key(route, activeVehicle, bufferM(), routingContext())
        return previous == null || previous.repository !== repository || previous.key != key
    }

    fun blockedReason(): String? {
        if (isPending()) return null
        val previous = cached ?: return null
        val route = routes().activeRoute()
        return if (previous.repository === routes() && previous.key.route == route) {
            (previous.result as? Result.Blocked)?.reason
        } else {
            null
        }
    }

    suspend fun optimizeActive(): Result {
        if (!StopFirstCatalog.isEnabled(flags) || !flags.isEnabled(FlagKeys.ROUTE_OPTIMIZE)) {
            return Result.Skipped
        }
        val repository = routes()
        val before = repository.activeRoute() ?: return Result.Skipped
        val activeVehicle = vehicle() ?: return Result.Skipped
        if (!canOptimize(before)) return Result.Skipped

        val key = Key(before, activeVehicle, bufferM(), routingContext())
        val previous = cached
        if (previous != null && previous.repository === repository && previous.key == key) {
            previous.path?.let { polyline.rememberOptimised(it) }
            return previous.result
        }

        val result = route(before, activeVehicle, key.buffer)
        currentCoroutineContext().ensureActive()
        if (!stillCurrent(repository, before, activeVehicle, key)) return Result.Stale
        return store(repository, key, result)
    }

    private suspend fun route(before: Route, vehicle: Vehicle, buffer: Double): OptimizeResult {
        val tour = composer()
        val routing = DayTripRouting.routeForGeometry(before, location())
            ?: return OptimizeResult.Blocked("Could not optimise stops")
        val waypoints = ActiveTourPath.tourStopsFrom(routing)
        val workCount = if (com.truckie1.trips.DayTripCatalog.isDayTrip(before)) {
            com.truckie1.trips.DayTripCatalog.workStops(before).size
        } else {
            before.stops.size
        }
        return if (workCount <= 1) {
            tour.composeOrdered(waypoints, vehicle, buffer)
        } else {
            tour.optimize(waypoints, vehicle, buffer)
        }
    }

    private fun stillCurrent(
        repository: RouteRepository,
        before: Route,
        activeVehicle: Vehicle,
        key: Key,
    ): Boolean {
        val sameRoute = routes() === repository && repository.activeRoute() == before
        val sameVehicle = vehicle() == activeVehicle && bufferM() == key.buffer
        val sameContext = routingContext() == key.context && StopFirstCatalog.isEnabled(flags)
        return sameRoute && sameVehicle && sameContext
    }

    private fun store(repository: RouteRepository, key: Key, result: OptimizeResult): Result = when (result) {
        is OptimizeResult.Blocked -> {
            polyline.clear()
            Result.Blocked(result.reason).also {
                cached = Cached(repository, key, null, it)
            }
        }

        is OptimizeResult.Ok -> apply(repository, key, result)
    }

    /** Keep a manual order chosen on the secondary trip screen until the stops change. */
    fun acceptCurrent() {
        val repository = routes()
        val route = repository.activeRoute() ?: return
        val activeVehicle = vehicle() ?: return
        cached = Cached(
            repository = repository,
            key = Key(route, activeVehicle, bufferM(), routingContext()),
            path = polyline.lastOptimisedPath(),
            result = Result.Done,
        )
    }

    private fun canOptimize(route: Route): Boolean {
        if (route.stops.isEmpty() || route.stops.any { it.latitude == null || it.longitude == null }) {
            return false
        }
        return route.hasEndpoints || DayTripRouting.routeForGeometry(route, location()) != null
    }

    private fun apply(repository: RouteRepository, key: Key, result: OptimizeResult.Ok): Result {
        val before = key.route
        val ordered = result.orderedStops
        val middle = ordered.drop(1).dropLast(1).map { it.id }
        val dayTrip = com.truckie1.trips.DayTripCatalog.isDayTrip(before)
        val work = if (dayTrip) com.truckie1.trips.DayTripCatalog.workStops(before) else before.stops
        val byId = work.associateBy { it.id }
        val valid = ordered.firstOrNull()?.id == GeographicTourOrderCatalog.START_ID &&
            ordered.lastOrNull()?.id == GeographicTourOrderCatalog.END_ID &&
            middle.size == work.size &&
            middle.toSet() == byId.keys
        if (!valid) {
            return Result.Blocked("Could not optimise stops").also {
                cached = Cached(repository, key, null, it)
            }
        }

        val reorderedWork = middle.map { id -> byId.getValue(id) }
        val stops = if (dayTrip) {
            com.truckie1.trips.DayTripCatalog.orderedStops(
                listOfNotNull(
                    com.truckie1.trips.DayTripCatalog.startStop(before),
                ) + reorderedWork + listOfNotNull(
                    com.truckie1.trips.DayTripCatalog.endStop(before),
                ),
            )
        } else {
            reorderedWork.mapIndexed { index, stop -> stop.copy(order = index) }
        }
        if (stops != before.stops) {
            if (DemoModeCatalog.isEnabled(flags)) {
                trips().replaceStops(TripStopProjection.toTripStops(stops))
            } else {
                repository.replaceActive(before.copy(stops = stops))
            }
        }
        val after = repository.activeRoute() ?: return Result.Stale
        polyline.clear()
        polyline.rememberOptimised(result.path)
        cached = Cached(repository, key.copy(route = after), result.path, Result.Done)
        return Result.Done
    }
}
