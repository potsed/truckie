package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Vehicle electronic toll tag serial (ATNA-132).
 *
 * Optional [com.truckie1.profiles.Vehicle.electronicTollTagSerial]: empty /
 * blank → video-matching rates; non-empty → tagged rates. Flag defaults ON
 * so Vehicles edit can collect the serial. Gherkin:
 * features/vehicle_electronic_toll_tag.feature
 */
object ElectronicTollTagCatalog {
    const val FLAG_KEY: String = FlagKeys.VEHICLE_ELECTRONIC_TOLL_TAG

    /** Production / dogfood default — serial field available. */
    const val DEFAULT_ENABLED: Boolean = true

    /** Debug builds also default on (same as shipped product flags). */
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    /** Domain / Room column name for the optional e-TAG serial. */
    const val SERIAL_FIELD: String = "electronicTollTagSerial"

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.VEHICLE_ELECTRONIC_TOLL_TAG)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.VEHICLE_ELECTRONIC_TOLL_TAG, enabled)
    }

    /** True when a non-blank serial is linked (tagged rates). */
    fun isTagged(serial: String?): Boolean = !serial.isNullOrBlank()
}
