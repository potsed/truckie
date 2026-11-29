package com.truckie1.app.routing

import com.truckie1.app.settings.InMemoryTollPreferenceStore
import com.truckie1.app.ui.TollsCatalog
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollPreferencePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Gherkin: features/toll_preferences.feature — TruckieApp effective mode wiring
 * (ATNA-7). Mirrors [com.truckie1.app.TruckieApp.effectiveTollPreference].
 */
class TollPreferenceRoutingWireTest {

    @Test
    fun flagOnUsesStoredAvoidAll() {
        val flags = LocalFeatureFlags()
        TollsCatalog.setEnabled(flags, true)
        val store = InMemoryTollPreferenceStore()
        store.setMode(TollPreference.AVOID_ALL)

        assertEquals(
            TollPreference.AVOID_ALL,
            TollPreferencePolicy.effectivePreference(
                flagEnabled = TollsCatalog.isEnabled(flags),
                stored = store.mode(),
            ),
        )
    }

    @Test
    fun flagOffForcesAllowAllPassthrough() {
        val flags = LocalFeatureFlags()
        TollsCatalog.setEnabled(flags, false)
        val store = InMemoryTollPreferenceStore()
        store.setMode(TollPreference.AVOID_ALL)

        assertEquals(
            TollPreference.ALLOW_ALL,
            TollPreferencePolicy.effectivePreference(
                flagEnabled = TollsCatalog.isEnabled(flags),
                stored = store.mode(),
            ),
        )
    }

    @Test
    fun unsetStoreDefaultsToAllowSomeWhenFlagOn() {
        val flags = LocalFeatureFlags()
        TollsCatalog.setEnabled(flags, true)
        val store = InMemoryTollPreferenceStore()

        assertEquals(
            TollPreference.ALLOW_SOME,
            TollPreferencePolicy.effectivePreference(
                flagEnabled = TollsCatalog.isEnabled(flags),
                stored = store.mode(),
            ),
        )
    }
}
