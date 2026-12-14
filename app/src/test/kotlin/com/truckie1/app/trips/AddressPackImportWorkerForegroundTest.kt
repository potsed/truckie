package com.truckie1.app.trips

import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * ATNA-166 / Project Butter — #115 expedited [AddressPackImportWorker] must
 * override [androidx.work.CoroutineWorker.getForegroundInfo] and declare a
 * dataSync WorkManager foreground service. Without both, cold-start import
 * (ff_owned_address_pack default ON) crashes the process:
 * `IllegalStateException: Not implemented` and/or
 * `MissingForegroundServiceTypeException` on targetSdk 34+.
 *
 * Gherkin: features/owned_au_address_pack.feature
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AddressPackImportWorkerForegroundTest {

    @Before
    fun initWorkManager() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            RuntimeEnvironment.getApplication(),
        )
    }

    @Test
    fun getForegroundInfoIsImplementedForExpeditedImport() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val worker = TestListenableWorkerBuilder<AddressPackImportWorker>(context).build()

        val info = try {
            worker.getForegroundInfo()
        } catch (e: IllegalStateException) {
            fail(
                "Expedited AddressPackImportWorker must override getForegroundInfo(); " +
                    "default throws and crashes cold-start import: ${e.message}",
            )
            return@runBlocking
        }

        assertEquals(AddressPackImportWorker.NOTIFICATION_ID, info.notificationId)
        assertNotNull(info.notification)
        if (Build.VERSION.SDK_INT >= 29) {
            assertEquals(
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                info.foregroundServiceType,
            )
        }
    }

    @Test
    fun appManifestDeclaresDataSyncForegroundServiceForWorkManager() {
        val manifest = locateAppManifest()
        val text = manifest.readText()
        assertTrue(
            "AndroidManifest must declare WorkManager SystemForegroundService",
            text.contains("androidx.work.impl.foreground.SystemForegroundService"),
        )
        assertTrue(
            "SystemForegroundService must set android:foregroundServiceType=\"dataSync\"",
            text.contains("foregroundServiceType=\"dataSync\"") ||
                text.contains("android:foregroundServiceType=\"dataSync\""),
        )
        assertTrue(
            "FOREGROUND_SERVICE_DATA_SYNC permission must stay declared",
            text.contains("android.permission.FOREGROUND_SERVICE_DATA_SYNC"),
        )
    }

    private fun locateAppManifest(): File {
        var dir = File(".").absoluteFile
        repeat(8) {
            val candidate = File(dir, "app/src/main/AndroidManifest.xml")
            if (candidate.isFile) return candidate
            dir = dir.parentFile ?: return@repeat
        }
        // Robolectric cwd may already be :app
        val fromApp = File("src/main/AndroidManifest.xml")
        if (fromApp.isFile) return fromApp
        error("Could not locate app/src/main/AndroidManifest.xml from ${File(".").absolutePath}")
    }
}
