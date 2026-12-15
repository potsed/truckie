package com.truckie1.app.packs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/pack_update_schedule.feature — shared checker examines
 * enabled pack types and requests download when remote is newer.
 * Tiny fixtures only — no network.
 */
class PackUpdateCheckerTest {
    @Test
    fun examinesEnabledPackTypesAndRequestsNewerDownloads() {
        val requests = mutableListOf<PackUpdatePackType>()
        val checker =
            PackUpdateChecker(
                bridgeEnabled = true,
                tollEnabled = true,
                addressEnabled = true,
                bridgeNeedsUpdate = { true },
                tollNeedsUpdate = { false },
                addressNeedsUpdate = { true },
                requestDownload = { type -> requests.add(type) },
            )
        val result = checker.runCheck()
        assertEquals(
            listOf(PackUpdatePackType.BRIDGE, PackUpdatePackType.ADDRESS),
            requests,
        )
        assertEquals(setOf(PackUpdatePackType.BRIDGE, PackUpdatePackType.TOLL, PackUpdatePackType.ADDRESS), result.examined)
        assertTrue(result.downloadRequested.contains(PackUpdatePackType.BRIDGE))
        assertTrue(result.downloadRequested.contains(PackUpdatePackType.ADDRESS))
    }

    @Test
    fun skipsDisabledPackTypes() {
        val requests = mutableListOf<PackUpdatePackType>()
        val checker =
            PackUpdateChecker(
                bridgeEnabled = false,
                tollEnabled = true,
                addressEnabled = false,
                bridgeNeedsUpdate = { true },
                tollNeedsUpdate = { true },
                addressNeedsUpdate = { true },
                requestDownload = { type -> requests.add(type) },
            )
        val result = checker.runCheck()
        assertEquals(listOf(PackUpdatePackType.TOLL), requests)
        assertEquals(setOf(PackUpdatePackType.TOLL), result.examined)
    }
}
