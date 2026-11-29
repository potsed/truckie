package com.truckie1.routing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/toll_preferences.feature — one OOP toll policy (ATNA-7).
 */
class TollPreferencePolicyTest {

    @Test
    fun modesMapToValhallaUseTolls() {
        assertEquals(0.0, TollPreferencePolicy.useTolls(TollPreference.AVOID_ALL), 0.0)
        assertEquals(0.25, TollPreferencePolicy.useTolls(TollPreference.ALLOW_SOME), 0.0)
        assertEquals(0.5, TollPreferencePolicy.useTolls(TollPreference.ALLOW_ALL), 0.0)
    }

    @Test
    fun avoidAllAddsBoothPenalty() {
        assertTrue(TollPreferencePolicy.tollBoothPenaltySeconds(TollPreference.AVOID_ALL) > 0.0)
        assertEquals(0.0, TollPreferencePolicy.tollBoothPenaltySeconds(TollPreference.ALLOW_SOME), 0.0)
        assertEquals(0.0, TollPreferencePolicy.tollBoothPenaltySeconds(TollPreference.ALLOW_ALL), 0.0)
    }

    @Test
    fun allowSomeMvpExcludesCashOnlyTolls() {
        assertTrue(TollPreferencePolicy.excludeCashOnlyTolls(TollPreference.AVOID_ALL))
        assertTrue(TollPreferencePolicy.excludeCashOnlyTolls(TollPreference.ALLOW_SOME))
        assertFalse(TollPreferencePolicy.excludeCashOnlyTolls(TollPreference.ALLOW_ALL))
    }

    @Test
    fun defaultStoredModeIsAllowSome() {
        assertEquals(TollPreference.ALLOW_SOME, TollPreferencePolicy.DEFAULT_MODE)
    }

    @Test
    fun flagOffPassthroughIsAllowAll() {
        assertEquals(
            TollPreference.ALLOW_ALL,
            TollPreferencePolicy.effectivePreference(
                flagEnabled = false,
                stored = TollPreference.AVOID_ALL,
            ),
        )
    }

    @Test
    fun flagOnUsesStoredMode() {
        assertEquals(
            TollPreference.AVOID_ALL,
            TollPreferencePolicy.effectivePreference(
                flagEnabled = true,
                stored = TollPreference.AVOID_ALL,
            ),
        )
        assertEquals(
            TollPreference.ALLOW_SOME,
            TollPreferencePolicy.effectivePreference(
                flagEnabled = true,
                stored = TollPreference.ALLOW_SOME,
            ),
        )
    }

    @Test
    fun labelsCoverThreeModes() {
        assertEquals("Avoid all", TollPreferencePolicy.label(TollPreference.AVOID_ALL))
        assertEquals("Allow some", TollPreferencePolicy.label(TollPreference.ALLOW_SOME))
        assertEquals("Allow all", TollPreferencePolicy.label(TollPreference.ALLOW_ALL))
        assertEquals(3, TollPreferencePolicy.modes.size)
    }
}
