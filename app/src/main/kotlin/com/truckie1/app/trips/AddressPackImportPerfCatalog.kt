package com.truckie1.app.trips

import android.os.Process

/**
 * Project Butter — keep full AU G-NAF pack import from starving map/UI.
 *
 * Import still runs at cold start, but at background thread priority so
 * MapLibre / Valhalla / Compose win the CPU. WAL is enabled on the SQLite
 * search index so long write transactions do not block suggest readers.
 *
 * Gherkin: features/owned_au_address_pack.feature
 * Plan: Project Butter (pack-import lag)
 */
object AddressPackImportPerfCatalog {
    /** [Process.THREAD_PRIORITY_BACKGROUND] — yield to interactive work. */
    const val IMPORT_THREAD_PRIORITY: Int = Process.THREAD_PRIORITY_BACKGROUND

    const val usesWriteAheadLogging: Boolean = true
    const val pragmaSynchronousNormal: Boolean = true

    /**
     * Drop B-tree search indexes for the duration of a state's bulk insert, then
     * rebuild once the state commits (ATNA-173). Maintaining `idx_addresses_search`
     * across multi-million-row inserts was the main reason QLD sat ~6 min at 21%
     * with no badge movement. Prefer bulk FTS rebuild at state end over per-row
     * FTS inserts when [ff_address_pack_fts] lands (#126).
     */
    const val deferSearchIndexesDuringImport: Boolean = true

    fun applyImportThreadPriority() {
        Process.setThreadPriority(IMPORT_THREAD_PRIORITY)
    }
}
