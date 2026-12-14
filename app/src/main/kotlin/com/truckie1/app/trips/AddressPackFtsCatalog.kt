package com.truckie1.app.trips

import com.truckie1.app.ui.ButterToolingCatalog
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Project Butter — FTS5 (or fallback) for on-device G-NAF address suggest.
 *
 * `LIKE '%token%'` cannot use the B-tree search index; FTS keeps typeahead
 * inside [ButterToolingCatalog.ADDRESS_SUGGEST_P50_MS] once several AU states
 * are imported. G-NAF first only — no multi-dataset merges.
 *
 * Gherkin: features/butter_address_pack_fts.feature
 */
object AddressPackFtsCatalog {
    const val FLAG_KEY: String = FlagKeys.ADDRESS_PACK_FTS
    const val DEFAULT_ENABLED: Boolean = true

    /** Mirror of docs/project-butter.md address-suggest budget (unit harness). */
    const val SUGGEST_P50_BUDGET_MS: Long = ButterToolingCatalog.ADDRESS_SUGGEST_P50_MS

    /** Synthetic rows used by the JVM latency harness (multi-state scale smoke). */
    const val LATENCY_HARNESS_ROW_COUNT: Int = 8_000

    /** Rows for the import-time before/after FTS flush benchmark. */
    const val IMPORT_BENCHMARK_ROW_COUNT: Int = 4_000

    /**
     * Bulk FTS flush at checkpoints / state finish (not per-row DELETE+INSERT).
     * Keeps post-download import from stalling on multi-million-row state packs.
     */
    const val flushesFtsInBulkAtCheckpoints: Boolean = true

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }
}
