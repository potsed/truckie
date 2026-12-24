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
 * are omitted. Failed shows a retryable failure label. Snapshot subscription
 * stays in this leaf (Project Butter).
 *
 * Gherkin: features/pack_download_badge.feature
 */
object DataPackDownloadPillCatalog {
    const val TITLE: String = "Downloading Data Packs"
    const val FAILED_TITLE: String = "Data pack download failed"
    const val TEST_TAG: String = "data_pack_download_pill"

    private const val BYTES_PER_MIB: Long = 1024L * 1024L

    fun shouldShow(
        flags: LocalFeatureFlags?,
        snapshot: AddressPackImportSnapshot,
    ): Boolean {
        if (flags == null || !OwnedAddressPack.isEnabled(flags)) return false
        return snapshot.phase == AddressPackImportPhase.Running ||
            snapshot.phase == AddressPackImportPhase.Failed
    }

    /**
     * Title on line 1; optional packs / MB / import-row figures on line 2
     * joined by " · ". Never invents pack, byte, or row totals when unknown.
     */
    fun formatLabel(
        completedPacks: Int?,
        totalPacks: Int?,
        downloadedBytes: Long?,
        totalBytes: Long?,
        importRowsLabel: String? = null,
    ): String {
        val parts = ArrayList<String>(3)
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
        importRowsLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { parts += it }
        return if (parts.isEmpty()) {
            TITLE
        } else {
            TITLE + "\n" + parts.joinToString(" · ")
        }
    }

    fun formatFromSnapshot(snapshot: AddressPackImportSnapshot): String {
        if (snapshot.phase == AddressPackImportPhase.Failed) return FAILED_TITLE
        val packsKnown = snapshot.totalStates > 0
        val bytesKnown = snapshot.bytesTotal != null && snapshot.bytesTotal > 0L
        return formatLabel(
            completedPacks = if (packsKnown) snapshot.completedStates else null,
            totalPacks = if (packsKnown) snapshot.totalStates else null,
            downloadedBytes = if (bytesKnown) snapshot.bytesDownloaded else null,
            totalBytes = if (bytesKnown) snapshot.bytesTotal else null,
            importRowsLabel = formatImportRowsLabel(snapshot),
        )
    }

    /**
     * Compact import heartbeat: `QLD 1.2M/3.6M` while rows are committing.
     * Omitted when not importing or expected rows unknown.
     */
    fun formatImportRowsLabel(snapshot: AddressPackImportSnapshot): String? {
        if (snapshot.phase != AddressPackImportPhase.Running) return null
        val expected = snapshot.importRowsExpected ?: return null
        if (expected <= 0) return null
        val state = snapshot.currentState?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val committed = snapshot.importRowsCommitted.coerceIn(0, expected)
        return "$state ${formatRowCount(committed)}/${formatRowCount(expected)}"
    }

    fun formatRowCount(rows: Int): String {
        val n = rows.coerceAtLeast(0)
        return when {
            n >= 1_000_000 -> {
                val millions = n / 1_000_000.0
                String.format(java.util.Locale.US, "%.1fM", millions)
                    .trimEnd('0')
                    .trimEnd('.')
            }

            n >= 10_000 -> "${n / 1_000}k"

            n >= 1_000 -> String.format(java.util.Locale.US, "%.1fk", n / 1_000.0)
                .trimEnd('0')
                .trimEnd('.')

            else -> n.toString()
        }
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
    onRetry: (() -> Unit)? = null,
) {
    val snapshot = rememberAddressPackImportSnapshot(progress)
    if (!DataPackDownloadPillCatalog.shouldShow(featureFlags, snapshot)) return
    val retry = onRetry.takeIf { snapshot.phase == AddressPackImportPhase.Failed }
    StatusPill(
        label = DataPackDownloadPillCatalog.formatFromSnapshot(snapshot),
        testTag = DataPackDownloadPillCatalog.TEST_TAG,
        modifier = modifier,
        onClick = retry,
    )
}
