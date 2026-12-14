package com.truckie1.app.trips

import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Project Butter — pack import must not starve interactive work.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackImportPerfCatalogTest {

    @Test
    fun importThreadPriorityIsBackground() {
        assertEquals(
            Process.THREAD_PRIORITY_BACKGROUND,
            AddressPackImportPerfCatalog.IMPORT_THREAD_PRIORITY,
        )
        assertTrue(AddressPackImportPerfCatalog.usesWriteAheadLogging)
        assertTrue(AddressPackImportPerfCatalog.pragmaSynchronousNormal)
        assertTrue(AddressPackImportPerfCatalog.deferSearchIndexesDuringImport)
    }

    @Test
    fun applyImportThreadPrioritySetsBackground() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT)
        AddressPackImportPerfCatalog.applyImportThreadPriority()
        assertEquals(
            Process.THREAD_PRIORITY_BACKGROUND,
            Process.getThreadPriority(Process.myTid()),
        )
    }

    @Test
    fun sqliteStoreOpensWithWriteAheadLogging() {
        val context = RuntimeEnvironment.getApplication()
        val store = AddressPackSqliteStore(
            context = context,
            dbName = "butter_wal_${System.nanoTime()}.db",
        )
        try {
            assertTrue(
                "WAL lets suggest readers proceed during long imports",
                store.isWriteAheadLoggingEnabled(),
            )
        } finally {
            store.close()
        }
    }
}
