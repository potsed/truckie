package com.truckie1.app.ui

import com.truckie1.app.trips.AddressPack
import com.truckie1.app.trips.AddressPackImportEvent
import com.truckie1.app.trips.AddressPackManifest
import com.truckie1.app.trips.AddressPackRefreshResult
import com.truckie1.app.trips.AddressPackRepository
import com.truckie1.app.trips.AddressTileSpec
import com.truckie1.app.trips.OwnedAddressPack

/**
 * Repository wrappers that mark a pack download notice after a successful refresh.
 *
 * Kept separate from the cached repositories so download-notice wiring does not
 * rewrite those files.
 */
class NotifyingBridgePackRepository(
    private val inner: BridgePackRepository,
    private val onDownloaded: () -> Unit,
) : BridgePackRepository {
    override fun loadActive(): BridgePack = inner.loadActive()

    override fun cachedVersion(): String? = inner.cachedVersion()

    override fun refresh(remote: BridgePackManifest): BridgePackRefreshResult {
        val result = inner.refresh(remote)
        if (result is BridgePackRefreshResult.Updated) {
            onDownloaded()
        }
        return result
    }
}

class NotifyingTollRoadPackRepository(
    private val inner: TollRoadPackRepository,
    private val onDownloaded: () -> Unit,
) : TollRoadPackRepository {
    override fun loadActive(): TollRoadPack = inner.loadActive()

    override fun cachedVersion(): String? = inner.cachedVersion()

    override fun refresh(remote: TollRoadPackManifest): TollRoadPackRefreshResult {
        val result = inner.refresh(remote)
        if (result is TollRoadPackRefreshResult.Updated) {
            onDownloaded()
        }
        return result
    }
}

class NotifyingAddressPackRepository(
    private val inner: AddressPackRepository,
    private val onDownloaded: () -> Unit,
) : AddressPackRepository {
    override fun loadActive(): AddressPack = inner.loadActive()

    override fun cachedVersion(): String? = inner.cachedVersion()

    override fun refresh(
        remote: AddressPackManifest,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
        onImportRows: ((rowsCommitted: Int) -> Unit)?,
    ): AddressPackRefreshResult {
        val result = inner.refresh(remote, onDownloadBytes, onImportRows)
        if (result is AddressPackRefreshResult.Updated) {
            onDownloaded()
        }
        return result
    }

    override fun refreshAllStatePacks(
        specs: List<OwnedAddressPack.StatePackSpec>,
        onProgress: ((AddressPackImportEvent) -> Unit)?,
    ): List<AddressPackRefreshResult> {
        val results = inner.refreshAllStatePacks(specs, onProgress)
        if (results.any { it is AddressPackRefreshResult.Updated }) {
            onDownloaded()
        }
        return results
    }

    override fun refreshTile(
        spec: AddressTileSpec,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
        onImportRows: ((rowsCommitted: Int) -> Unit)?,
    ): AddressPackRefreshResult {
        val result = inner.refreshTile(spec, onDownloadBytes, onImportRows)
        if (result is AddressPackRefreshResult.Updated) {
            onDownloaded()
        }
        return result
    }
}
