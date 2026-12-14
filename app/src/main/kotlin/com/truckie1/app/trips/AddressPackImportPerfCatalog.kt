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

    fun applyImportThreadPriority() {
        Process.setThreadPriority(IMPORT_THREAD_PRIORITY)
    }
}
