package com.truckie1.app.trips

import com.truckie1.app.TruckieApp
import com.truckie1.app.packs.PackReadyCompleteCatalog

/**
 * Sequential per-tile download + SQLite upsert for [AddressPackImportWorker].
 */
object AddressTileImportRunner {
    fun run(
        app: TruckieApp,
        repo: AddressPackRepository,
        store: AddressPackSqliteStore,
        catalog: AddressTileCatalog,
        isStopped: () -> Boolean,
        onTileStarted: (tileId: String, completed: Int, total: Int) -> Unit,
        onDownloadBytes: (Long) -> Unit,
        onImportRows: (tile: AddressTileSpec, rows: Int) -> Unit,
    ): AddressTileImportOutcome {
        if (PackDownloadCancelSession.isCancelled()) {
            return AddressTileImportOutcome.Cancelled
        }
        val session = startSession(app, store, catalog)
        for (tile in session.pending) {
            stoppedOutcome(isStopped)?.let { return it }
            onTileStarted(tile.tileId, session.completed, session.plan.tiles.size)
            val imported = importOneTile(
                app = app,
                repo = repo,
                store = store,
                session = session,
                tile = tile,
                onDownloadBytes = onDownloadBytes,
                onImportRows = onImportRows,
            )
            if (imported != AddressTileImportOutcome.Done) return imported
        }
        return finishSession(app, store, catalog, session)
    }

    private fun startSession(
        app: TruckieApp,
        store: AddressPackSqliteStore,
        catalog: AddressTileCatalog,
    ): TileImportSession {
        val location = app.addressPackImportLocation.lastKnownLocation()
        val extra = app.addressTileSelectionStore.requestedTileIds()
        val plan = TiledAddressPackPlanner.planFirstRun(
            flags = app.featureFlags,
            catalog = catalog,
            location = location,
            catalogAvailable = true,
            extraTileIds = extra,
        )
        app.addressTileSelectionStore.ensureRequested(plan.tileIds)
        val completedVersions = store.completedTileVersions()
        val pending = plan.tiles.filter { tile ->
            completedVersions[tile.tileId] != tile.version
        }
        val already = plan.tiles.size - pending.size
        app.addressPackImport.begin(plan.tiles.size, bytesTotal = plan.bytesTotal)
        if (already > 0) {
            app.addressPackImport.stateCompleted(
                completedStates = already,
                totalStates = plan.tiles.size,
            )
        }
        val completedBytes = plan.tiles
            .filter { completedVersions[it.tileId] == it.version }
            .mapNotNull { it.bytes }
            .sum()
        if (plan.bytesTotal != null) {
            app.addressPackImport.bytesProgress(completedBytes)
        }
        return TileImportSession(
            plan = plan,
            pending = pending,
            completed = already,
            completedBytes = completedBytes,
        )
    }

    private fun importOneTile(
        app: TruckieApp,
        repo: AddressPackRepository,
        store: AddressPackSqliteStore,
        session: TileImportSession,
        tile: AddressTileSpec,
        onDownloadBytes: (Long) -> Unit,
        onImportRows: (tile: AddressTileSpec, rows: Int) -> Unit,
    ): AddressTileImportOutcome {
        val result = repo.refreshTile(
            spec = tile,
            onDownloadBytes = { downloaded ->
                if (session.plan.bytesTotal != null) {
                    onDownloadBytes(session.completedBytes + downloaded)
                }
            },
            onImportRows = { rows -> onImportRows(tile, rows) },
        )
        if (PackDownloadCancelSession.isCancelled()) {
            return AddressTileImportOutcome.Cancelled
        }
        val ready = result !is AddressPackRefreshResult.Failed &&
            store.tileVersion(tile.tileId) == tile.version
        if (!ready) {
            app.addressPackImport.markFailed(
                failedState = tile.tileId,
                completedStates = session.completed,
                totalStates = session.plan.tiles.size,
            )
            return AddressTileImportOutcome.Failed
        }
        session.completed += 1
        app.addressTileSelectionStore.markInstalled(tile.tileId)
        tile.bytes?.let { session.completedBytes += it }
        app.addressPackImport.stateCompleted(
            completedStates = session.completed,
            totalStates = session.plan.tiles.size,
            currentState = tile.tileId,
        )
        return AddressTileImportOutcome.Done
    }

    private fun finishSession(
        app: TruckieApp,
        store: AddressPackSqliteStore,
        catalog: AddressTileCatalog,
        session: TileImportSession,
    ): AddressTileImportOutcome {
        val plannedReady = !PackReadyCompleteCatalog.isEnabled(app.featureFlags) ||
            AddressTileReadiness.plannedTilesReady(
                plannedTileIds = session.plan.tileIds,
                completedVersions = store.completedTileVersions(),
                targetVersion = catalog.version,
            )
        if (!plannedReady) {
            app.addressPackImport.markFailed(
                failedState = null,
                completedStates = session.completed,
                totalStates = session.plan.tiles.size,
            )
            return AddressTileImportOutcome.Failed
        }
        app.addressPackImport.markDone(session.plan.tiles.size)
        return AddressTileImportOutcome.Done
    }

    private fun stoppedOutcome(isStopped: () -> Boolean): AddressTileImportOutcome? {
        if (PackDownloadCancelSession.isCancelled()) {
            return AddressTileImportOutcome.Cancelled
        }
        if (isStopped()) return AddressTileImportOutcome.Retry
        return null
    }
}

private class TileImportSession(
    val plan: TiledAddressPackPlan,
    val pending: List<AddressTileSpec>,
    var completed: Int,
    var completedBytes: Long,
)

enum class AddressTileImportOutcome {
    Done,
    Failed,
    Retry,
    Cancelled,
}
