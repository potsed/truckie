package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.profiles.InMemoryVehicleProfileRepository
import com.truckie1.profiles.Vehicle
import com.truckie1.profiles.VehicleProfileRepository
import com.truckie1.trips.ActiveTourFacade
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.Route
import com.truckie1.trips.RouteDateChoice
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteRepository
import com.truckie1.trips.RouteStop
import com.truckie1.trips.TripRepository
import com.truckie1.trips.TripStop
import java.time.LocalDate

/**
 * One abstraction for vehicles / routes / stops (ATNA-75 + ATNA-86 + ATNA-89).
 *
 * Real and Demo share [Vehicle], [Route], and projected [TripStop] — selecting
 * demo only swaps the backing [AppDataSource], not UI or routing paths.
 *
 * [routes] and [trips] are always the same [ActiveTourFacade] (single SoT).
 * Real mode uses Room-backed [com.truckie1.app.profiles.RoomActiveTour] when
 * `ff_room_route_persist` defaults on. [TripStop] is a projection via
 * [com.truckie1.trips.TripStopProjection].
 *
 * Gherkin: features/demo_mode.feature, features/active_tour.feature,
 * features/room_route_persist.feature
 */
interface AppDataSource {
    val vehicles: VehicleProfileRepository
    val routes: RouteRepository
    val trips: TripRepository
}

/**
 * Real driver stores: Room vehicles + Room-backed (or in-memory test)
 * [ActiveTourFacade] for map-home Route and Plan Trip / Optimise projections.
 */
class RealAppDataSource(
    override val vehicles: VehicleProfileRepository,
    val tour: ActiveTourFacade = ActiveTourSession(),
) : AppDataSource {
    override val routes: RouteRepository get() = tour
    override val trips: TripRepository get() = tour
}

/**
 * Pre-seeded demo dataset. One [ActiveTourSession] seeds Route (+ cargo);
 * TripStop is projected. [ReadOnlyActiveTour] wraps both [routes] and [trips]:
 * structural writes blocked; Optimise may reorder the same stop ids.
 * Demo never writes Room — isolation from the real persisted tour.
 */
object DemoAppDataSource {
    fun create(today: LocalDate = LocalDate.now()): AppDataSource {
        val vehicles = InMemoryVehicleProfileRepository()
        vehicles.save(DemoDataset.vehicle)
        vehicles.setActive(DemoDataset.VEHICLE_REGO)

        val tour = ActiveTourSession()
        tour.replaceActive(DemoDataset.buildRoute(today = today))
        val readOnlyTour = ReadOnlyActiveTour(tour)

        return object : AppDataSource {
            override val vehicles: VehicleProfileRepository =
                ReadOnlyVehicleProfileRepository(vehicles)
            override val routes: RouteRepository = readOnlyTour
            override val trips: TripRepository = readOnlyTour
        }
    }
}

/**
 * Selects Real vs Demo [AppDataSource] from `ff_demo_mode`.
 * Isolation is store swap only — no backup/restore or alternate seed paths.
 */
class DualModeAppDataSource(
    private val real: AppDataSource,
    private val demo: AppDataSource,
    private val flags: FeatureFlags,
) : AppDataSource {
    private fun active(): AppDataSource =
        if (DemoModeCatalog.isEnabled(flags)) demo else real

    override val vehicles: VehicleProfileRepository
        get() = active().vehicles

    override val routes: RouteRepository
        get() = active().routes

    override val trips: TripRepository
        get() = active().trips

    /** Exposed for tests / wiring that need the underlying real store. */
    val realSource: AppDataSource get() = real

    /** Exposed for tests that assert the demo seed without flipping the flag. */
    val demoSource: AppDataSource get() = demo
}

/** No-op write wrapper — demo dataset stays immutable. */
class ReadOnlyVehicleProfileRepository(
    private val inner: VehicleProfileRepository,
) : VehicleProfileRepository {
    override fun save(vehicle: Vehicle) {
        // Demo mode is read-only.
    }

    override fun findByRego(rego: String): Vehicle? = inner.findByRego(rego)

    override fun all(): List<Vehicle> = inner.all()

    override var activeRego: String?
        get() = inner.activeRego
        set(@Suppress("UNUSED_PARAMETER") value) {
            // Demo mode is read-only.
        }

    override fun setActive(rego: String): Boolean = false
}

/**
 * Demo active-tour facade: implements [ActiveTourFacade] so
 * [AppDataSource.routes] === [AppDataSource.trips].
 *
 * Structural writes (add/remove/clear/replace route, free-form stop edits) stay
 * blocked. Optimise may **reorder** the seeded stop set (same ids) and record
 * [lastOptimizeMode] so map pins renumber to visit order (ATNA-126) — same app
 * function as real mode; demo only differs by dataset.
 */
class ReadOnlyActiveTour(
    private val inner: ActiveTourSession,
) : ActiveTourFacade {
    override fun activeRoute(): Route? = inner.activeRoute()

    override fun listRoutes(): List<Route> = inner.listRoutes()

    override fun routeById(id: String): Route? = inner.routeById(id)

    override fun countRoutesOnDate(epochDay: Long): Int = inner.countRoutesOnDate(epochDay)

    override fun createRoute(
        name: String?,
        dateChoice: RouteDateChoice,
        today: LocalDate,
        customDate: LocalDate?,
        start: RouteEndpoint?,
        end: RouteEndpoint?,
        vehicleRego: String?,
    ): Route {
        return inner.activeRoute()
            ?: error("Demo route repository has no active route")
    }

    override fun addStop(stop: RouteStop) {
        // Demo mode: structural writes blocked.
    }

    override fun removeStop(id: String) {
        // Demo mode: structural writes blocked.
    }

    override fun updateStop(stop: RouteStop) {
        // Demo mode: structural writes blocked.
    }

    override fun clear() {
        // Demo mode: structural writes blocked.
    }

    override fun replaceActive(route: Route?) {
        // Demo mode: structural writes blocked.
    }

    override fun openRoute(id: String): Boolean = inner.openRoute(id)

    override fun cancelRoute(id: String): Boolean = false

    override fun deleteRoute(id: String): Boolean = false

    override var lastOptimizeMode: OptimizeMode?
        get() = inner.lastOptimizeMode
        set(value) {
            // Optimise records mode — allowed; same function as real mode.
            inner.lastOptimizeMode = value
        }

    override fun stops(): List<TripStop> = inner.stops()

    override fun addStop(stop: TripStop) {
        // Demo mode: structural writes blocked.
    }

    override fun moveStop(fromIndex: Int, toIndex: Int) {
        // Demo mode: structural writes blocked.
    }

    override fun replaceStops(newStops: List<TripStop>) {
        // Optimise reorder only: same stop ids, any visit order (ATNA-126).
        val currentIds = inner.stops().map { it.id }.toSet()
        val nextIds = newStops.map { it.id }.toSet()
        if (newStops.isEmpty() || nextIds != currentIds || newStops.size != currentIds.size) {
            return
        }
        inner.replaceStops(newStops)
    }

    override fun updateStop(stop: TripStop) {
        // Demo mode: structural writes blocked.
    }
}
