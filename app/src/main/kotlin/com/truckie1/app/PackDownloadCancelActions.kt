package com.truckie1.app

import com.truckie1.app.trips.AddressPackImportWorker
import com.truckie1.app.trips.PackDownloadCancelSession
import com.truckie1.app.ui.PackDownloadCancelCatalog
import com.truckie1.app.ui.PackUpdateDownloadActivity

/**
 * Cancel / resume actions for in-progress pack downloads.
 *
 * Kept off [TruckieApp] so that class stays within detekt LargeClass.
 * Finished packs stay installed.
 *
 * Gherkin: features/cancel_pack_downloads.feature
 */
object PackDownloadCancelActions {
    fun cancel(app: TruckieApp) {
        if (!PackDownloadCancelCatalog.isEnabled(app.featureFlags)) return
        PackDownloadCancelSession.cancel()
        runCatching { AddressPackImportWorker.cancel(app) }
        app.addressPackImport.reset()
        PackUpdateDownloadActivity.end()
    }

    fun prepareTileRequest(resumeAfterCancel: Boolean): Boolean {
        if (!resumeAfterCancel && !PackDownloadCancelSession.allowsAutomaticEnqueue()) {
            return false
        }
        if (resumeAfterCancel) {
            PackDownloadCancelSession.clear()
        }
        return true
    }
}
