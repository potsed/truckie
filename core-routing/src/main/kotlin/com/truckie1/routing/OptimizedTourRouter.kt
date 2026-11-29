package com.truckie1.routing

import com.truckie1.trips.RouteEndpoint

/**
 * Native multi-stop tour optimiser (ATNA-124).
 *
 * Prefer Valhalla `/optimized_route` over client-side permutation + N× `/route`.
 * Start and end stay fixed; intermediate locations may reorder.
 *
 * @see <a href="https://valhalla.github.io/valhalla/api/optimized/">Valhalla optimized API</a>
 */
interface OptimizedTourRouter {
    /**
     * Compute an optimized tour for [locations] (minimum [MIN_LOCATIONS]).
     * Index 0 and last stay anchored; intermediates may reorder.
     */
    suspend fun optimizedTour(
        locations: List<RouteEndpoint>,
        preferences: TruckRoutingPreferences = TruckRoutingPreferences.DEFAULT,
        customModel: TruckRoutingModel? = null,
        avoidUnderBridges: List<RoutingBridgeConstraint> = emptyList(),
    ): OptimizedTourResult

    companion object {
        /** Valhalla optimized_route requires at least four locations. */
        const val MIN_LOCATIONS: Int = 4

        /**
         * Soft upper bound for dogfood / FOSSGIS fair-use. Self-hosted Valhalla
         * matrix defaults are often ~50; public hosts may rate-limit sooner.
         */
        const val PRACTICAL_MAX_LOCATIONS: Int = 25
    }
}

sealed class OptimizedTourResult {
    /**
     * @param orderedOriginalIndices visit order as indices into the request
     *   locations list (Valhalla `original_index`). First and last match input.
     */
    data class Ok(
        val orderedOriginalIndices: List<Int>,
        val path: RoutePath,
    ) : OptimizedTourResult()

    data class Blocked(val reason: String) : OptimizedTourResult()
}
