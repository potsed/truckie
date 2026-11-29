package com.truckie1.app.routing

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.LiveValhallaPathRouter
import com.truckie1.routing.OptimizedTourRouter
import com.truckie1.routing.PathRouter

/**
 * Valhalla native `/optimized_route` for Optimise (`ff_valhalla_optimized`, ATNA-124).
 *
 * When on with live Valhalla, [MultiStopTourComposer][com.truckie1.routing.MultiStopTourComposer]
 * prefers one optimized call over geographicTourOrder + N× `/route`.
 *
 * Gherkin: features/valhalla_optimized_route.feature
 * Docs: docs/valhalla-live.md
 */
object ValhallaOptimizedCatalog {
    const val FLAG_KEY: String = FlagKeys.VALHALLA_OPTIMIZED

    /** Production default off until dogfood confirms FOSSGIS / OCI behaviour. */
    const val DEFAULT_ENABLED: Boolean = false

    /** Debug dogfood prefers native optimized Optimise. */
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.VALHALLA_OPTIMIZED)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.VALHALLA_OPTIMIZED, enabled)
    }

    /**
     * Live Optimise client when flag + live PathRouter is [LiveValhallaPathRouter].
     * Stub PathRouter → null (PathRouter tour fallback).
     */
    fun optimizedTourRouter(
        flags: FeatureFlags,
        pathRouter: PathRouter,
    ): OptimizedTourRouter? {
        if (!isEnabled(flags)) return null
        return pathRouter as? LiveValhallaPathRouter
    }
}
