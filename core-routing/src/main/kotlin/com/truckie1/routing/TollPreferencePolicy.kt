package com.truckie1.routing

/**
 * One OOP toll policy for Settings + Valhalla truck costing (ATNA-7).
 *
 * Modes:
 * - [TollPreference.AVOID_ALL] — `use_tolls` 0 + booth penalty; cash-only excluded
 * - [TollPreference.ALLOW_SOME] — MVP soft prefer fewer tolls (`use_tolls` 0.25)
 *   and exclude cash-only tolls (AU tag/e-toll drivers). Individual disallowed
 *   roads are excluded when `ff_individual_toll_selection` is on.
 * - [TollPreference.ALLOW_ALL] — neutral `use_tolls` 0.5; cash-only allowed
 *
 * When `ff_tolls` is off, [effectivePreference] returns [TollPreference.ALLOW_ALL]
 * (passthrough) regardless of the stored mode.
 *
 * Gherkin: features/toll_preferences.feature
 */
object TollPreferencePolicy {

    /** Fresh-install / unset Settings default when the flag is on. */
    val DEFAULT_MODE: TollPreference = TollPreference.ALLOW_SOME

    val modes: List<TollPreference> = listOf(
        TollPreference.AVOID_ALL,
        TollPreference.ALLOW_SOME,
        TollPreference.ALLOW_ALL,
    )

    /** Stronger Avoid-all signal beyond use_tolls=0 (Valhalla seconds). */
    const val AVOID_ALL_BOOTH_PENALTY_SECONDS: Double = 300.0

    fun useTolls(mode: TollPreference): Double = when (mode) {
        TollPreference.AVOID_ALL -> 0.0
        TollPreference.ALLOW_SOME -> 0.25
        TollPreference.ALLOW_ALL -> 0.5
    }

    fun tollBoothPenaltySeconds(mode: TollPreference): Double = when (mode) {
        TollPreference.AVOID_ALL -> AVOID_ALL_BOOTH_PENALTY_SECONDS

        TollPreference.ALLOW_SOME,
        TollPreference.ALLOW_ALL,
        -> 0.0
    }

    /**
     * Allow-some MVP: exclude cash-only booths; electronic / tag tolls remain
     * available at soft use_tolls. Avoid-all also excludes cash-only.
     */
    fun excludeCashOnlyTolls(mode: TollPreference): Boolean = when (mode) {
        TollPreference.AVOID_ALL,
        TollPreference.ALLOW_SOME,
        -> true

        TollPreference.ALLOW_ALL -> false
    }

    fun label(mode: TollPreference): String = when (mode) {
        TollPreference.AVOID_ALL -> "Avoid all"
        TollPreference.ALLOW_SOME -> "Allow some"
        TollPreference.ALLOW_ALL -> "Allow all"
    }

    /**
     * Flag-off → allow-all passthrough. Flag-on → stored mode (or [DEFAULT_MODE]).
     */
    fun effectivePreference(
        flagEnabled: Boolean,
        stored: TollPreference,
    ): TollPreference = if (flagEnabled) stored else TollPreference.ALLOW_ALL

    fun parseStored(raw: String?): TollPreference {
        if (raw.isNullOrBlank()) return DEFAULT_MODE
        return runCatching { TollPreference.valueOf(raw.trim()) }.getOrDefault(DEFAULT_MODE)
    }
}
