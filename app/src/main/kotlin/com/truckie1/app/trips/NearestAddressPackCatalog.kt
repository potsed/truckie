package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Download covering / nearby G-NAF state packs only (ATNA-176).
 *
 * When enabled, cold start downloads packs that cover the driver's location
 * plus any neighbour within [BORDER_BUFFER_KM] (250 km — typical day travel
 * is 250–500 km). Other states stay available from Settings. Flag off keeps
 * the previous all-AU nearest-first import.
 *
 * Gherkin: features/nearest_address_pack_only.feature
 */
object NearestAddressPackCatalog {
    const val FLAG_KEY: String = FlagKeys.NEAREST_ADDRESS_PACK_ONLY
    const val DEFAULT_ENABLED: Boolean = true

    /**
     * Include a neighbouring state pack when the driver's fix is within this
     * many kilometres of that state's coverage. 250 km matches a typical
     * Truckie day (250–500 km) so border drivers get both packs.
     */
    const val BORDER_BUFFER_KM: Double = 250.0

    /** Brisbane CBD — used when last-known location is unavailable. */
    val DEFAULT_LOCATION: GeoPoint = GeoPoint(-27.4698, 153.0251)

    const val SETTINGS_SECTION_TITLE: String = "Address packs"
    const val DOWNLOAD_LABEL: String = "Download"
    const val INSTALLED_LABEL: String = "Installed"
    const val MISSING_PACK_PROMPT_TITLE: String = "Download address pack"
    const val MISSING_PACK_PROMPT_ACTION: String = "Download"

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    /** Prompt / Settings section only when owned pack + this flag are on. */
    fun shouldOfferOnDemandPacks(flags: FeatureFlags): Boolean =
        OwnedAddressPack.isEnabled(flags) && isEnabled(flags)
}
