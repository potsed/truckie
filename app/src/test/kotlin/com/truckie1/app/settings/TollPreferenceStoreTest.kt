package com.truckie1.app.settings

import com.truckie1.routing.TollPreference
import com.truckie1.routing.TollPreferencePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Gherkin: features/toll_preferences.feature — persisted toll mode (ATNA-7).
 */
class TollPreferenceStoreTest {

    @Test
    fun preferenceKeyAndAllowSomeDefault() {
        assertEquals("toll_preference", TollPreferenceStore.KEY)
        assertEquals(TollPreferencePolicy.DEFAULT_MODE.name, TollPreferenceStore.DEFAULT_VALUE)
        val store = InMemoryTollPreferenceStore()
        assertEquals(TollPreference.ALLOW_SOME, store.mode())
    }

    @Test
    fun persistsModeAcrossReads() {
        val store = InMemoryTollPreferenceStore()
        store.setMode(TollPreference.AVOID_ALL)
        assertEquals(TollPreference.AVOID_ALL, store.mode())
        store.setMode(TollPreference.ALLOW_ALL)
        assertEquals(TollPreference.ALLOW_ALL, store.mode())
        store.setMode(TollPreference.ALLOW_SOME)
        assertEquals(TollPreference.ALLOW_SOME, store.mode())
    }

    @Test
    fun unknownStoredValueFallsBackToDefault() {
        val store = InMemoryTollPreferenceStore(initial = "NOT_A_MODE")
        assertEquals(TollPreference.ALLOW_SOME, store.mode())
    }
}
