package com.truckie1.app.packs

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.truckie1.app.TruckieApp
import com.truckie1.app.trips.AddressPackImportWorker
import com.truckie1.app.trips.AddressPackVersions
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.app.trips.PackDownloadCancelSession
import com.truckie1.app.ui.AuLowBridgesPack
import com.truckie1.app.ui.AuTollRoadsPack
import com.truckie1.app.ui.BridgePackVersions
import com.truckie1.app.ui.PackUpdateDownloadActivity
import com.truckie1.app.ui.TollRoadPackVersions

/**
 * Shared periodic checker for bridge, toll, and address packs (ATNA-187).
 *
 * Uses existing download/install paths — no parallel install stack.
 */
class PackUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? TruckieApp ?: return Result.success()
        if (!PackUpdateScheduleCatalog.isEnabled(app.featureFlags)) {
            return Result.success()
        }
        val store = app.packUpdateScheduleStore
        val checker =
            PackUpdateChecker(
                bridgeEnabled = AuLowBridgesPack.isEnabled(app.featureFlags),
                tollEnabled = AuTollRoadsPack.isEnabled(app.featureFlags),
                addressEnabled = OwnedAddressPack.isEnabled(app.featureFlags),
                bridgeNeedsUpdate = {
                    val remote = AuLowBridgesPack.remoteManifest()
                    val installed = app.bridgePackRepository.cachedVersion()
                    installed == null || BridgePackVersions.isNewer(remote.version, installed)
                },
                tollNeedsUpdate = {
                    val remote = AuTollRoadsPack.remoteManifest()
                    val installed = app.tollRoadPackRepository.cachedVersion()
                    installed == null || TollRoadPackVersions.isNewer(remote.version, installed)
                },
                addressNeedsUpdate = {
                    val repo = app.addressPackRepository
                    if (repo == null) {
                        true
                    } else {
                        val remote = OwnedAddressPack.REMOTE_VERSION
                        val installed = repo.cachedVersion()
                        installed == null || AddressPackVersions.isNewer(remote, installed)
                    }
                },
                requestDownload = { type -> downloadUpdatedPack(app, type) },
                isCancelled = { PackDownloadCancelSession.isCancelled() },
            )
        checker.runCheck()
        store.setLastCheckedAtMs(System.currentTimeMillis())
        return Result.success()
    }

    private fun downloadUpdatedPack(
        app: TruckieApp,
        type: PackUpdatePackType,
    ) {
        if (PackDownloadCancelSession.isCancelled()) return
        PackUpdateDownloadActivity.begin()
        try {
            when (type) {
                PackUpdatePackType.BRIDGE -> {
                    runCatching {
                        app.bridgePackRepository.refresh(AuLowBridgesPack.remoteManifest())
                    }
                }

                PackUpdatePackType.TOLL -> {
                    runCatching {
                        app.tollRoadPackRepository.refresh(AuTollRoadsPack.remoteManifest())
                    }
                }

                PackUpdatePackType.ADDRESS -> {
                    runCatching {
                        AddressPackImportWorker.enqueue(applicationContext, replace = false)
                    }
                }
            }
        } finally {
            PackUpdateDownloadActivity.end()
        }
    }
}
