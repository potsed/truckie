package com.truckie1.app.ui

import com.truckie1.app.trips.AddressPack
import com.truckie1.app.trips.AddressPackImportEvent
import com.truckie1.app.trips.AddressPackManifest
import com.truckie1.app.trips.AddressPackRefreshResult
import com.truckie1.app.trips.AddressPackRepository
import com.truckie1.app.trips.AddressSource
import com.truckie1.app.trips.AddressTileSpec
import com.truckie1.app.trips.OwnedAddressPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/pack_download_terms.feature — notice after a successful download.
 */
class PackDownloadNoticeRepositoriesTest {

    @Test
    fun bridgeWrapperMarksNoticeOnlyWhenUpdated() {
        val pack = BridgePack(
            manifest = BridgePackManifest(region = "AU", version = "0.3.0"),
            bridges = emptyList(),
            source = BridgePackSource.CACHE,
        )
        var downloads = 0
        val updated = NotifyingBridgePackRepository(
            inner = FakeBridgeRepo(BridgePackRefreshResult.Updated(pack)),
            onDownloaded = { downloads += 1 },
        )
        updated.refresh(pack.manifest)
        assertEquals(1, downloads)

        val unchanged = NotifyingBridgePackRepository(
            inner = FakeBridgeRepo(BridgePackRefreshResult.Unchanged(pack)),
            onDownloaded = { downloads += 1 },
        )
        unchanged.refresh(pack.manifest)
        assertEquals(1, downloads)
    }

    @Test
    fun tollWrapperMarksNoticeOnlyWhenUpdated() {
        val pack = TollRoadPack(
            manifest = TollRoadPackManifest(region = "AU", pack = "au-toll-roads", version = "0.1.0"),
            operators = emptyList(),
            roads = emptyList(),
            source = TollRoadPackSource.CACHE,
        )
        var downloads = 0
        NotifyingTollRoadPackRepository(
            inner = FakeTollRepo(TollRoadPackRefreshResult.Updated(pack)),
            onDownloaded = { downloads += 1 },
        ).refresh(pack.manifest)
        assertEquals(1, downloads)
        NotifyingTollRoadPackRepository(
            inner = FakeTollRepo(TollRoadPackRefreshResult.Unchanged(pack)),
            onDownloaded = { downloads += 1 },
        ).refresh(pack.manifest)
        assertEquals(1, downloads)
    }

    @Test
    fun addressWrapperMarksNoticeOnlyWhenUpdated() {
        val pack = AddressPack(
            manifest = AddressPackManifest(
                region = "AU",
                version = "1.0.0",
                generatedAt = "2026-12-24",
                source = AddressSource(
                    name = "G-NAF",
                    url = "https://data.gov.au/data/dataset/geocoded-national-address-file-g-naf",
                    retrievedAt = "2026-12-24",
                ),
                recordCount = 0,
            ),
            addresses = emptyList(),
            source = com.truckie1.app.trips.AddressPackSource.CACHE,
        )
        var downloads = 0
        NotifyingAddressPackRepository(
            inner = FakeAddressRepo(AddressPackRefreshResult.Updated(pack)),
            onDownloaded = { downloads += 1 },
        ).refresh(pack.manifest)
        assertEquals(1, downloads)
        NotifyingAddressPackRepository(
            inner = FakeAddressRepo(AddressPackRefreshResult.Unchanged(pack)),
            onDownloaded = { downloads += 1 },
        ).refresh(pack.manifest)
        assertEquals(1, downloads)
        assertTrue(downloads == 1)
    }

    @Test
    fun addressTileWrapperMarksNoticeOnlyWhenUpdated() {
        val pack = AddressPack(
            manifest = AddressPackManifest(
                region = "AU",
                version = "1.0.0",
                generatedAt = "2026-12-24",
                source = AddressSource(
                    name = "G-NAF",
                    url = "https://data.gov.au/data/dataset/geocoded-national-address-file-g-naf",
                    retrievedAt = "2026-12-24",
                ),
                recordCount = 0,
            ),
            addresses = emptyList(),
            source = com.truckie1.app.trips.AddressPackSource.CACHE,
        )
        val tile = AddressTileSpec(
            tileId = "g50_0_0",
            minLat = -28.0,
            minLon = 153.0,
            maxLat = -27.5,
            maxLon = 153.5,
            version = "1.0.0",
            url = "https://example.invalid/tile.json.gz",
            bytes = 1L,
            sha256 = "abc",
            recordCount = 0,
        )
        var downloads = 0
        val updated = NotifyingAddressPackRepository(
            inner = FakeAddressRepo(AddressPackRefreshResult.Updated(pack)),
            onDownloaded = { downloads += 1 },
        ).refreshTile(tile)
        assertTrue(updated is AddressPackRefreshResult.Updated)
        assertEquals(1, downloads)

        val unchanged = NotifyingAddressPackRepository(
            inner = FakeAddressRepo(AddressPackRefreshResult.Unchanged(pack)),
            onDownloaded = { downloads += 1 },
        ).refreshTile(tile)
        assertTrue(unchanged is AddressPackRefreshResult.Unchanged)
        assertEquals(1, downloads)
    }

    private class FakeBridgeRepo(
        private val result: BridgePackRefreshResult,
    ) : BridgePackRepository {
        override fun loadActive(): BridgePack = resultPack()
        override fun cachedVersion(): String? = resultPack().manifest.version
        override fun refresh(remote: BridgePackManifest): BridgePackRefreshResult = result
        private fun resultPack(): BridgePack = when (result) {
            is BridgePackRefreshResult.Updated -> result.pack
            is BridgePackRefreshResult.Unchanged -> result.pack
            is BridgePackRefreshResult.Failed -> result.fallback
        }
    }

    private class FakeTollRepo(
        private val result: TollRoadPackRefreshResult,
    ) : TollRoadPackRepository {
        override fun loadActive(): TollRoadPack = resultPack()
        override fun cachedVersion(): String? = resultPack().manifest.version
        override fun refresh(remote: TollRoadPackManifest): TollRoadPackRefreshResult = result
        private fun resultPack(): TollRoadPack = when (result) {
            is TollRoadPackRefreshResult.Updated -> result.pack
            is TollRoadPackRefreshResult.Unchanged -> result.pack
            is TollRoadPackRefreshResult.Failed -> result.fallback
        }
    }

    private class FakeAddressRepo(
        private val result: AddressPackRefreshResult,
    ) : AddressPackRepository {
        override fun loadActive(): AddressPack = resultPack()
        override fun cachedVersion(): String? = resultPack().manifest.version
        override fun refresh(
            remote: AddressPackManifest,
            onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
            onImportRows: ((rowsCommitted: Int) -> Unit)?,
        ): AddressPackRefreshResult = result

        override fun refreshAllStatePacks(
            specs: List<OwnedAddressPack.StatePackSpec>,
            onProgress: ((AddressPackImportEvent) -> Unit)?,
        ): List<AddressPackRefreshResult> = listOf(result)

        override fun refreshTile(
            spec: AddressTileSpec,
            onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
            onImportRows: ((rowsCommitted: Int) -> Unit)?,
        ): AddressPackRefreshResult = result

        private fun resultPack(): AddressPack = when (result) {
            is AddressPackRefreshResult.Updated -> result.pack
            is AddressPackRefreshResult.Unchanged -> result.pack
            is AddressPackRefreshResult.Failed -> result.fallback
        }
    }
}
