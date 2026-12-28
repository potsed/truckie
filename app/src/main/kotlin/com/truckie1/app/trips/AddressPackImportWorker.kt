package com.truckie1.app.trips

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.truckie1.app.R
import com.truckie1.app.TruckieApp
import com.truckie1.app.packs.PackReadiness
import com.truckie1.app.packs.PackReadyCompleteCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Process-independent G-NAF pack import (Project Butter).
 *
 * Runs as unique WorkManager work with a foreground notification so Android
 * does not tie import lifetime to a screen. Resumes from SQLite checkpoints;
 * nearest-first state order via [AddressPackImportPlanner].
 */
class AddressPackImportWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    /**
     * Required for [setExpedited] CoroutineWorkers. WorkManager calls this
     * before/alongside [doWork] on older APIs (and whenever promoting to FGS);
     * the CoroutineWorker default throws `IllegalStateException: Not implemented`
     * and crashes the process (ATNA-166 / #115).
     */
    override suspend fun getForegroundInfo(): ForegroundInfo = createForegroundInfo(progressLabel = "…")

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
        val app =
            applicationContext as? TruckieApp
                ?: return@withContext Result.failure()
        if (PackDownloadCancelSession.isCancelled()) {
            return@withContext cancelledWorkResult(app)
        }
        if (!OwnedAddressPack.isEnabled(app.featureFlags)) {
            return@withContext Result.success()
        }
        runCatching { setForeground(createForegroundInfo(progressLabel = "0/8")) }
        val repo =
            app.addressPackRepository
                ?: CachedAddressPackRepository(
                    context = applicationContext,
                    downloader = OwnedAddressPack.downloaderFor(app.featureFlags),
                ).also { app.bindAddressPackRepository(it) }
        val locationSource = app.addressPackImportLocation
        // Project Butter: reuse TruckieApp shared store when flagged — never close it.
        val shared = AddressPackSharedStoreCatalog.isEnabled(app.featureFlags)
        val store =
            if (shared) {
                app.sharedAddressPackSqlite()
            } else {
                AddressPackSqliteStore.open(
                    applicationContext,
                    ftsEnabled = AddressPackFtsCatalog.isEnabled(app.featureFlags),
                )
            }
        try {
            // FTS upgrade backfill stays on the import IO thread — never Application /
            // Compose construction (maphome_sqlite_anr / #130).
            store.ensureFtsBackfillIfNeeded()
            if (TiledAddressPackCatalog.isEnabled(app.featureFlags)) {
                val cacheDir = java.io.File(
                    applicationContext.filesDir,
                    CachedAddressPackRepository.CACHE_DIR_NAME,
                )
                val catalog = AddressTileCatalogLoader.loadOrDownload(cacheDir)
                app.bindAddressTileCatalog(catalog)
                if (catalog != null && catalog.tiles.isNotEmpty()) {
                    app.addressTileSelectionStore.syncInstalled(store.importedTileIds())
                    val outcome = AddressTileImportRunner.run(
                        app = app,
                        repo = repo,
                        store = store,
                        catalog = catalog,
                        isStopped = { isStopped || PackDownloadCancelSession.isCancelled() },
                        onTileStarted = { tileId, completed, total ->
                            app.addressPackImport.stateStarted(
                                state = tileId,
                                completedStates = completed,
                                totalStates = total,
                            )
                        },
                        onDownloadBytes = { bytes ->
                            app.addressPackImport.bytesProgress(bytes)
                        },
                        onImportRows = { tile, rows ->
                            app.addressPackImport.importRowsProgress(
                                rowsCommitted = rows,
                                rowsExpected = tile.recordCount,
                            )
                            PackDownloadCancelSession.throwIfCancelled()
                        },
                    )
                    return@withContext when (outcome) {
                        AddressTileImportOutcome.Done -> Result.success()
                        AddressTileImportOutcome.Retry -> Result.retry()
                        AddressTileImportOutcome.Failed -> markedFailedWorkResult()
                        AddressTileImportOutcome.Cancelled -> cancelledWorkResult(app)
                    }
                }
            }
            val catalogSpecs = OwnedAddressPack.statePackSpecs()
            // Sync prefs installed mirror from SQLite (IO thread — not main).
            app.addressPackSelectionStore.syncInstalled(store.importedStates())
            val specs = resolveImportSpecs(app, catalogSpecs)
            val plan =
                AddressPackImportPlanner.plan(
                    specs = specs,
                    completedVersions = store.completedVersions(),
                    checkpoints = store.allCheckpoints(),
                    location = locationSource.lastKnownLocation(),
                    registrationState = locationSource.registrationState(),
                )
            val bytesTotal = OwnedAddressPack.aggregateCompressedBytes(specs)
            val completedSpecs =
                specs.filter { spec ->
                    plan.pending.none { pending ->
                        pending.state.equals(spec.state, ignoreCase = true)
                    }
                }
            val alreadyBytes = completedSpecs.mapNotNull { it.expectedCompressedBytes }.sum()
            app.addressPackImport.begin(plan.totalStates, bytesTotal = bytesTotal)
            if (plan.alreadyComplete > 0) {
                app.addressPackImport.stateCompleted(
                    completedStates = plan.alreadyComplete,
                    totalStates = plan.totalStates,
                )
                if (bytesTotal != null) {
                    app.addressPackImport.bytesProgress(alreadyBytes)
                }
            }
            if (plan.pending.isEmpty()) {
                if (PackReadyCompleteCatalog.isEnabled(app.featureFlags)) {
                    val planned = specs.map { it.state }
                    val target = specs.firstOrNull()?.remoteVersion.orEmpty()
                    if (!PackReadiness.plannedStatesReady(
                            plannedStates = planned,
                            completedVersions = store.completedVersions(),
                            targetVersion = target,
                        )
                    ) {
                        app.addressPackImport.markFailed(
                            failedState = null,
                            completedStates = plan.alreadyComplete,
                            totalStates = plan.totalStates,
                        )
                        return@withContext markedFailedWorkResult()
                    }
                }
                app.addressPackImport.markDone(plan.totalStates)
                return@withContext Result.success()
            }
            // Keep FGS text in sync with SQLite checkpoint row progress (long imports).
            val removeProgressListener =
                app.addressPackImport.addListener {
                    val label = app.addressPackImport.snapshot.progressLabel()
                    runCatching {
                        val nm =
                            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
                                as NotificationManager
                        nm.notify(
                            NOTIFICATION_ID,
                            buildNotification(progressLabel = label),
                        )
                    }
                }
            val throttle =
                AddressPackImportThrottle(
                    enabled = AddressPackImportThrottleCatalog.isEnabled(app.featureFlags),
                    signals = {
                        val battery = BatteryImportReader.read(applicationContext)
                        AddressPackImportThrottleSignals(
                            nowMs = app.userInteractionClock.nowElapsedMs(),
                            lastUserInteractionMs = app.userInteractionClock.lastInteractionElapsedMs,
                            powerSaveMode = battery.powerSaveMode,
                            charging = battery.charging,
                            batteryPercent = battery.batteryPercent,
                        )
                    },
                )
            try {
                var completed = plan.alreadyComplete
                var completedBytes = alreadyBytes
                for (spec in plan.pending) {
                    stoppedWorkResult(app)?.let { return@withContext it }
                    // Yield between packs — never inside insertBatch (bulk path stays fast).
                    throttle.yieldUntilRunnable(
                        isStopped = { isStopped || PackDownloadCancelSession.isCancelled() },
                    )
                    stoppedWorkResult(app)?.let { return@withContext it }
                    val label = "${spec.state} · $completed/${plan.totalStates}"
                    runCatching { setForeground(createForegroundInfo(progressLabel = label)) }
                    app.addressPackImport.stateStarted(
                        state = spec.state,
                        completedStates = completed,
                        totalStates = plan.totalStates,
                    )
                    val result =
                        repo.refresh(
                            remote = spec.toManifest(),
                            onDownloadBytes = { downloadedInPack ->
                                if (bytesTotal != null) {
                                    app.addressPackImport.bytesProgress(completedBytes + downloadedInPack)
                                }
                            },
                            onImportRows = { rowsCommitted ->
                                app.addressPackImport.importRowsProgress(
                                    rowsCommitted = rowsCommitted,
                                    rowsExpected = spec.expectedRecordCount,
                                )
                                // Checkpoint yield — FullSpeed is a no-op delay.
                                throttle.yieldOnce()
                                PackDownloadCancelSession.throwIfCancelled()
                            },
                        )
                    if (PackDownloadCancelSession.isCancelled()) {
                        return@withContext cancelledWorkResult(app)
                    }
                    when (result) {
                        is AddressPackRefreshResult.Failed -> {
                            app.addressPackImport.markFailed(
                                failedState = spec.state,
                                completedStates = completed,
                                totalStates = plan.totalStates,
                            )
                            // Visible Failed + Retry in Settings — do not silent-loop WorkManager.
                            return@withContext markedFailedWorkResult()
                        }

                        else -> {
                            val sqliteReady =
                                !PackReadyCompleteCatalog.isEnabled(app.featureFlags) ||
                                    store.stateVersion(spec.state) == spec.remoteVersion
                            if (!sqliteReady) {
                                app.addressPackImport.markFailed(
                                    failedState = spec.state,
                                    completedStates = completed,
                                    totalStates = plan.totalStates,
                                )
                                return@withContext markedFailedWorkResult()
                            }
                            completed += 1
                            app.addressPackSelectionStore.markInstalled(spec.state)
                            val packBytes = spec.expectedCompressedBytes
                            if (packBytes != null) {
                                completedBytes += packBytes
                                if (bytesTotal != null) {
                                    app.addressPackImport.bytesProgress(completedBytes)
                                }
                            }
                            app.addressPackImport.stateCompleted(
                                completedStates = completed,
                                totalStates = plan.totalStates,
                                currentState = spec.state,
                            )
                        }
                    }
                }
                val readyComplete = PackReadyCompleteCatalog.isEnabled(app.featureFlags)
                if (readyComplete) {
                    val planned = specs.map { it.state }
                    val target = specs.firstOrNull()?.remoteVersion.orEmpty()
                    if (!PackReadiness.plannedStatesReady(
                            plannedStates = planned,
                            completedVersions = store.completedVersions(),
                            targetVersion = target,
                        )
                    ) {
                        app.addressPackImport.markFailed(
                            failedState = null,
                            completedStates = completed,
                            totalStates = plan.totalStates,
                        )
                        return@withContext markedFailedWorkResult()
                    }
                }
                app.addressPackImport.markDone(plan.totalStates)
                // Settings may have requested more packs while this run finished.
                if (hasPendingRequested(app, store) &&
                    PackDownloadCancelSession.allowsAutomaticEnqueue()
                ) {
                    enqueue(applicationContext, replace = false)
                }
                Result.success()
            } finally {
                removeProgressListener()
            }
        } catch (t: Throwable) {
            if (PackDownloadCancelSession.isCancelled()) {
                return@withContext cancelledWorkResult(app)
            }
            val snap = app.addressPackImport.snapshot
            app.addressPackImport.markFailed(
                failedState = snap.currentState ?: snap.failedState,
                completedStates = snap.completedStates,
                totalStates = snap.totalStates.coerceAtLeast(1),
            )
            markedFailedWorkResult()
        } finally {
            // Never close the process-shared store (ATNA Butter shared sqlite).
            if (!shared) {
                store.close()
            }
        }
    }

    private fun resolveImportSpecs(
        app: TruckieApp,
        catalogSpecs: List<OwnedAddressPack.StatePackSpec>,
    ): List<OwnedAddressPack.StatePackSpec> {
        if (!NearestAddressPackCatalog.isEnabled(app.featureFlags)) {
            return catalogSpecs
        }
        // Ensure location-based defaults are requested at least once.
        app.seedDefaultAddressPackSelection()
        val requested = app.addressPackSelectionStore.requestedStates()
        if (requested.isEmpty()) {
            return NearestAddressPackSelector.selectSpecs(
                location = app.addressPackImportLocation.lastKnownLocation(),
                flags = app.featureFlags,
                allSpecs = catalogSpecs,
            )
        }
        return catalogSpecs.filter { it.state.trim().uppercase() in requested }
    }

    private fun hasPendingRequested(
        app: TruckieApp,
        store: AddressPackSqliteStore,
    ): Boolean {
        if (!NearestAddressPackCatalog.isEnabled(app.featureFlags)) return false
        val requested = app.addressPackSelectionStore.requestedStates()
        if (requested.isEmpty()) return false
        val completed = store.completedVersions()
        val version = OwnedAddressPack.REMOTE_VERSION
        return requested.any { state -> completed[state] != version }
    }

    private fun cancelledWorkResult(app: TruckieApp): Result {
        app.addressPackImport.reset()
        return Result.success()
    }

    private fun stoppedWorkResult(app: TruckieApp): Result? {
        if (PackDownloadCancelSession.isCancelled()) {
            return cancelledWorkResult(app)
        }
        if (!isStopped) return null
        return if (PackDownloadCancelSession.shouldRetryStoppedWork(userCancelled = false)) {
            Result.retry()
        } else {
            cancelledWorkResult(app)
        }
    }

    private fun markedFailedWorkResult(): Result = when (AddressPackImportWorkerFailurePolicy.WORK_RESULT_ON_MARKED_FAILED) {
        AddressPackImportWorkerFailurePolicy.WorkResult.Failure -> Result.failure()
        AddressPackImportWorkerFailurePolicy.WorkResult.Retry -> Result.retry()
    }

    private fun createForegroundInfo(progressLabel: String): ForegroundInfo {
        ensureImportChannel()
        val notification = buildNotification(progressLabel)
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureImportChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Address pack import",
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    private fun buildNotification(progressLabel: String): Notification {
        ensureImportChannel()
        return NotificationCompat
            .Builder(applicationContext, CHANNEL_ID)
            .setContentTitle(applicationContext.getString(R.string.address_pack_import_notification_title))
            .setContentText(progressLabel)
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    companion object {
        const val UNIQUE_WORK_NAME: String = "au-gnaf-address-pack-import"
        const val CHANNEL_ID: String = "address_pack_import"
        const val NOTIFICATION_ID: Int = 14601

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }

        fun enqueue(
            context: Context,
            replace: Boolean = false,
        ) {
            if (!PackDownloadCancelSession.allowsAutomaticEnqueue()) return
            val request =
                OneTimeWorkRequestBuilder<AddressPackImportWorker>()
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .setInputData(workDataOf())
                    .addTag(UNIQUE_WORK_NAME)
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                request,
            )
        }
    }
}
