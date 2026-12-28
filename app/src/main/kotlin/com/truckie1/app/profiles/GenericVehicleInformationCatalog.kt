package com.truckie1.app.profiles

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Manufacturer-independent vehicle information.
 * Gherkin: features/generic_vehicle_information.feature
 */
object GenericVehicleInformationCatalog {
    const val DEFAULT_ENABLED: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.GENERIC_VEHICLE_INFORMATION)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FlagKeys.GENERIC_VEHICLE_INFORMATION, DEFAULT_ENABLED)
    }
}
