package com.truckie1.app.ui

import android.content.Context
import com.truckie1.app.packs.AtomicFiles
import com.truckie1.app.packs.PackAtomicInstallCatalog
import com.truckie1.app.packs.PackFileVerifier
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

    override fun cachedVersion(): String? = readManifestFile()?.optString("version")?.takeIf { it.isNotBlank() }

    override fun refresh(remote: TollRoadPackManifest): TollRoadPackRefreshResult {
        val current = loadActive()
        if (remote.region != region) {
            return TollRoadPackRefreshResult.Failed(
                reason = "Region mismatch: expected $region, got ${remote.region}",
                fallback = current,
            )
        }
        val currentVersion = cachedVersion() ?: current.manifest.version
        if (!TollRoadPackVersions.isNewer(remote.version, currentVersion)) {
            val fromCache = readCache() ?: current.copy(source = TollRoadPackSource.CACHE)
            return TollRoadPackRefreshResult.Unchanged(fromCache)
        }
        val bytes =
            downloader.download(remote).getOrElse { err ->
                return TollRoadPackRefreshResult.Failed(
                    reason = err.message ?: "Download failed",
                    fallback = current,
                )
            }
        val parsed =
            if (atomicInstall) {
                PackFileVerifier.verifyTollPackJson(bytes.toString(Charsets.UTF_8)).getOrElse { err ->
                    return TollRoadPackRefreshResult.Failed(
                        reason = err.message ?: "Toll pack verification failed",
                        fallback = current,
                    )
                }
            } else {
                TollRoadPackJson.parse(bytes.toString(Charsets.UTF_8))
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

    private fun readCache(): TollRoadPack? {
        val manifestFile = readManifestFile() ?: return null
        val version = manifestFile.optString("version").trim()
        if (version.isEmpty()) return null
        val bodyFile = File(cacheDir, PACK_FILE)
        if (!bodyFile.isFile) return null
        val parsed = TollRoadPackJson.parse(bodyFile.readText())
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

    private fun readManifestFile(): JSONObject? {
        val file = File(cacheDir, MANIFEST_FILE)
        if (!file.isFile) return null
        return runCatching { JSONObject(file.readText()) }.getOrNull()
    }

    companion object {
        const val CACHE_DIR_NAME: String = "toll_road_packs"
        const val MANIFEST_FILE: String = "manifest.json"
        const val PACK_FILE: String = "pack.json"
    }
}
