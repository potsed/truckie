package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Stop CRUD UX (`ff_stop_crud`, ATNA-130): add / list / view / edit / delete
 * stops on the active route (map-home sheet + Plan Trip).
 *
 * Address entry uses the existing G-NAF / verified autocomplete path
 * ([com.truckie1.app.trips.VerifiedAddressCatalog]) — no free-text-only writes
 * when autocomplete is on. Demo mode stays read-only for structural CRUD
 * (Optimise same-id reorder still allowed via [ReadOnlyActiveTour]).
 *
 * Defaults **off** in production; **on** in debug dogfood.
 *
 * Gherkin: features/stop_crud.feature
 */
object StopCrudCatalog {
    const val FLAG_KEY: String = FlagKeys.STOP_CRUD

    /** Production default for new UX. */
    const val DEFAULT_ENABLED: Boolean = false

    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.STOP_CRUD)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.STOP_CRUD, enabled)
    }

    /** Map-home stop list shows view / delete affordances. */
    fun showsListActions(flags: FeatureFlags): Boolean = isEnabled(flags)

    /** Plan Trip / map-home can open view + edit destinations. */
    fun allowsViewAndEdit(flags: FeatureFlags): Boolean = isEnabled(flags)

    /** Structural mutations (add / edit / delete) — demo blocks via ReadOnlyActiveTour. */
    fun allowsStructuralWrites(flags: FeatureFlags): Boolean =
        isEnabled(flags) && !DemoModeCatalog.isEnabled(flags)
}
