package com.truckie1.app.ui

import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.flags.LocalFeatureFlags

/**
 * CabView address-pack download/import indicator (ATNA-146 / ATNA-169).
 *
 * Compact progress only — percent / per-state counts, Done, Failed + Retry.
 * No instructional commentary. Shown in **Settings** only; map drawer uses the
 * floating [DataPackDownloadPill] instead (features/pack_download_badge.feature).
 *
 * Gherkin: features/owned_au_address_pack.feature
 */
object AddressPackImportCatalog {
    const val TEST_TAG: String = "address_pack_import_progress"
    const val LABEL_TEST_TAG: String = "address_pack_import_label"
    const val BAR_TEST_TAG: String = "address_pack_import_bar"
    const val RETRY_TEST_TAG: String = "address_pack_import_retry"

    fun shouldShow(
        flags: LocalFeatureFlags?,
        snapshot: AddressPackImportSnapshot,
    ): Boolean {
        if (flags == null || !OwnedAddressPack.isEnabled(flags)) return false
        return snapshot.isVisible()
    }
}
