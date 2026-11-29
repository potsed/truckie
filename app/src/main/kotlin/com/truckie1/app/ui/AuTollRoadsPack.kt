package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys

/**
 * Public AU toll-roads JSON pack — Truckie source pack for Allow-some / costing
 * (ATNA-131).
 *
 * Gherkin: features/au_toll_roads_pack.feature
 * Spec: docs/au-toll-roads-pack.md
 *
 * Fee amounts and admin extras come from **public operator sites** (e.g. Linkt)
 * and TMR inventory — cite `source{name,url,retrievedAt}` on every fee.
 * Local-first: [CachedTollRoadPackRepository.loadActive] never networks;
 * [CachedTollRoadPackRepository.refresh] downloads only when remote is newer.
 */
object AuTollRoadsPack {
    const val FLAG_KEY: String = FlagKeys.AU_TOLL_ROADS_PACK

    /** Ship / select-user default after ATNA-131. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    const val BOOTSTRAP_VERSION: String = "0.1.0-sample"
    const val REMOTE_VERSION: String = "0.1.0"
    const val REGION: String = "AU"
    /** One national pack id — never split SEQ/Toowoomba/state into separate packs. */
    const val PACK_ID: String = "au-toll-roads"
    const val ASSET_PATH: String = TollRoadPackJson.ASSET_PATH

    const val REPO_URL: String = "https://github.com/potsed/truckie"

    /**
     * GitHub Release asset URL for a published pack (upgrade path).
     * Bootstrap `-sample` ships in APK until a Release is attached.
     */
    const val DOWNLOAD_URL: String =
        "$REPO_URL/releases/download/toll-pack-v$REMOTE_VERSION/" +
            "au-toll-roads-$REMOTE_VERSION.json"

    const val SCHEMA_NOTE: String =
        "One national AU JSON pack (not per-region). Envelope: manifest + " +
            "operators[].adminFees + roads[] with positions/tollPoints/fees. " +
            "Required fee provenance source{name,url,retrievedAt} from public " +
            "operator sites (Linkt) / TMR / Wikipedia inventory. Video matching " +
            "applies when electronic tag is not detected. Prefer null over inventing."

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.AU_TOLL_ROADS_PACK)

    fun bootstrapManifest(): TollRoadPackManifest = TollRoadPackManifest(
        region = REGION,
        pack = PACK_ID,
        version = BOOTSTRAP_VERSION,
        downloadUrl = null,
    )

    fun remoteManifest(): TollRoadPackManifest = TollRoadPackManifest(
        region = REGION,
        pack = PACK_ID,
        version = REMOTE_VERSION,
        downloadUrl = DOWNLOAD_URL,
    )

    fun downloaderFor(flags: FeatureFlags): TollRoadPackDownloader =
        if (isEnabled(flags)) {
            UrlTollRoadPackDownloader()
        } else {
            NoOpTollRoadPackDownloader
        }
}
