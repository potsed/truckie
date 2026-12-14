package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.flags.LocalFeatureFlags

/**
 * Floating pack-download badge — DEMO MODE twin via [StatusPill] (ATNA-169).
 *
 * Compact title + optional "N of N Packs" and "N% of N MB". Unknown totals
 * are omitted. Snapshot subscription stays in this leaf (Project Butter).
 *
 * Gherkin: features/pack_download_badge.feature
 */
object DataPackDownloadPillCatalog {
    const val TITLE: String = "Downloading Data Packs"
    const val TEST_TAG: String = "data_pack_download_pill"

    private const val BYTES_PER_MIB: Long = 1024L * 1024L

    fun shouldShow(
        flags: LocalFeatureFlags?,
        snapshot: AddressPackImportSnapshot,
    ): Boolean {
        if (flags == null || !OwnedAddressPack.isEnabled(flags)) return false
        return snapshot.phase == AddressPackImportPhase.Running
    }

    /**
     * Title on line 1; optional packs / MB figures on line 2 joined by " · ".
     * Never invents pack or byte totals when unknown.
     */
    fun formatLabel(
        completedPacks: Int?,
        totalPacks: Int?,
        downloadedBytes: Long?,
        totalBytes: Long?,
    ): String {
        val parts = ArrayList<String>(2)
        if (totalPacks != null && totalPacks > 0 && completedPacks != null) {
            val done = completedPacks.coerceIn(0, totalPacks)
            parts += "$done of $totalPacks Packs"
        }
        if (totalBytes != null && totalBytes > 0L && downloadedBytes != null) {
            val pct = kotlin.math.round(
                (downloadedBytes.coerceAtLeast(0L) * 100.0) / totalBytes.toDouble(),
            ).toInt().coerceIn(0, 100)
            val mb = bytesToDisplayMb(totalBytes)
            parts += "$pct% of $mb MB"
        }
        return if (parts.isEmpty()) {
            TITLE
        } else {
            TITLE + "\n" + parts.joinToString(" · ")
        }
    }

    fun formatFromSnapshot(snapshot: AddressPackImportSnapshot): String {
        val packsKnown = snapshot.totalStates > 0
        val bytesKnown = snapshot.bytesTotal != null && snapshot.bytesTotal > 0L
        return formatLabel(
            completedPacks = if (packsKnown) snapshot.completedStates else null,
            totalPacks = if (packsKnown) snapshot.totalStates else null,
            downloadedBytes = if (bytesKnown) snapshot.bytesDownloaded else null,
            totalBytes = if (bytesKnown) snapshot.bytesTotal else null,
        )
    }

    /** Nearest whole MiB for user-facing "MB"; never invents a non-zero from empty. */
    fun bytesToDisplayMb(bytes: Long): Int {
        if (bytes <= 0L) return 0
        if (bytes < BYTES_PER_MIB) return 1
        return ((bytes + BYTES_PER_MIB / 2L) / BYTES_PER_MIB).toInt()
    }
}

@Composable
fun DataPackDownloadPill(
    progress: AddressPackImportProgress?,
    modifier: Modifier = Modifier,
    featureFlags: LocalFeatureFlags? = null,
) {
    val snapshot = rememberAddressPackImportSnapshot(progress)
    if (!DataPackDownloadPillCatalog.shouldShow(featureFlags, snapshot)) return
    StatusPill(
        label = DataPackDownloadPillCatalog.formatFromSnapshot(snapshot),
        testTag = DataPackDownloadPillCatalog.TEST_TAG,
        modifier = modifier,
    )
}
