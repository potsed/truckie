package com.truckie1.routing

import com.truckie1.trips.OptimizeMode

/**
 * Builds Valhalla `costing_options.truck` JSON from vehicle Custom Model /
 * [TruckRoutingPreferences] (ATNA-113 / ATNA-7).
 *
 * Toll fields come from [TollPreferencePolicy] — one OOP mapping for Navigate
 * and Optimise (`/route` and `/optimized_route`).
 */
object ValhallaTruckCosting {

    const val COSTING: String = "truck"

    fun optionsJson(model: TruckRoutingModel): String {
        val prefs = model.preferences
        val tollMode = prefs.tollPreference
        val useTolls = TollPreferencePolicy.useTolls(tollMode)
        val boothPenalty = TollPreferencePolicy.tollBoothPenaltySeconds(tollMode)
        val excludeCashOnly = TollPreferencePolicy.excludeCashOnlyTolls(tollMode)
        val lowClassFactor = when {
            prefs.preferNonResidentialThroughRoutes && prefs.minimiseResidentialPenetration -> 2.5
            prefs.preferNonResidentialThroughRoutes -> 1.5
            else -> 1.0
        }
        val useDistance = when (prefs.optimizeMode) {
            OptimizeMode.CHEAPEST -> 0.6
            else -> 0.0
        }
        val boothPenaltyJson = if (boothPenalty > 0.0) {
            """,
          "toll_booth_penalty": $boothPenalty"""
        } else {
            ""
        }
        return """
        {
          "height": ${model.requiredClearanceHeightM},
          "width": ${model.vehicleWidthM},
          "length": ${model.vehicleLengthM},
          "weight": ${model.requiredMassT},
          "use_tolls": $useTolls,
          "exclude_cash_only_tolls": $excludeCashOnly$boothPenaltyJson,
          "low_class_factor": $lowClassFactor,
          "use_distance": $useDistance
        }
        """.trimIndent()
    }
}
