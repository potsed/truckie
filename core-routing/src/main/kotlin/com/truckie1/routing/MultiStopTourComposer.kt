package com.truckie1.routing

import com.truckie1.profiles.Vehicle
import com.truckie1.trips.ClearanceCalculator
import com.truckie1.trips.OnBoardMass
import com.truckie1.trips.OptimizeMode
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.TourOptimizeGoals
import com.truckie1.trips.TripStop

/**
 * Multi-stop tour optimiser (ATNA-68 / ATNA-82 / ATNA-102 / ATNA-120 / ATNA-124 /
 * ATNA-127).
 *
 * **Live Valhalla path** when [valhallaOptimized] and [optimizedTourRouter] are
 * set: **only** one `/optimized_route` (budgeted uncleared under-bridge
 * `exclude_polygons`). Visit order from Valhalla `original_index` is kept even
 * when the returned shape still under-passes — geometry is recomposed via
 * PathRouter + [PathBlockDetour]. No client geographic / N× `/route` dual on
 * the live path (preferences: Valhalla optimize only when live).
 *
 * **Degraded path** when native optimized is off or no live client: PathRouter
 * permutation tours. With [geographicTourOrder] (`ff_geographic_tour_order`),
 * start **and** end stay fixed; only intermediates permute.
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
    /** Effective individual toll choices used by this composer. */
    val disallowedTollRoadIds: Set<String>
        get() = if (tollPreference == TollPreference.ALLOW_SOME) {
            preferences.disallowedTollRoadIds
        } else {
            emptySet()
        }

    fun matchesTollSelection(path: RoutePath): Boolean = ValhallaTollExclusions.activeIds(path.preferences) == disallowedTollRoadIds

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

        if (usesLiveNativeOptimized()) {
            // Live Valhalla Optimise: one /optimized_route only — never dual
            // with geographic PathRouter permutations (ATNA-127).
            return optimizeNativeOnly(stops, vehicle, bufferM, legacyMode)
        }

        var best: OptimizeResult.Ok? = null
        val blockers = mutableListOf<String>()

        for (ordered in candidateOrders(stops)) {
            if (
                OnBoardMass.exceedsGvm(
                    baselineT = vehicle.routingBaselineT,
                    gvmT = vehicle.gvmT,
                    stops = ordered,
                )
            ) {
                val peak = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, ordered)
                blockers += "On-board weight ${"%.3f".format(peak)} t exceeds GVM ${vehicle.gvmT} t"
                continue
            }

            val requiredClearance = ClearanceCalculator.maxEffectiveHeightAlongTripM(
                vehicleHeightM = vehicle.heightM,
                stops = ordered,
                bufferM = bufferM,
            )
            val requiredMass = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, ordered)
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
        if (OnBoardMass.exceedsGvm(baselineT = vehicle.routingBaselineT, gvmT = vehicle.gvmT, stops = stops)) {
            val peak = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, stops)
            return OptimizeResult.Blocked(
                reason = "On-board weight ${"%.3f".format(peak)} t exceeds GVM ${vehicle.gvmT} t",
            )
        }
        val requiredClearance = ClearanceCalculator.maxEffectiveHeightAlongTripM(
            vehicleHeightM = vehicle.heightM,
            stops = stops,
            bufferM = bufferM,
        )
        val requiredMass = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, stops)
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

    private fun usesLiveNativeOptimized(): Boolean = valhallaOptimized && optimizedTourRouter != null

    /**
     * Live Valhalla Optimise only (ATNA-124 / ATNA-125 / ATNA-127).
     *
     * One `/optimized_route` with budgeted uncleared under-bridge avoids. If
     * excludes make the host reject the tour, retry once without excludes.
     * Valhalla visit order is authoritative; unsafe shapes are recomposed with
     * PathRouter + PathBlockDetour in that order — never geographic re-sort.
     */
    private suspend fun optimizeNativeOnly(
        stops: List<TripStop>,
        vehicle: Vehicle,
        bufferM: Double,
        legacyMode: OptimizeMode,
    ): OptimizeResult {
        val native = requireNotNull(optimizedTourRouter)
        if (stops.size < OptimizedTourRouter.MIN_LOCATIONS) {
            return OptimizeResult.Blocked(
                reason = "Valhalla /optimized_route needs at least " +
                    "${OptimizedTourRouter.MIN_LOCATIONS} locations",
            )
        }

        if (OnBoardMass.exceedsGvm(baselineT = vehicle.routingBaselineT, gvmT = vehicle.gvmT, stops = stops)) {
            val peak = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, stops)
            return OptimizeResult.Blocked(
                reason = "On-board weight ${"%.3f".format(peak)} t exceeds GVM ${vehicle.gvmT} t",
            )
        }
        val requiredClearance = ClearanceCalculator.maxEffectiveHeightAlongTripM(
            vehicleHeightM = vehicle.heightM,
            stops = stops,
            bufferM = bufferM,
        )
        val requiredMass = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, stops)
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
        val tourPoints = stopPoints(stops)
        val uncleared = if (bridgePassageEnabled) {
            BridgePassageConstraint.unclearedUnderBridges(
                bridges = bridges,
                vehicleHeightM = vehicle.heightM,
                bufferM = bufferM,
            )
        } else {
            emptyList()
        }
        val avoid = ValhallaExcludePolygons.forTour(
            uncleared = uncleared,
            tourPoints = tourPoints,
        )

        var optimized = native.optimizedTour(
            locations = locations,
            preferences = modelPrefs,
            customModel = model,
            avoidUnderBridges = avoid,
        )
        if (optimized is OptimizedTourResult.Blocked && avoid.isNotEmpty()) {
            // Circumference / unreachable excludes — keep Valhalla order path
            // without polygons; PathBlockDetour still hardens geometry.
            optimized = native.optimizedTour(
                locations = locations,
                preferences = modelPrefs,
                customModel = model,
                avoidUnderBridges = emptyList(),
            )
        }

        return when (val result = optimized) {
            is OptimizedTourResult.Blocked ->
                OptimizeResult.Blocked(result.reason)

            is OptimizedTourResult.Ok -> {
                val ordered = result.orderedOriginalIndices.map { stops[it] }
                if (
                    OnBoardMass.exceedsGvm(
                        baselineT = vehicle.routingBaselineT,
                        gvmT = vehicle.gvmT,
                        stops = ordered,
                    )
                ) {
                    val peak = OnBoardMass.peakOperatingMassT(vehicle.routingBaselineT, ordered)
                    return OptimizeResult.Blocked(
                        reason = "On-board weight ${"%.3f".format(peak)} t exceeds " +
                            "GVM ${vehicle.gvmT} t after Valhalla reorder",
                    )
                }
                val pathUnsafe = bridgePassageEnabled &&
                    BridgePassageConstraint.pathConflictsWithUnderBridges(
                        points = result.path.points,
                        bridges = bridges,
                        vehicleHeightM = vehicle.heightM,
                        bufferM = bufferM,
                        allowedNearPoints = stopPoints(ordered),
                    )
                if (pathUnsafe) {
                    // Keep Valhalla visit order; rebuild drawable geometry.
                    return when (
                        val composed = composeTour(
                            ordered = ordered,
                            model = model,
                            vehicleHeightM = vehicle.heightM,
                            bufferM = bufferM,
                        )
                    ) {
                        is TourCompose.Blocked -> OptimizeResult.Blocked(composed.reason)

                        is TourCompose.Ok -> OptimizeResult.Ok(
                            orderedStops = ordered,
                            route = composed.route,
                            mode = legacyMode,
                            customModel = model,
                            path = composed.path,
                        )
                    }
                }
                OptimizeResult.Ok(
                    orderedStops = ordered,
                    route = RouteCandidate(
                        id = result.path.id,
                        durationSeconds = result.path.durationSeconds,
                        costCents = estimateCostCents(result.path.durationSeconds),
                        maxHeightM = 50.0,
                        maxWeightT = 50.0,
                    ),
                    mode = legacyMode,
                    customModel = model,
                    path = result.path,
                )
            }
        }
    }

    private fun estimateCostCents(durationSeconds: Long): Long = (durationSeconds / 10L).coerceAtLeast(1L)

    /** Intentional stop coords — delivery near a structure is not through under-passage. */
    private fun stopPoints(ordered: List<TripStop>): List<LatLngPoint> = ordered.mapNotNull { stop ->
        val lat = stop.latitude ?: return@mapNotNull null
        val lng = stop.longitude ?: return@mapNotNull null
        LatLngPoint(lat, lng)
    }

    private fun candidateOrders(stops: List<TripStop>): List<List<TripStop>> = TourCandidateOrders.candidates(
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
