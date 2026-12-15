package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Persist requested G-NAF state packs (default selection + Settings adds).
 * Gherkin: features/nearest_address_pack_only.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackSelectionStoreTest {

    @Test
    fun seedsDefaultSelectionAndAddsOnDemand() {
        val context = RuntimeEnvironment.getApplication()
        val store = PrefsAddressPackSelectionStore(context)
        store.clear()

        assertTrue(store.requestedStates().isEmpty())

        store.ensureRequested(listOf("QLD"))
        assertEquals(setOf("QLD"), store.requestedStates())

        store.requestState("wa")
        assertEquals(setOf("QLD", "WA"), store.requestedStates())

        // Idempotent.
        store.requestState("QLD")
        assertEquals(setOf("QLD", "WA"), store.requestedStates())

        assertTrue(store.installedStates().isEmpty())
        store.markInstalled("qld")
        assertEquals(setOf("QLD"), store.installedStates())
        store.syncInstalled(listOf("QLD", "NSW"))
        assertEquals(setOf("QLD", "NSW"), store.installedStates())
        assertEquals(setOf("QLD", "WA", "NSW"), store.requestedStates())
    }
}
