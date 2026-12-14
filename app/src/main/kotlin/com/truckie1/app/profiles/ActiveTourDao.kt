package com.truckie1.app.profiles

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.Route

/**
 * Suspend Room DAO for saved routes + active tour meta (ATNA-89 / ATNA-161).
 * Never call from the main thread without hopping to IO.
 */
@Dao
interface ActiveTourDao {
    @Query("SELECT * FROM active_tour_meta WHERE id = 1 LIMIT 1")
    suspend fun meta(): ActiveTourMetaEntity?

    @Query("SELECT * FROM routes ORDER BY dateEpochDay DESC, name ASC")
    suspend fun allRoutes(): List<RouteEntity>

    @Query("SELECT * FROM routes WHERE id = :id LIMIT 1")
    suspend fun routeById(id: String): RouteEntity?

    @Query("SELECT * FROM route_stops WHERE routeId = :routeId ORDER BY stopOrder ASC")
    suspend fun stopsForRoute(routeId: String): List<RouteStopEntity>

    @Query("SELECT * FROM route_cargo WHERE stopId IN (:stopIds) ORDER BY cargoOrder ASC")
    suspend fun cargoForStops(stopIds: List<String>): List<RouteCargoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoute(route: RouteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStops(stops: List<RouteStopEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCargo(cargo: List<RouteCargoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: ActiveTourMetaEntity)

    @Query("DELETE FROM route_cargo WHERE stopId IN (SELECT id FROM route_stops WHERE routeId = :routeId)")
    suspend fun deleteCargoForRoute(routeId: String)

    @Query("DELETE FROM route_stops WHERE routeId = :routeId")
    suspend fun deleteStopsForRoute(routeId: String)

    @Query("DELETE FROM routes WHERE id = :routeId")
    suspend fun deleteRoute(routeId: String)

    @Query("DELETE FROM route_cargo")
    suspend fun deleteAllCargo()

    @Query("DELETE FROM route_stops")
    suspend fun deleteAllStops()

    @Query("DELETE FROM routes")
    suspend fun deleteAllRoutes()

    @Transaction
    suspend fun loadRoute(routeId: String): Route? {
        val routeEntity = routeById(routeId) ?: return null
        val stops = stopsForRoute(routeId)
        val cargo = if (stops.isEmpty()) {
            emptyList()
        } else {
            cargoForStops(stops.map { it.id })
        }
        return RouteEntityMapper.toDomainRoute(
            entity = routeEntity,
            stopEntities = stops,
            cargoByStopId = cargo.groupBy { it.stopId },
        )
    }

    @Transaction
    suspend fun loadAllRoutes(): List<Route> =
        allRoutes().mapNotNull { entity -> loadRoute(entity.id) }

    @Transaction
    suspend fun loadActiveTour(): ActiveTourSnapshot {
        val meta = meta() ?: return ActiveTourSnapshot(route = null, lastOptimizeMode = null, routes = emptyList())
        val mode = RouteEntityMapper.optimizeModeOrNull(meta.lastOptimizeMode)
        val routes = loadAllRoutes()
        val active = meta.activeRouteId?.let { id -> routes.firstOrNull { it.id == id } }
        return ActiveTourSnapshot(
            route = active,
            lastOptimizeMode = mode,
            routes = routes,
        )
    }

    @Transaction
    suspend fun upsertFullRoute(route: Route) {
        deleteCargoForRoute(route.id)
        deleteStopsForRoute(route.id)
        upsertRoute(RouteEntityMapper.toRouteEntity(route))
        val stopEntities = RouteEntityMapper.toStopEntities(route.id, route.stops)
        if (stopEntities.isNotEmpty()) {
            upsertStops(stopEntities)
        }
        val cargoEntities = RouteEntityMapper.toCargoEntities(route.stops)
        if (cargoEntities.isNotEmpty()) {
            upsertCargo(cargoEntities)
        }
    }

    @Transaction
    suspend fun persistLibrary(
        routes: List<Route>,
        activeRouteId: String?,
        lastOptimizeMode: OptimizeMode?,
    ) {
        val keepIds = routes.map { it.id }.toSet()
        val existing = allRoutes().map { it.id }
        existing.filterNot { it in keepIds }.forEach { deleteRouteCascade(it) }
        routes.forEach { upsertFullRoute(it) }
        upsertMeta(
            ActiveTourMetaEntity(
                activeRouteId = activeRouteId?.takeIf { it in keepIds },
                lastOptimizeMode = lastOptimizeMode?.name,
            ),
        )
    }

    @Transaction
    suspend fun replaceActiveTour(route: Route?, lastOptimizeMode: OptimizeMode?) {
        // Backward-compatible clear-all path used only when wiping the whole library.
        deleteAllCargo()
        deleteAllStops()
        deleteAllRoutes()
        if (route == null) {
            upsertMeta(
                ActiveTourMetaEntity(
                    activeRouteId = null,
                    lastOptimizeMode = lastOptimizeMode?.name,
                ),
            )
            return
        }
        upsertFullRoute(route)
        upsertMeta(
            ActiveTourMetaEntity(
                activeRouteId = route.id,
                lastOptimizeMode = lastOptimizeMode?.name,
            ),
        )
    }

    private suspend fun deleteRouteCascade(routeId: String) {
        deleteCargoForRoute(routeId)
        deleteStopsForRoute(routeId)
        deleteRoute(routeId)
    }
}

/** Hydrated active tour + saved library from Room. */
data class ActiveTourSnapshot(
    val route: Route?,
    val lastOptimizeMode: OptimizeMode?,
    val routes: List<Route> = emptyList(),
)
