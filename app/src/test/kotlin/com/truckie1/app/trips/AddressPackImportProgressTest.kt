package com.truckie1.app.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/owned_au_address_pack.feature — pack import progress UI state.
 */
class AddressPackImportProgressTest {

    @Test
    fun idleIsHiddenWithoutRetry() {
        val snap = AddressPackImportSnapshot.idle()
        assertEquals(AddressPackImportPhase.Idle, snap.phase)
        assertFalse(snap.isVisible())
        assertFalse(snap.showsRetry())
        assertEquals(0, snap.percent)
    }

    @Test
    fun runningShowsPerStateCountsAndPercent() {
        val progress = AddressPackImportProgress()
        var ticks = 0
        progress.addListener { ticks += 1 }

        progress.begin(totalStates = 8)
        assertEquals(AddressPackImportPhase.Running, progress.snapshot.phase)
        assertTrue(progress.snapshot.isVisible())
        assertEquals("0/8", progress.snapshot.progressLabel())
        assertEquals(0, progress.snapshot.percent)

        progress.stateStarted(state = "qld", completedStates = 2, totalStates = 8)
        assertEquals("QLD · 2/8", progress.snapshot.progressLabel())
        assertEquals(25, progress.snapshot.percent)

        progress.importRowsProgress(
            rowsCommitted = 15_000,
            completedStates = 2,
            totalStates = 8,
        )
        assertEquals("QLD · 15k · 2/8", progress.snapshot.progressLabel())

        progress.stateCompleted(completedStates = 3, totalStates = 8, currentState = "QLD")
        assertEquals("QLD · 3/8", progress.snapshot.progressLabel())
        assertEquals(37, progress.snapshot.percent)
        assertTrue(ticks >= 4)
    }

    @Test
    fun bytesProgressUpdatesDownloadedWhileRunning() {
        val progress = AddressPackImportProgress()
        progress.begin(totalStates = 8, bytesTotal = 310L * 1024L * 1024L)
        assertEquals(0L, progress.snapshot.bytesDownloaded)
        assertEquals(310L * 1024L * 1024L, progress.snapshot.bytesTotal)
        progress.bytesProgress(130L * 1024L * 1024L)
        assertEquals(130L * 1024L * 1024L, progress.snapshot.bytesDownloaded)
        progress.markDone(8)
        progress.bytesProgress(999L) // ignored once not Running
        assertEquals(310L * 1024L * 1024L, progress.snapshot.bytesDownloaded)
    }

    @Test
    fun doneIsFullWithoutRetry() {
        val progress = AddressPackImportProgress()
        progress.begin(8)
        progress.markDone(8)
        assertEquals(AddressPackImportPhase.Done, progress.snapshot.phase)
        assertTrue(progress.snapshot.isVisible())
        assertFalse(progress.snapshot.showsRetry())
        assertEquals("8/8", progress.snapshot.progressLabel())
        assertEquals(100, progress.snapshot.percent)
        assertEquals(1f, progress.snapshot.fraction, 0.001f)
    }

    @Test
    fun failedExposesRetryAndFailedState() {
        val progress = AddressPackImportProgress()
        progress.begin(8)
        progress.stateStarted("nsw", completedStates = 2, totalStates = 8)
        progress.markFailed(failedState = "nsw", completedStates = 2, totalStates = 8)
        assertEquals(AddressPackImportPhase.Failed, progress.snapshot.phase)
        assertTrue(progress.snapshot.isVisible())
        assertTrue(progress.snapshot.showsRetry())
        assertEquals("NSW · 2/8", progress.snapshot.progressLabel())
        assertEquals("NSW", progress.snapshot.failedState)
    }

    @Test
    fun runnerMarksDoneAfterAllStatesSucceed() {
        val progress = AddressPackImportProgress()
        val events = mutableListOf<AddressPackImportEvent>()
        val repo = object : AddressPackRepository {
            override fun loadActive(): AddressPack = error("unused")
            override fun cachedVersion(): String? = null
            override fun refresh(
                remote: AddressPackManifest,
                onDownloadBytes: ((Long) -> Unit)?,
                onImportRows: ((Int) -> Unit)?,
            ): AddressPackRefreshResult = error("unused")

            override fun refreshAllStatePacks(
                specs: List<OwnedAddressPack.StatePackSpec>,
                onProgress: ((AddressPackImportEvent) -> Unit)?,
            ): List<AddressPackRefreshResult> {
                val results = mutableListOf<AddressPackRefreshResult>()
                specs.forEachIndexed { index, spec ->
                    val started = AddressPackImportEvent.StateStarted(index, specs.size, spec.state)
                    events += started
                    onProgress?.invoke(started)
                    val pack = AddressPack(
                        manifest = AddressPackManifest(
                            region = spec.state,
                            version = "1.0.0",
                            generatedAt = "2026-12-14",
                            schemaVersion = 1,
                            recordCount = 0,
                            source = AddressSource(
                                name = "Geoscape G-NAF",
                                url = "https://example.test",
                                retrievedAt = "2026-12-14",
                            ),
                        ),
                        addresses = emptyList(),
                        source = AddressPackSource.CACHE,
                    )
                    val result = AddressPackRefreshResult.Updated(pack)
                    val finished = AddressPackImportEvent.StateFinished(
                        index = index,
                        total = specs.size,
                        state = spec.state,
                        result = result,
                    )
                    events += finished
                    onProgress?.invoke(finished)
                    results += result
                }
                return results
            }
        }
        val specs = listOf(
            OwnedAddressPack.StatePackSpec(
                state = "ACT",
                remoteVersion = "1.0.0",
                downloadUrl = "https://example.test/act.json.gz",
            ),
            OwnedAddressPack.StatePackSpec(
                state = "NSW",
                remoteVersion = "1.0.0",
                downloadUrl = "https://example.test/nsw.json.gz",
            ),
        )
        AddressPackImportRunner.refreshAll(repo, progress, specs)
        assertEquals(AddressPackImportPhase.Done, progress.snapshot.phase)
        assertEquals("2/2", progress.snapshot.progressLabel())
        assertEquals(4, events.size)
    }
}
