package com.truckie1.app.profiles

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Vehicle definition fields. Flag defaults ON.
 * When off, the previous vehicle form remains, including the Mass (t) input.
 * Gherkin: features/vehicle_definition_fields.feature
 */
object VehicleDefinitionCatalog {
    const val FLAG_KEY: String = FlagKeys.VEHICLE_DEFINITION_FIELDS
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
