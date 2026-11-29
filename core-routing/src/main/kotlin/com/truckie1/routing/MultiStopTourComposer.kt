package com.truckie1.routing

import com.truckie1.profiles.Vehicle
import com.truckie1.trips.ClearanceCalculator
import com.truckie1.trips.OnBoardMass
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.TourOptimizeGoals
import com.truckie1.trips.TripStop

/**
 * Multi-stop tour optimiser (ATNA-68 / ATNA-82 / ATNA-102 / ATNA-120 / ATNA-124).
 *
 * **Preferred path** when [valhallaOptimized] and [optimizedTourRouter] are set:
 * one Valhalla `/optimized_route` call (road-network stop order + shape) with
 * the same uncleared under-bridge `exclude_polygons` as Navigate (ATNA-125).
 * Falls back to PathRouter permutation tours when native optimized is off,
 * unavailable, blocked, GVM-unsafe after reorder, or still under-passes a
 * low bridge.
 *
 * Origin (first stop) stays fixed. With [geographicTourOrder]
 * (`ff_geographic_tour_order`), destination (last stop) is also fixed and only
 * intermediate stops permute on the PathRouter fallback. Without the flag,
 * remaining stops including a synthetic end may permute (legacy).
 *
 * Under-passage conflicts trigger [PathBlockDetour] when [pathBlockDetourEnabled]
 * — never erase a drawable tour line. Over-deck OK.
 *
 * Selection uses [TourOptimizeGoals] checkboxes (Fastest + Cost Effective, both
 * on by default = AND) — not single-axis radio.
 */
class MultiStopTourComposer(
    private val pathRouter: PathRouter,
    private val bridges: List<RoutingBridgeConstraint> = emptyList(),
    private val bridgePassageEnabled: Boolean = false,
    /**
     * Prefer PathRouter alternates around geographic blocks (ATNA-102). Defaults
     * on; production select-user uses live Valhalla truck costing via the same PathRouter.
     */
    private val pathBlockDetourEnabled: Boolean = true,
    private val tollPreference: TollPreference = TollPreference.ALLOW_ALL,
    private val preferences: TruckRoutingPreferences = TruckRoutingPreferences.DEFAULT,
    /**
     * When true (`ff_geographic_tour_order`), anchor start **and** end; permute
     * only middle stops for a geographic tour (ATNA-120).
     */
    private val geographicTourOrder: Boolean = false,
    /**
     * When true (`ff_valhalla_optimized`), prefer native Valhalla
     * `/optimized_route` via [optimizedTourRouter] (ATNA-124).
     */
    private val valhallaOptimized: Boolean = false,
    /**
     * Live Valhalla optimized client. Usually the same [LiveValhallaPathRouter]
     * instance as [pathRouter]. Null → PathRouter tour only.
     */
    private val optimizedTourRouter: OptimizedTourRouter? = null,
) {
    suspend fun optimize(
        stops: List<TripStop>,
        vehicle: Vehicle,
        bufferM: Double,
        mode: OptimizeMode,
    ): OptimizeResult = optimize(
        stops = stops,
        vehicle = vehicle,
        bufferM = bufferM,
        goals = TourOptimizeGoals.fromLegacyMode(mode),
        legacyMode = mode,
    )

    suspend fun optimize(
        stops: List<TripStop>,
        vehicle: Vehicle,
        bufferM: Double,
        goals: TourOptimizeGoals = TourOptimizeGoals.DEFAULT,
        legacyMode: OptimizeMode = goals.asLegacyMode() ?: OptimizeMode.FASTEST,
    ): OptimizeResult {
        if (stops.isEmpty()) {
            return OptimizeResult.Blocked(reason = "Add at least one stop before optimizing")
        }
        if (stops.any { it.latitude == null || it.longitude == null }) {
            return OptimizeResult.Blocked(
                reason = "All stops need verified coordinates before PathRouter optimisation",
            )
        }

        tryNativeOptimized(stops, vehicle, bufferM, legacyMode)?.let { return it }

        var best: OptimizeResult.Ok? = null
        val blockers = mutableListOf<String>()

        for (ordered in candidateOrders(stops)) {
            if (OnBoardMass.exceedsGvm(tareT = vehicle.tareT, gvmT = vehicle.gvmT, stops = ordered)) {
                val peak = OnBoardMass.peakOperatingMassT(vehicle.tareT, ordered)
                blockers += "On-board mass ${"%.2f".format(peak)} t exceeds GVM ${vehicle.gvmT} t"
                continue
            }

            val requiredClearance = ClearanceCalculator.maxEffectiveHeightAlongTripM(
                vehicleHeightM = vehicle.heightM,
                stops = ordered,
                bufferM = bufferM,
            )
            val requiredMass = OnBoardMass.peakOperatingMassT(vehicle.tareT, ordered)
            val modelPrefs = preferences.copy(
                tollPreference = tollPreference,
                optimizeMode = legacyMode,
            )
            val model = TruckRoutingModel.from(
                vehicle = vehicle,
                requiredClearanceHeightM = requiredClearance,
                requiredMassT = requiredMass,
                tollPreference = tollPreference,
                preferences = modelPrefs,
            )

            when (val composed = composeTour(ordered, model, vehicle.heightM, bufferM)) {
                is TourCompose.Blocked -> blockers += composed.reason
                is TourCompose.Ok -> {
                    val candidate = OptimizeResult.Ok(
                        orderedStops = ordered,
                        route = composed.route,
                        mode = legacyMode,
                        customModel = model,
                        path = composed.path,
                    )
                    best = TourPathSelector.pickBetter(
                        current = best,
                        next = candidate,
                        candidateOf = { it.route },
                        goals = goals,
                    )
                }
            }
        }

        return best ?: OptimizeResult.Blocked(
            reason = blockers.firstOrNull()
                ?: "No safe PathRouter tour for the active vehicle",
        )
    }

    /**
     * Compose PathRouter legs in the **given** stop order (no permutation).
     * Same Custom Model + under-passage hard-block as [optimize].
     */
    suspend fun composeOrdered(
        stops: List<TripStop>,
        vehicle: Vehicle,
        bufferM: Double,
        mode: OptimizeMode = OptimizeMode.FASTEST,
        goals: TourOptimizeGoals = TourOptimizeGoals.DEFAULT,
    ): OptimizeResult {
        if (stops.isEmpty()) {
            return OptimizeResult.Blocked(reason = "Add at least one stop before composing")
        }
        if (stops.any { it.latitude == null || it.longitude == null }) {
            return OptimizeResult.Blocked(
                reason = "All stops need verified coordinates before PathRouter composition",
            )
        }
        if (OnBoardMass.exceedsGvm(tareT = vehicle.tareT, gvmT = vehicle.gvmT, stops = stops)) {
            val peak = OnBoardMass.peakOperatingMassT(vehicle.tareT, stops)
            return OptimizeResult.Blocked(
                reason = "On-board mass ${"%.2f".format(peak)} t exceeds GVM ${vehicle.gvmT} t",
            )
        }
        val requiredClearance = ClearanceCalculator.maxEffectiveHeightAlongTripM(
            vehicleHeightM = vehicle.heightM,
            stops = stops,
            bufferM = bufferM,
        )
        val requiredMass = OnBoardMass.peakOperatingMassT(vehicle.tareT, stops)
        val legacyMode = goals.asLegacyMode() ?: mode
        val modelPrefs = preferences.copy(
            tollPreference = tollPreference,
            optimizeMode = legacyMode,
        )
        val model = TruckRoutingModel.from(
            vehicle = vehicle,
            requiredClearanceHeightM = requiredClearance,
            requiredMassT = requiredMass,
            tollPreference = tollPreference,
            preferences = modelPrefs,
        )
        return when (val composed = composeTour(stops, model, vehicle.heightM, bufferM)) {
            is TourCompose.Blocked -> OptimizeResult.Blocked(composed.reason)
            is TourCompose.Ok -> OptimizeResult.Ok(
                orderedStops = stops,
                route = composed.route,
                mode = legacyMode,
                customModel = model,
                path = composed.path,
            )
        }
    }

    private suspend fun composeTour(
        ordered: List<TripStop>,
        model: TruckRoutingModel,
        vehicleHeightM: Double,
        bufferM: Double,
    ): TourCompose {
        val allowed = stopPoints(ordered)
        if (ordered.size == 1) {
            val stop = ordered.first()
            val endpoint = stop.asEndpoint()
            return when (
                val leg = resolveLeg(
                    start = endpoint,
                    end = endpoint,
                    model = model,
                    vehicleHeightM = vehicleHeightM,
                    bufferM = bufferM,
                    allowedNearPoints = allowed,
                )
            ) {
                is PathResult.Blocked -> TourCompose.Blocked(leg.reason)
                is PathResult.Ok -> TourCompose.Ok(
                    route = RouteCandidate(
                        id = leg.path.id,
                        durationSeconds = leg.path.durationSeconds,
                        costCents = estimateCostCents(leg.path.durationSeconds),
                        maxHeightM = 50.0,
                        maxWeightT = 50.0,
                    ),
                    path = leg.path,
                )
            }
        }

        val allPoints = mutableListOf<LatLngPoint>()
        var totalDuration = 0L
        var lastSource = RoutePath.SOURCE_STUB
        var lastSnippet: String? = null
        var lastPrefs = model.preferences

        for (i in 0 until ordered.lastIndex) {
            val from = ordered[i].asEndpoint()
            val to = ordered[i + 1].asEndpoint()
            when (
                val leg = resolveLeg(
                    start = from,
                    end = to,
                    model = model,
                    vehicleHeightM = vehicleHeightM,
                    bufferM = bufferM,
                    allowedNearPoints = allowed,
                )
            ) {
                is PathResult.Blocked -> return TourCompose.Blocked(leg.reason)
                is PathResult.Ok -> {
                    if (allPoints.isEmpty()) {
                        allPoints += leg.path.points
                    } else {
                        allPoints += leg.path.points.drop(1)
                    }
                    totalDuration += leg.path.durationSeconds
                    lastSource = leg.path.source
                    lastSnippet = leg.path.customModelSnippet
                    lastPrefs = leg.path.preferences
                }
            }
        }

        val path = RoutePath(
            id = "tour-${ordered.joinToString("-") { it.id }}",
            points = allPoints,
            durationSeconds = totalDuration.coerceAtLeast(1L),
            source = lastSource,
            preferences = lastPrefs,
            customModelSnippet = lastSnippet ?: model.toRequestSnippet(),
        )
        return TourCompose.Ok(
            route = RouteCandidate(
                id = path.id,
                durationSeconds = path.durationSeconds,
                // Stub cost: duration-proportional until live toll costs (ff_tolls).
                costCents = estimateCostCents(path.durationSeconds),
                maxHeightM = 50.0,
                maxWeightT = 50.0,
            ),
            path = path,
        )
    }

    private suspend fun resolveLeg(
        start: com.truckie1.trips.RouteEndpoint,
        end: com.truckie1.trips.RouteEndpoint,
        model: TruckRoutingModel,
        vehicleHeightM: Double,
        bufferM: Double,
        allowedNearPoints: List<LatLngPoint>,
    ): PathResult {
        if (!pathBlockDetourEnabled) {
            return pathRouter.path(
                start = start,
                end = end,
                preferences = model.preferences,
                customModel = model,
            )
        }
        return PathBlockDetour.resolveLeg(
            pathRouter = pathRouter,
            start = start,
            end = end,
            preferences = model.preferences,
            customModel = model,
            bridges = bridges,
            vehicleHeightM = vehicleHeightM,
            bufferM = bufferM,
            allowedNearPoints = allowedNearPoints,
            bridgePassageEnabled = bridgePassageEnabled,
        )
    }

    /**
     * One Valhalla `/optimized_route` when flag + live client + enough stops.
     * Returns null to fall back to PathRouter permutation tours.
     *
     * Bridge-safe (ATNA-125): uncleared under-passage pack bridges (height +
     * system buffer) go out as Valhalla `exclude_polygons` — same policy as
     * Navigate / PathBlockDetour. Over-deck never excluded. If the returned
     * shape still under-passes an uncleared bridge, or GVM is unsafe after
     * reorder, fall back to the PathRouter tour.
     */
    private suspend fun tryNativeOptimized(
        stops: List<TripStop>,
        vehicle: Vehicle,
        bufferM: Double,
        legacyMode: OptimizeMode,
    ): OptimizeResult? {
        val native = optimizedTourRouter ?: return null
        if (!valhallaOptimized) return null
        if (stops.size < OptimizedTourRouter.MIN_LOCATIONS) return null

        // Peak clearance/mass for costing dims use the input tour; visit-order
        // GVM is rechecked after Valhalla reorders (PathRouter fallback if unsafe).
        val requiredClearance = ClearanceCalculator.maxEffectiveHeightAlongTripM(
            vehicleHeightM = vehicle.heightM,
            stops = stops,
            bufferM = bufferM,
        )
        val requiredMass = OnBoardMass.peakOperatingMassT(vehicle.tareT, stops)
        val modelPrefs = preferences.copy(
            tollPreference = tollPreference,
            optimizeMode = legacyMode,
        )
        val model = TruckRoutingModel.from(
            vehicle = vehicle,
            requiredClearanceHeightM = requiredClearance,
            requiredMassT = requiredMass,
            tollPreference = tollPreference,
            preferences = modelPrefs,
        )
        val locations = stops.map { it.asEndpoint() }
        val avoid = if (bridgePassageEnabled) {
            BridgePassageConstraint.unclearedUnderBridges(
                bridges = bridges,
                vehicleHeightM = vehicle.heightM,
                bufferM = bufferM,
            )
        } else {
            emptyList()
        }
        return when (
            val optimized = native.optimizedTour(
                locations = locations,
                preferences = modelPrefs,
                customModel = model,
                avoidUnderBridges = avoid,
            )
        ) {
            is OptimizedTourResult.Blocked -> null
            is OptimizedTourResult.Ok -> {
                val ordered = optimized.orderedOriginalIndices.map { stops[it] }
                if (OnBoardMass.exceedsGvm(
                        tareT = vehicle.tareT,
                        gvmT = vehicle.gvmT,
                        stops = ordered,
                    )
                ) {
                    return null
                }
                if (bridgePassageEnabled &&
                    BridgePassageConstraint.pathConflictsWithUnderBridges(
                        points = optimized.path.points,
                        bridges = bridges,
                        vehicleHeightM = vehicle.heightM,
                        bufferM = bufferM,
                        allowedNearPoints = stopPoints(ordered),
                    )
                ) {
                    // Native tour still under-passed an uncleared bridge —
                    // PathRouter + PathBlockDetour owns the safe alternate.
                    return null
                }
                OptimizeResult.Ok(
                    orderedStops = ordered,
                    route = RouteCandidate(
                        id = optimized.path.id,
                        durationSeconds = optimized.path.durationSeconds,
                        costCents = estimateCostCents(optimized.path.durationSeconds),
                        maxHeightM = 50.0,
                        maxWeightT = 50.0,
                    ),
                    mode = legacyMode,
                    customModel = model,
                    path = optimized.path,
                )
            }
        }
    }

    private fun estimateCostCents(durationSeconds: Long): Long =
        (durationSeconds / 10L).coerceAtLeast(1L)

    /** Intentional stop coords — delivery near a structure is not through under-passage. */
    private fun stopPoints(ordered: List<TripStop>): List<LatLngPoint> =
        ordered.mapNotNull { stop ->
            val lat = stop.latitude ?: return@mapNotNull null
            val lng = stop.longitude ?: return@mapNotNull null
            LatLngPoint(lat, lng)
        }

    private fun candidateOrders(stops: List<TripStop>): List<List<TripStop>> =
        TourCandidateOrders.candidates(
            stops = stops,
            anchorDestination = geographicTourOrder,
        )

    private fun TripStop.asEndpoint(): RouteEndpoint = RouteEndpoint(
        addressLabel = addressLabel,
        latitude = requireNotNull(latitude),
        longitude = requireNotNull(longitude),
    )

    private sealed class TourCompose {
        data class Ok(val route: RouteCandidate, val path: RoutePath) : TourCompose()
        data class Blocked(val reason: String) : TourCompose()
    }
}
