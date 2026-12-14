package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Project Butter — one shared [AddressPackSqliteStore] from [com.truckie1.app.TruckieApp]
 * for WorkManager import and autocomplete UI (no open-per-factory connection churn).
 *
 * Gherkin: features/butter_address_pack_fts.feature
 */
object AddressPackSharedStoreCatalog {
    const val FLAG_KEY: String = FlagKeys.SHARED_ADDRESS_SQLITE
    const val DEFAULT_ENABLED: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
