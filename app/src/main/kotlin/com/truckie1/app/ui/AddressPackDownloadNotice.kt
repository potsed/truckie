package com.truckie1.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * G-NAF source and required licence terms for the legal obligations list.
 *
 * Attribution is limited to the official Adapted Material wording.
 * Personal use is the Truckie pack-download notice, not a G-NAF restriction.
 * Address pack and tile downloads do not show a separate notice card.
 *
 * Gherkin: features/address_pack_download_notice.feature
 */
object AddressPackDownloadNoticeCatalog {
    const val FLAG_KEY: String = FlagKeys.ADDRESS_PACK_DOWNLOAD_NOTICE
    const val DEFAULT_ENABLED: Boolean = true

    const val PREFS_NAME: String = "truckie_address_pack_notice"
    const val KEY_DISMISSED: String = "address_pack_download_notice_dismissed"

    const val SOURCE_URI: String =
        "https://data.gov.au/data/dataset/geocoded-national-address-file-g-naf"

    /**
     * Official preferred attribution for Adapted Material (data.gov.au G-NAF).
     */
    const val ADAPTED_ATTRIBUTION: String =
        "Incorporates or developed using G-NAF © Geoscape Australia licensed by " +
            "the Commonwealth of Australia under the Open Geo-coded National " +
            "Address File (G-NAF) End User Licence Agreement."

    const val BODY: String =
        "Geoscape G-NAF address data for your personal use. " +
            ADAPTED_ATTRIBUTION +
            " Licensed under the Open G-NAF End User Licence Agreement (CC BY 4.0): " +
            SOURCE_URI +
            ". The Licensor offers the Licensed Material as-is and as-available " +
            "and makes no warranties. Do not use this data for the generation of " +
            "an address or a compilation of addresses for the sending of mail " +
            "unless each address is verified as capable of receiving mail by a " +
            "secondary source. Use must be consistent with the Australian Privacy Principles."

    const val UNDERSTAND_LABEL: String = "I understand"
    const val TEST_TAG: String = "address_pack_download_notice"
    const val DISMISS_TEST_TAG: String = "address_pack_download_notice_dismiss"
    const val CARD_Z_INDEX: Float = 11f

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    fun downloadRunning(phase: AddressPackImportPhase): Boolean = phase == AddressPackImportPhase.Running

    fun nextNoticePending(
        previouslyPending: Boolean,
        downloadRunning: Boolean,
        dismissed: Boolean,
    ): Boolean {
        if (dismissed) return false
        return previouslyPending || downloadRunning
    }

    fun shouldShowCard(
        flags: FeatureFlags?,
        downloadRunning: Boolean,
        noticePending: Boolean,
        dismissed: Boolean,
    ): Boolean {
        // G-NAF terms live on the one legal obligations list. Address packs and
        // tiles do not show a separate download notice card.
        if (flags == null || dismissed) return false
        if (!isEnabled(flags) || !OwnedAddressPack.isEnabled(flags)) return false
        return downloadRunning && noticePending && false
    }
}

interface AddressPackDownloadNoticeStore {
    fun isDismissed(): Boolean
    fun dismiss()
}

class InMemoryAddressPackDownloadNoticeStore(
    initiallyDismissed: Boolean = false,
) : AddressPackDownloadNoticeStore {
    private var dismissed = initiallyDismissed

    override fun isDismissed(): Boolean = dismissed

    override fun dismiss() {
        dismissed = true
    }
}

@Composable
fun AddressPackDownloadNoticeCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CabViewShapes.control,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(AddressPackDownloadNoticeCatalog.TEST_TAG),
    ) {
        Column(modifier = Modifier.padding(CabViewSpacing.md)) {
            Text(
                text = AddressPackDownloadNoticeCatalog.BODY,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            CabViewPrimaryButton(
                text = AddressPackDownloadNoticeCatalog.UNDERSTAND_LABEL,
                onClick = onDismiss,
                modifier = Modifier.testTag(AddressPackDownloadNoticeCatalog.DISMISS_TEST_TAG),
            )
        }
    }
}

@Composable
fun AddressPackDownloadNoticeHost(
    progress: AddressPackImportProgress?,
    store: AddressPackDownloadNoticeStore,
    featureFlags: LocalFeatureFlags?,
    modifier: Modifier = Modifier,
) {
    val snapshot = rememberAddressPackImportSnapshot(progress)
    var dismissed by remember { mutableStateOf(store.isDismissed()) }
    var pending by remember { mutableStateOf(false) }
    val running = AddressPackDownloadNoticeCatalog.downloadRunning(snapshot.phase)
    LaunchedEffect(running, dismissed) {
        pending = AddressPackDownloadNoticeCatalog.nextNoticePending(
            previouslyPending = pending,
            downloadRunning = running,
            dismissed = dismissed,
        )
    }
    if (
        !AddressPackDownloadNoticeCatalog.shouldShowCard(
            flags = featureFlags,
            downloadRunning = running,
            noticePending = pending,
            dismissed = dismissed,
        )
    ) {
        return
    }
    AddressPackDownloadNoticeCard(
        onDismiss = {
            store.dismiss()
            dismissed = true
            pending = false
        },
        modifier = modifier,
    )
}
