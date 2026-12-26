package com.truckie1.app.trips

import com.truckie1.app.packs.AtomicFiles
import com.truckie1.app.packs.PackFileVerifier
import java.io.File

/**
 * Gunzip a downloaded address pack or tile, verifying when atomic install is on.
 *
 * Kept off [CachedAddressPackRepository] so that class stays within the detekt
 * LargeClass budget. Gherkin: features/tiled_address_pack_import.feature
 */
internal object AddressPackInflate {
    fun gunzipVerified(
        downloaded: File,
        jsonFile: File,
        atomicInstall: Boolean,
        tileEnvelope: Boolean = false,
    ): Result<File> {
        if (!atomicInstall) {
            return runCatching {
                UrlAddressPackDownloader.gunzipFile(downloaded, jsonFile)
            }
        }
        val stagedJson = AtomicFiles.stagedSibling(jsonFile)
        return runCatching {
            UrlAddressPackDownloader.gunzipFile(downloaded, stagedJson)
            verifyInflated(stagedJson, tileEnvelope).getOrThrow()
            if (!AtomicFiles.replace(stagedJson, jsonFile)) {
                stagedJson.delete()
                error("Atomic promote failed for inflated JSON")
            }
            jsonFile
        }.onFailure { stagedJson.delete() }
    }

    private fun verifyInflated(
        stagedJson: File,
        tileEnvelope: Boolean,
    ): Result<Unit> {
        if (stagedJson.length() == 0L) {
            return Result.failure(IllegalStateException("Inflated address pack empty"))
        }
        if (stagedJson.length() > AddressPackSqliteStore.IN_MEMORY_MERGE_LIMIT_BYTES) {
            return Result.success(Unit)
        }
        return if (tileEnvelope) {
            PackFileVerifier.verifyAddressTileJson(stagedJson.readText())
        } else {
            PackFileVerifier.verifyAddressPackJson(stagedJson.readText()).map { }
        }
    }
}
