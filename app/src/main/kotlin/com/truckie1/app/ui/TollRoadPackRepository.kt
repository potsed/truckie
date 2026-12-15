package com.truckie1.app.ui

import android.content.Context
import com.truckie1.app.packs.AtomicFiles
import com.truckie1.app.packs.PackAtomicInstallCatalog
import com.truckie1.app.packs.PackFileVerifier
import com.truckie1.app.packs.PackManifestRead
import com.truckie1.app.packs.PackManifestReader
import com.truckie1.app.packs.PackReadyCompleteCatalog
import org.json.JSONObject
import java.io.File

/**
 * Loads AU toll-road packs — **local-first** (ATNA-131).
 *
 * - [loadActive] never hits the network: versioned on-device cache, or seeds
 *   from the bundled national AU sample asset when empty / bootstrap advances.
 * - [refresh] downloads only when [TollRoadPackVersions.isNewer] says the
 *   remote manifest is newer than the cached stamp.
 *
 * Gherkin: features/au_toll_roads_pack.feature
 */
interface TollRoadPackRepository {
    fun loadActive(): TollRoadPack

    fun cachedVersion(): String?

    fun refresh(remote: TollRoadPackManifest): TollRoadPackRefreshResult
}

class CachedTollRoadPackRepository(
    private val context: Context,
    private val downloader: TollRoadPackDownloader = NoOpTollRoadPackDownloader,
    private val region: String = AuTollRoadsPack.REGION,
    private val bootstrapVersion: String = AuTollRoadsPack.BOOTSTRAP_VERSION,
    private val assetPath: String = AuTollRoadsPack.ASSET_PATH,
    private val cacheDir: File = File(context.filesDir, CACHE_DIR_NAME),
    /** ATNA-187 — atomic stage+replace + JSON/schema verify before promote. */
    private val atomicInstall: Boolean = PackAtomicInstallCatalog.DEFAULT_ENABLED,
    /** ATNA-187 — ready-only-when-complete + honest manifest failure. */
    private val readyComplete: Boolean = PackReadyCompleteCatalog.DEFAULT_ENABLED,
) : TollRoadPackRepository {
    override fun loadActive(): TollRoadPack {
        val cached = readCache()
        if (cached != null) {
            val cachedVersion = cached.manifest.version
            if (cachedVersion.endsWith("-sample") &&
                TollRoadPackVersions.isNewer(bootstrapVersion, cachedVersion)
            ) {
                return seedFromBundled()
            }
            return cached
        }
        return seedFromBundled()
    }

    private fun seedFromBundled(): TollRoadPack {
        val json =
            context.assets
                .open(assetPath)
                .bufferedReader()
                .use { it.readText() }
        val parsed = TollRoadPackJson.parse(json)
        val pack =
            parsed.copy(
                manifest = parsed.manifest.copy(version = bootstrapVersion),
                source = TollRoadPackSource.BUNDLED_SAMPLE,
            )
        writeCache(pack)
        return pack
    }

    override fun cachedVersion(): String? =
        when (val read = readManifest()) {
            is PackManifestRead.Ok -> {
                read.json
                    .optString("version")
                    .trim()
                    .takeIf { it.isNotBlank() }
            }

            else -> {
                null
            }
        }

    /** Test helper — Missing ≠ Unreadable. */
    fun readManifest(): PackManifestRead = PackManifestReader.read(File(cacheDir, MANIFEST_FILE))

    override fun refresh(remote: TollRoadPackManifest): TollRoadPackRefreshResult {
        val current = loadActive()
        refreshPreconditions(remote, current)?.let { return it }
        val currentVersion = cachedVersion() ?: current.manifest.version
        if (!TollRoadPackVersions.isNewer(remote.version, currentVersion)) {
            val fromCache = readCache() ?: current.copy(source = TollRoadPackSource.CACHE)
            return TollRoadPackRefreshResult.Unchanged(fromCache)
        }
        return downloadAndApply(remote, current)
    }

    private fun refreshPreconditions(
        remote: TollRoadPackManifest,
        current: TollRoadPack,
    ): TollRoadPackRefreshResult.Failed? {
        if (remote.region != region) {
            return TollRoadPackRefreshResult.Failed(
                reason = "Region mismatch: expected $region, got ${remote.region}",
                fallback = current,
            )
        }
        if (!readyComplete) return null
        return when (val existing = readManifest()) {
            is PackManifestRead.Unreadable -> {
                TollRoadPackRefreshResult.Failed(existing.reason, current)
            }

            else -> {
                null
            }
        }
    }

    private fun downloadAndApply(
        remote: TollRoadPackManifest,
        current: TollRoadPack,
    ): TollRoadPackRefreshResult {
        val bytes =
            downloader.download(remote).getOrElse { err ->
                return fail(err.message ?: "Download failed", current)
            }
        val parsed = parseRemotePack(bytes) ?: return fail("Toll pack verification failed", current)
        if (readyComplete && parsed.roads.isEmpty()) {
            return fail("Remote toll pack produced no roads", current)
        }
        val updated =
            parsed.copy(
                manifest =
                    parsed.manifest.copy(
                        version = remote.version,
                        downloadUrl = remote.downloadUrl ?: parsed.manifest.downloadUrl,
                    ),
                source = TollRoadPackSource.CACHE,
            )
        writeCache(updated)
        return TollRoadPackRefreshResult.Updated(updated)
    }

    private fun parseRemotePack(bytes: ByteArray): TollRoadPack? {
        val text = bytes.toString(Charsets.UTF_8)
        return if (atomicInstall) {
            PackFileVerifier.verifyTollPackJson(text).getOrNull()
        } else {
            runCatching { TollRoadPackJson.parse(text) }.getOrNull()
        }
    }

    private fun fail(
        reason: String,
        current: TollRoadPack,
    ): TollRoadPackRefreshResult.Failed = TollRoadPackRefreshResult.Failed(reason = reason, fallback = current)

    private fun readCache(): TollRoadPack? {
        val manifestFile =
            when (val read = readManifest()) {
                is PackManifestRead.Ok -> read.json
                is PackManifestRead.Missing -> return null
                is PackManifestRead.Unreadable -> return null
            }
        val version = manifestFile.optString("version").trim()
        if (version.isEmpty()) return null
        val bodyFile = File(cacheDir, PACK_FILE)
        if (!bodyFile.isFile) return null
        val parsed =
            runCatching { TollRoadPackJson.parse(bodyFile.readText()) }.getOrNull()
                ?: return null
        return parsed.copy(
            manifest =
                parsed.manifest.copy(
                    version = version,
                    downloadUrl = manifestFile.optString("downloadUrl").takeIf { it.isNotBlank() },
                ),
            source = TollRoadPackSource.CACHE,
        )
    }

    private fun writeCache(pack: TollRoadPack) {
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val manifestJson =
            JSONObject()
                .put("region", pack.manifest.region)
                .put("pack", pack.manifest.pack)
                .put("version", pack.manifest.version)
                .put("downloadUrl", pack.manifest.downloadUrl)
        val manifestText = manifestJson.toString()
        val bodyText = TollRoadPackJson.toJson(pack)
        if (atomicInstall) {
            PackFileVerifier.verifyCacheManifest(manifestText).getOrThrow()
            PackFileVerifier.verifyTollPackJson(bodyText).getOrThrow()
            AtomicFiles.writeText(File(cacheDir, MANIFEST_FILE), manifestText)
            AtomicFiles.writeText(File(cacheDir, PACK_FILE), bodyText)
        } else {
            File(cacheDir, MANIFEST_FILE).writeText(manifestText)
            File(cacheDir, PACK_FILE).writeText(bodyText)
        }
    }

    companion object {
        const val CACHE_DIR_NAME: String = "toll_road_packs"
        const val MANIFEST_FILE: String = "manifest.json"
        const val PACK_FILE: String = "pack.json"
    }
}
