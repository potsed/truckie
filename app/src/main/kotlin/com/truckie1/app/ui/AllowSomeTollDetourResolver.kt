package com.truckie1.app.ui

import com.truckie1.profiles.Vehicle
import com.truckie1.routing.PathResult
import com.truckie1.routing.PathRouter
import com.truckie1.routing.RoutePath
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
        val onToll = route(pathRouter, endpoints, vehicle, clearanceBufferM, TollPreference.ALLOW_ALL)
        val around = route(pathRouter, endpoints, vehicle, clearanceBufferM, TollPreference.AVOID_ALL)
        if (onToll == null || around == null) return AllowSomeTollListCatalog.UNAVAILABLE
        if (!routesMatchPack(endpoints, onToll, around)) return AllowSomeTollListCatalog.UNAVAILABLE
        val extra = AllowSomeTollDetourPolicy.extraKm(
            aroundKm = AllowSomeTollDetourPolicy.routeKm(around.points),
            onTollKm = AllowSomeTollDetourPolicy.routeKm(onToll.points),
        )
        if (extra <= 0.0) return AllowSomeTollListCatalog.UNAVAILABLE
        return AllowSomeTollDetourPolicy.formatKm(extra)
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
        endpoints: TollDetourEndpoints,
        vehicle: Vehicle,
        clearanceBufferM: Double,
        tollPreference: TollPreference,
    ): RoutePath? {
        val preferences = TruckRoutingPreferences.DEFAULT.copy(tollPreference = tollPreference)
        val model = TruckRoutingModel.from(
            vehicle = vehicle,
            requiredClearanceHeightM = ClearanceCalculator.effectiveHeightM(
                vehicleHeightM = vehicle.heightM,
                cargoHeightsM = emptyList(),
                bufferM = clearanceBufferM,
            ),
            requiredMassT = vehicle.tareT,
            tollPreference = tollPreference,
            preferences = preferences,
        )
        val result = pathRouter.path(
            start = RouteEndpoint("toll-leave", endpoints.leave.latitude, endpoints.leave.longitude),
            end = RouteEndpoint("toll-rejoin", endpoints.rejoin.latitude, endpoints.rejoin.longitude),
            preferences = preferences,
            customModel = model,
        )
        return (result as? PathResult.Ok)?.path
    }
}
