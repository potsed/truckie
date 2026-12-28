package com.truckie1.app.ui

import com.truckie1.profiles.Vehicle
import com.truckie1.routing.PathResult
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
import com.truckie1.routing.RoutingBridgeConstraint
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TruckRoutingModel
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.trips.ClearanceCalculator
import com.truckie1.trips.RouteEndpoint

/**
 * Resolves Allow some detour kilometres with the selected vehicle and in-app
 * [PathRouter]. Only live Valhalla road-network routes count. Stub, blocked,
 * missing vehicle, or unmatched pack geometry stays Unavailable.
 *
 * Gherkin: features/allow_some_toll_list.feature
 */
object AllowSomeTollDetourResolver {
    suspend fun distanceLabels(
        pack: TollRoadPack,
        vehicle: Vehicle?,
        pathRouter: PathRouter?,
        clearanceBufferM: Double,
    ): Map<String, String> {
        val labels = linkedMapOf<String, String>()
        pack.roads.forEach { road ->
            road.tollPoints.forEach { point ->
                labels[AllowSomeTollDetourPolicy.rowKey(road.id, point.id)] = labelFor(
                    road = road,
                    point = point,
                    vehicle = vehicle,
                    pathRouter = pathRouter,
                    clearanceBufferM = clearanceBufferM,
                )
            }
        }
        return labels
    }

    private suspend fun labelFor(
        road: TollRoad,
        point: TollPoint,
        vehicle: Vehicle?,
        pathRouter: PathRouter?,
        clearanceBufferM: Double,
    ): String {
        val endpoints = AllowSomeTollDetourPolicy.endpoints(road, point)
        if (vehicle == null || pathRouter == null || endpoints == null) {
            return AllowSomeTollListCatalog.UNAVAILABLE
        }
        val candidates = AllowSomeTollDetourPolicy.travelOrders(endpoints).mapNotNull { (start, end) ->
            extraCandidate(
                endpoints = endpoints,
                start = start,
                end = end,
                vehicle = vehicle,
                pathRouter = pathRouter,
                clearanceBufferM = clearanceBufferM,
            )
        }
        val best = candidates.minWithOrNull(
            compareByDescending<DetourCandidate> { it.corridorHits }.thenBy { it.onTollKm },
        ) ?: return AllowSomeTollListCatalog.UNAVAILABLE
        return AllowSomeTollDetourPolicy.formatKm(best.extraKm)
    }

    private suspend fun extraCandidate(
        endpoints: TollDetourEndpoints,
        start: TollPathPoint,
        end: TollPathPoint,
        vehicle: Vehicle,
        pathRouter: PathRouter,
        clearanceBufferM: Double,
    ): DetourCandidate? {
        val onToll = route(
            pathRouter = pathRouter,
            start = start,
            end = end,
            vehicle = vehicle,
            clearanceBufferM = clearanceBufferM,
            tollPreference = TollPreference.ALLOW_ALL,
        ) ?: return null
        val around = aroundRoute(
            endpoints = endpoints,
            pathRouter = pathRouter,
            start = start,
            end = end,
            vehicle = vehicle,
            clearanceBufferM = clearanceBufferM,
        ) ?: return null
        if (!routesMatchPack(endpoints, onToll, around)) return null
        val onTollKm = AllowSomeTollDetourPolicy.routeKm(onToll.points)
        val extra = AllowSomeTollDetourPolicy.extraKm(
            aroundKm = AllowSomeTollDetourPolicy.routeKm(around.points),
            onTollKm = onTollKm,
        )
        if (extra <= 0.0) return null
        return DetourCandidate(
            extraKm = extra,
            onTollKm = onTollKm,
            corridorHits = AllowSomeTollDetourPolicy.corridorHits(onToll.points, endpoints.corridor),
        )
    }

    private data class DetourCandidate(
        val extraKm: Double,
        val onTollKm: Double,
        val corridorHits: Int,
    )

    private suspend fun aroundRoute(
        endpoints: TollDetourEndpoints,
        pathRouter: PathRouter,
        start: TollPathPoint,
        end: TollPathPoint,
        vehicle: Vehicle,
        clearanceBufferM: Double,
    ): RoutePath? {
        val plain = route(
            pathRouter = pathRouter,
            start = start,
            end = end,
            vehicle = vehicle,
            clearanceBufferM = clearanceBufferM,
            tollPreference = TollPreference.AVOID_ALL,
        )
        if (plain != null && aroundLeftToll(endpoints, plain)) return plain
        val exclusions = AllowSomeTollDetourPolicy.corridorExclusions(endpoints)
        if (exclusions.isEmpty()) return plain
        return route(
            pathRouter = pathRouter,
            start = start,
            end = end,
            vehicle = vehicle,
            clearanceBufferM = clearanceBufferM,
            tollPreference = TollPreference.AVOID_ALL,
            avoidUnderBridges = exclusions,
        )
    }

    private fun aroundLeftToll(endpoints: TollDetourEndpoints, around: RoutePath): Boolean {
        if (endpoints.corridor.isEmpty()) return true
        return AllowSomeTollDetourPolicy.leavesCorridor(around.points, endpoints.corridor)
    }

    private fun routesMatchPack(
        endpoints: TollDetourEndpoints,
        onToll: RoutePath,
        around: RoutePath,
    ): Boolean {
        if (!onToll.followsRoadNetwork || !around.followsRoadNetwork) return false
        if (endpoints.corridor.isNotEmpty()) {
            return AllowSomeTollDetourPolicy.travelsCorridor(onToll.points, endpoints.corridor) &&
                AllowSomeTollDetourPolicy.leavesCorridor(around.points, endpoints.corridor)
        }
        return AllowSomeTollDetourPolicy.routesDiffer(onToll.points, around.points)
    }

    private suspend fun route(
        pathRouter: PathRouter,
        start: TollPathPoint,
        end: TollPathPoint,
        vehicle: Vehicle,
        clearanceBufferM: Double,
        tollPreference: TollPreference,
        avoidUnderBridges: List<RoutingBridgeConstraint> = emptyList(),
    ): RoutePath? {
        val preferences = TruckRoutingPreferences.DEFAULT.copy(tollPreference = tollPreference)
        val model = TruckRoutingModel.from(
            vehicle = vehicle,
            requiredClearanceHeightM = ClearanceCalculator.effectiveHeightM(
                vehicleHeightM = vehicle.heightM,
                cargoHeightsM = emptyList(),
                bufferM = clearanceBufferM,
            ),
            requiredMassT = vehicle.routingBaselineT,
            tollPreference = tollPreference,
            preferences = preferences,
        )
        val result = pathRouter.path(
            start = RouteEndpoint("toll-leave", start.latitude, start.longitude),
            end = RouteEndpoint("toll-rejoin", end.latitude, end.longitude),
            preferences = preferences,
            customModel = model,
            avoidUnderBridges = avoidUnderBridges,
        )
        return (result as? PathResult.Ok)?.path
    }
}
