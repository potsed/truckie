package com.truckie1.app.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.truckie1.app.trips.AddressPackImportPhase
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import java.util.concurrent.CopyOnWriteArrayList

/**
 * One Cancel control for an in-progress pack download.
 *
 * Shown while address import is Running, or while a bridge/toll update
 * download is running. Failed downloads keep Retry. Finished packs stay.
 *
 * Gherkin: features/cancel_pack_downloads.feature
 */
object PackDownloadCancelCatalog {
    const val FLAG_KEY: String = FlagKeys.CANCEL_PACK_DOWNLOADS
    const val DEFAULT_ENABLED: Boolean = true
    const val CANCEL_LABEL: String = "Cancel"
    const val TEST_TAG: String = "pack_download_cancel"
    const val DELETES_FINISHED_PACKS: Boolean = false

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FLAG_KEY)

    fun seedDefault(flags: LocalFeatureFlags) {
        flags.seedIfAbsent(FLAG_KEY, DEFAULT_ENABLED)
    }

    fun shouldShow(
        flags: FeatureFlags?,
        addressPhase: AddressPackImportPhase,
        otherPackDownloadRunning: Boolean,
    ): Boolean {
        if (flags == null || !isEnabled(flags)) return false
        return addressPhase == AddressPackImportPhase.Running || otherPackDownloadRunning
    }

    /** Cancel never uninstalls finished packs. */
    fun installedAfterCancel(installed: Set<String>): Set<String> = installed
}

/**
 * Bridge/toll update download activity so Cancel can show when those packs
 * are fetching and the address pill is idle.
 */
object PackUpdateDownloadActivity {
    @Volatile
    private var running: Boolean = false

    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    fun resetForTests() {
        running = false
        listeners.clear()
    }

    fun isRunning(): Boolean = running

    fun begin() {
        running = true
        notifyListeners()
    }

    fun end() {
        running = false
        notifyListeners()
    }

    fun addListener(listener: () -> Unit): () -> Unit {
        listeners += listener
        return { listeners -= listener }
    }

    private fun notifyListeners() {
        listeners.toList().forEach { it.invoke() }
    }
}

@Composable
fun rememberPackUpdateDownloadRunning(): Boolean {
    var running by remember { mutableStateOf(PackUpdateDownloadActivity.isRunning()) }
    DisposableEffect(Unit) {
        running = PackUpdateDownloadActivity.isRunning()
        val remove = PackUpdateDownloadActivity.addListener {
            running = PackUpdateDownloadActivity.isRunning()
        }
        onDispose { remove() }
    }
    return running
}

@Composable
fun PackDownloadCancelControl(
    addressProgress: AddressPackImportProgress?,
    featureFlags: LocalFeatureFlags?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = rememberAddressPackImportSnapshot(addressProgress)
    val otherRunning = rememberPackUpdateDownloadRunning()
    if (
        !PackDownloadCancelCatalog.shouldShow(
            flags = featureFlags,
            addressPhase = snapshot.phase,
            otherPackDownloadRunning = otherRunning,
        )
    ) {
        return
    }
    TextButton(
        onClick = onCancel,
        modifier = modifier.testTag(PackDownloadCancelCatalog.TEST_TAG),
    ) {
        Text(text = PackDownloadCancelCatalog.CANCEL_LABEL)
    }
}
