package com.truckie1.routing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/toll_preferences.feature — Valhalla truck toll costing (ATNA-7).
 */
class ValhallaTruckCostingTest {

    @Test
    fun optionsIncludeVehicleDimensionsFromModel() {
        val model = TruckRoutingModel.default()
        val json = ValhallaTruckCosting.optionsJson(model)
        assertTrue(json.contains("\"height\": 4.0"))
        assertTrue(json.contains("\"width\": 2.5"))
        assertTrue(json.contains("\"length\": 12.0"))
        assertTrue(json.contains("\"weight\": 12.0"))
        assertTrue(json.contains("use_tolls"))
        assertTrue(json.contains("low_class_factor"))
    }

    @Test
    fun avoidAllUsesZeroUseTollsAndBoothPenalty() {
        val json = ValhallaTruckCosting.optionsJson(
            TruckRoutingModel.default(
                preferences = TruckRoutingPreferences.DEFAULT.copy(
                    tollPreference = TollPreference.AVOID_ALL,
                ),
            ),
        )
        assertTrue(json.contains("\"use_tolls\": 0.0"))
        assertTrue(json.contains("\"toll_booth_penalty\":"))
        assertTrue(json.contains("\"exclude_cash_only_tolls\": true"))
    }

    @Test
    fun allowSomeUsesSoftUseTollsAndExcludesCashOnly() {
        val json = ValhallaTruckCosting.optionsJson(
            TruckRoutingModel.default(
                preferences = TruckRoutingPreferences.DEFAULT.copy(
                    tollPreference = TollPreference.ALLOW_SOME,
                ),
            ),
        )
        assertTrue(json.contains("\"use_tolls\": 0.25"))
        assertTrue(json.contains("\"exclude_cash_only_tolls\": true"))
    }

    @Test
    fun allowAllUsesNeutralUseTollsWithoutCashOnlyExclusion() {
        val json = ValhallaTruckCosting.optionsJson(
            TruckRoutingModel.default(
                preferences = TruckRoutingPreferences.DEFAULT.copy(
                    tollPreference = TollPreference.ALLOW_ALL,
                ),
            ),
        )
        assertTrue(json.contains("\"use_tolls\": 0.5"))
        assertTrue(json.contains("\"exclude_cash_only_tolls\": false"))
        assertFalse(json.contains("\"toll_booth_penalty\": 300"))
    }
}
