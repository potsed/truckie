package com.truckie1.app.trips

import android.content.Context
import com.truckie1.app.packs.AtomicFiles
import com.truckie1.app.packs.PackAtomicInstallCatalog
import com.truckie1.app.packs.PackFileVerifier
import com.truckie1.app.packs.PackFreeSpaceCatalog
import com.truckie1.app.packs.PackFreeSpaceGate
import com.truckie1.app.packs.PackManifestRead
import com.truckie1.app.packs.PackManifestReader
import com.truckie1.app.packs.PackReadyCompleteCatalog
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Local-first G-NAF address pack lifecycle (ATNA-111 / ATNA-115 / ATNA-146).
 *
 * - [loadActive] never networks: bundled AU national sample → disk cache.
 * - [refresh] downloads only when remote version is newer (bridges pattern).
 * - AU whole-pack replace **or** G-NAF state-slice merge into the AU cache
 *   (same dataset only — never multi-source blends).
 * - [refreshAllStatePacks] cold-starts every AU full state Release asset.
 *
 * Gherkin: features/owned_au_address_pack.feature
 */
sealed class AddressPackImportEvent {
    data class StateStarted(
        val index: Int,
        val total: Int,
        val state: String,
    ) : AddressPackImportEvent()

    data class StateFinished(
        val index: Int,
        val total: Int,
        val state: String,
        val result: AddressPackRefreshResult,
    ) : AddressPackImportEvent()
}

interface AddressPackRepository {
    fun loadActive(): AddressPack

    fun cachedVersion(): String?

    fun refresh(
        remote: AddressPackManifest,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)? = null,
        onImportRows: ((rowsCommitted: Int) -> Unit)? = null,
    ): AddressPackRefreshResult

    fun refreshAllStatePacks(
        specs: List<OwnedAddressPack.StatePackSpec> = OwnedAddressPack.statePackSpecs(),
        onProgress: ((AddressPackImportEvent) -> Unit)? = null,
    ): List<AddressPackRefreshResult>

    fun refreshTile(
        spec: AddressTileSpec,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)? = null,
        onImportRows: ((rowsCommitted: Int) -> Unit)? = null,
    ): AddressPackRefreshResult = AddressPackRefreshResult.Failed(
        reason = "Tile refresh is not supported",
        fallback = loadActive(),
    )
}

sealed class AddressPackRefreshResult {
    data class Updated(
        val pack: AddressPack,
    ) : AddressPackRefreshResult()

    data class Unchanged(
        val pack: AddressPack,
    ) : AddressPackRefreshResult()

    data class Failed(
        val reason: String,
        val fallback: AddressPack,
    ) : AddressPackRefreshResult()
}

fun interface AddressPackDownloader {
    fun download(manifest: AddressPackManifest): Result<ByteArray>
}

object NoOpAddressPackDownloader : AddressPackDownloader {
    override fun download(manifest: AddressPackManifest): Result<ByteArray> {
        val reason = IllegalStateException("No remote address pack host configured")
        return Result.failure(reason)
    }
}

class UrlAddressPackDownloader(
    /**
     * Optional test double that returns a full body. When set without
     * [openStreamRaw], downloads wrap those bytes; production leaves both null
     * and streams HTTPS bodies directly.
     */
    private val openStream: ((String) -> ByteArray)? = null,
    private val openStreamRaw: ((String) -> java.io.InputStream)? = null,
    private val connectTimeoutMs: Int = AddressPackDownloadPolicy.CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = AddressPackDownloadPolicy.READ_TIMEOUT_MS,
    private val stallTimeoutMs: Long = AddressPackDownloadPolicy.STALL_TIMEOUT_MS,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) : AddressPackDownloader {
    private fun streamFor(url: String): java.io.InputStream {
        openStreamRaw?.let { return it(url) }
        openStream?.let { return java.io.ByteArrayInputStream(it(url)) }
        return openHttpStream(url)
    }

    /**
     * Production HTTPS path with connect/read timeouts (ATNA-173).
     * [java.net.URL.openStream] has neither — a stalled CDN hung the badge.
     */
    private fun openHttpStream(url: String): java.io.InputStream {
        val connection =
            (
                java.net.URI
                    .create(url)
                    .toURL()
                    .openConnection()
                    as java.net.HttpURLConnection
                ).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
        val code = connection.responseCode
        if (code !in 200..299) {
            connection.disconnect()
            throw java.io.IOException("Address pack HTTP $code for $url")
        }
        return object : java.io.FilterInputStream(connection.inputStream) {
            override fun close() {
                try {
                    super.close()
                } finally {
                    connection.disconnect()
                }
            }
        }
    }

    override fun download(manifest: AddressPackManifest): Result<ByteArray> {
        val url = requireHttpsUrl(manifest).getOrElse { return Result.failure(it) }
        return runCatching {
            val raw =
                streamFor(url).use { input ->
                    readAllBytesWithStallWatchdog(input)
                }
            maybeGunzip(raw, url)
        }
    }

    /**
     * Stream a Release asset to [dest] without buffering the whole body in RAM
     * (full NSW/VIC/QLD `.json.gz` packs are 100–250 MiB compressed).
     * Optional [onBytes] reports cumulative bytes written for badge progress.
     * Fails on connect/read timeout or [AddressPackDownloadPolicy] stall watchdog.
     */
    fun downloadToFile(
        manifest: AddressPackManifest,
        dest: File,
        onBytes: ((downloaded: Long) -> Unit)? = null,
        atomicInstall: Boolean = PackAtomicInstallCatalog.DEFAULT_ENABLED,
    ): Result<File> {
        val url = requireHttpsUrl(manifest).getOrElse { return Result.failure(it) }
        return runCatching {
            dest.parentFile?.mkdirs()
            val writeTarget = prepareDownloadTarget(dest, atomicInstall)
            try {
                streamToFile(url, writeTarget, onBytes)
                promoteDownloadIfNeeded(writeTarget, dest, atomicInstall)
                dest
            } catch (err: java.io.IOException) {
                cleanupFailedDownload(dest, writeTarget, atomicInstall)
                throw err
            } catch (err: IllegalStateException) {
                cleanupFailedDownload(dest, writeTarget, atomicInstall)
                throw err
            }
        }
    }

    private fun prepareDownloadTarget(
        dest: File,
        atomicInstall: Boolean,
    ): File = if (atomicInstall) {
        AtomicFiles.stagedSibling(dest).also { staged ->
            if (staged.exists()) staged.delete()
        }
    } else {
        if (dest.exists()) dest.delete()
        dest
    }

    private fun streamToFile(
        url: String,
        writeTarget: File,
        onBytes: ((downloaded: Long) -> Unit)?,
    ) {
        streamFor(url).use { input ->
            writeTarget.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                var downloaded = 0L
                var lastProgressAt = clockMs()
                while (true) {
                    AddressPackDownloadPolicy.checkStall(
                        lastProgressAtMs = lastProgressAt,
                        nowMs = clockMs(),
                        stallTimeoutMs = stallTimeoutMs,
                    )
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    output.write(buffer, 0, read)
                    downloaded += read
                    lastProgressAt = clockMs()
                    onBytes?.invoke(downloaded)
                }
            }
        }
    }

    private fun promoteDownloadIfNeeded(
        writeTarget: File,
        dest: File,
        atomicInstall: Boolean,
    ) {
        if (!atomicInstall) return
        if (!AtomicFiles.replace(writeTarget, dest)) {
            writeTarget.delete()
            error("Atomic promote failed for ${dest.name}")
        }
    }

    private fun cleanupFailedDownload(
        dest: File,
        writeTarget: File,
        atomicInstall: Boolean,
    ) {
        if (!atomicInstall) return
        AtomicFiles.stagedSibling(dest).delete()
        if (writeTarget !== dest) writeTarget.delete()
    }

    private fun readAllBytesWithStallWatchdog(input: java.io.InputStream): ByteArray {
        val buffer = ByteArray(64 * 1024)
        val out = java.io.ByteArrayOutputStream()
        var lastProgressAt = clockMs()
        while (true) {
            AddressPackDownloadPolicy.checkStall(
                lastProgressAtMs = lastProgressAt,
                nowMs = clockMs(),
                stallTimeoutMs = stallTimeoutMs,
            )
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            out.write(buffer, 0, read)
            lastProgressAt = clockMs()
        }
        return out.toByteArray()
    }

    companion object {
        fun requireHttpsUrl(manifest: AddressPackManifest): Result<String> {
            val url = manifest.downloadUrl?.trim().orEmpty()
            if (url.isEmpty()) {
                return Result.failure(IllegalStateException("Address pack downloadUrl missing"))
            }
            if (!url.startsWith("https://")) {
                return Result.failure(IllegalStateException("Address pack URL must be HTTPS"))
            }
            return Result.success(url)
        }

        /**
         * Inflate gzip payloads (ATNA-146 `.json.gz` Release assets).
         * Uses gzip magic bytes only so already-inflated JSON is never
         * double-decompressed when the catalog URL ends in `.gz`.
         */
        fun maybeGunzip(
            raw: ByteArray,
            url: String = "",
        ): ByteArray {
            val magicGzip =
                raw.size >= 2 &&
                    raw[0] == 0x1f.toByte() &&
                    raw[1] == 0x8b.toByte()
            if (!magicGzip) return raw
            return GZIPInputStream(ByteArrayInputStream(raw)).use { it.readBytes() }
        }

        /** Stream-gunzip [src] into [dest] (full AU state packs). */
        fun gunzipFile(
            src: File,
            dest: File,
        ): File {
            if (dest.exists()) dest.delete()
            dest.parentFile?.mkdirs()
            val magic =
                src.inputStream().use { input ->
                    val header = ByteArray(2)
                    val read = input.read(header)
                    read == 2 && header[0] == 0x1f.toByte() && header[1] == 0x8b.toByte()
                }
            if (!magic) {
                src.copyTo(dest, overwrite = true)
                return dest
            }
            GZIPInputStream(src.inputStream().buffered()).use { gis ->
                dest.outputStream().buffered().use { out -> gis.copyTo(out, bufferSize = 64 * 1024) }
            }
            return dest
        }
    }
}

class FixedPayloadAddressPackDownloader(
    private val payload: ByteArray,
) : AddressPackDownloader {
    override fun download(manifest: AddressPackManifest): Result<ByteArray> = Result.success(payload)
}

object AddressPackVersions {
    fun isNewer(
        candidate: String,
        current: String,
    ): Boolean {
        val candidateSample = candidate.trim().endsWith("-sample")
        val currentSample = current.trim().endsWith("-sample")
        if (currentSample && !candidateSample) return true
        if (!currentSample && candidateSample) return false
        val a = parse(candidate)
        val b = parse(current)
        if (a != null && b != null) {
            for (i in 0 until maxOf(a.size, b.size)) {
                val av = a.getOrElse(i) { 0 }
                val bv = b.getOrElse(i) { 0 }
                if (av != bv) return av > bv
            }
            return false
        }
        return candidate > current
    }

    private fun parse(version: String): List<Int>? {
        val numeric = version.trim().substringBefore('-')
        val parts = numeric.split('.')
        if (parts.isEmpty()) return null
        return parts.map { it.toIntOrNull() ?: return null }
    }
}

class CachedAddressPackRepository(
    private val context: Context,
    private val downloader: AddressPackDownloader = NoOpAddressPackDownloader,
    private val region: String = OwnedAddressPack.REGION,
    private val bootstrapVersion: String = OwnedAddressPack.BOOTSTRAP_VERSION,
    private val assetPath: String = OwnedAddressPack.ASSET_PATH,
    private val cacheDir: File = File(context.filesDir, CACHE_DIR_NAME),
    private val sqliteStoreFactory: () -> AddressPackSqliteStore = {
        AddressPackSqliteStore.open(context)
    },
    /**
     * Project Butter — fired when SQLite import commits a chunk checkpoint
     * (rows within the current state). Used for CabView / notification progress
     * during long post-download imports.
     */
    private val onSqliteCheckpoint: ((state: String, rowsCommitted: Int) -> Unit)? = null,
    /** ATNA-187 — atomic stage+replace + JSON/schema verify before promote. */
    private val atomicInstall: Boolean = PackAtomicInstallCatalog.DEFAULT_ENABLED,
    /** ATNA-187 — ready-only-when-complete + honest manifest failure. */
    private val readyComplete: Boolean = PackReadyCompleteCatalog.DEFAULT_ENABLED,
    /** ATNA-187 — refuse download when usable space is under 1.3× expected size. */
    private val freeSpaceEnabled: Boolean = PackFreeSpaceCatalog.DEFAULT_ENABLED,
    /** Injectable for unit tests — defaults to filesDir usable space. */
    private val usableBytes: () -> Long = { context.filesDir.usableSpace },
) : AddressPackRepository {
    private fun sqliteStore(): AddressPackSqliteStore = sqliteStoreFactory()

    /**
     * Pre-download free-space gate (ATNA-187 PR3).
     * Uses [OwnedAddressPack.expectedCompressedBytesFor] when known; skips when unknown.
     */
    private fun refuseIfInsufficientSpace(
        remoteRegion: String,
        current: AddressPack,
    ): AddressPackRefreshResult.Failed? {
        val expected = OwnedAddressPack.expectedCompressedBytesFor(remoteRegion) ?: return null
        return when (
            val decision =
                PackFreeSpaceGate.check(
                    expectedBytes = expected,
                    usableBytes = usableBytes(),
                    enabled = freeSpaceEnabled,
                )
        ) {
            PackFreeSpaceGate.Decision.Allow -> {
                null
            }

            is PackFreeSpaceGate.Decision.Refuse -> {
                AddressPackRefreshResult.Failed(reason = decision.reason, fallback = current)
            }
        }
    }

    private fun importState(
        state: String,
        version: String,
        input: java.io.InputStream,
        onImportRows: ((rowsCommitted: Int) -> Unit)? = null,
    ): Int = sqliteStore().importStateJson(
        state = state,
        version = version,
        input = input,
        onCheckpoint = { rows ->
            onImportRows?.invoke(rows)
            onSqliteCheckpoint?.invoke(state, rows)
        },
    )

    private fun importState(
        state: String,
        version: String,
        json: ByteArray,
        onImportRows: ((rowsCommitted: Int) -> Unit)? = null,
    ): Int = importState(
        state = state,
        version = version,
        input = java.io.ByteArrayInputStream(json),
        onImportRows = onImportRows,
    )

    override fun loadActive(): AddressPack {
        val cached = readCache()
        if (cached != null) {
            val cachedVersion = cached.manifest.version
            if (cachedVersion.endsWith("-sample") &&
                AddressPackVersions.isNewer(bootstrapVersion, cachedVersion)
            ) {
                return seedFromBundled()
            }
            return cached
        }
        return seedFromBundled()
    }

    private fun seedFromBundled(): AddressPack {
        val json =
            context.assets
                .open(assetPath)
                .bufferedReader()
                .use { it.readText() }
        val parsed = AddressPackJson.parse(json)
        val pack =
            parsed.copy(
                manifest = parsed.manifest.copy(version = bootstrapVersion),
                source = AddressPackSource.BUNDLED_SAMPLE,
            )
        if (pack.addresses.isNotEmpty()) {
            writeCache(pack)
        }
        return pack
    }

    override fun cachedVersion(): String? = when (val read = readManifest()) {
        is PackManifestRead.Ok -> {
            read.json
                .optString("version")
                .trim()
                .takeIf { it.isNotBlank() }
        }

        is PackManifestRead.Missing -> {
            null
        }

        is PackManifestRead.Unreadable -> {
            null
        }
    }

    override fun refresh(
        remote: AddressPackManifest,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
        onImportRows: ((rowsCommitted: Int) -> Unit)?,
    ): AddressPackRefreshResult {
        val current = loadActive()
        val remoteRegion = remote.region.trim().uppercase()
        if (!OwnedAddressPack.isValidPackRegion(remoteRegion)) {
            return AddressPackRefreshResult.Failed(
                reason = "Unsupported address pack region: ${remote.region}",
                fallback = current,
            )
        }
        val isStateSlice = remoteRegion != OwnedAddressPack.REGION
        if (!isStateSlice && remoteRegion != region.uppercase()) {
            return AddressPackRefreshResult.Failed(
                reason = "Region mismatch: expected $region, got ${remote.region}",
                fallback = current,
            )
        }
        val currentVersion = cachedVersion() ?: current.manifest.version
        // Whole-AU replace: skip when remote is not newer than the AU envelope.
        if (!isStateSlice && !AddressPackVersions.isNewer(remote.version, currentVersion)) {
            val fromCache = readCache() ?: current.copy(source = AddressPackSource.CACHE)
            return AddressPackRefreshResult.Unchanged(fromCache)
        }
        // State slices: compare against that state's on-disk snapshot version
        // (ATNA-146 refreshAllStatePacks). Do not gate on the AU envelope —
        // after the first state merges to 1.0.0, other states must still fetch.
        if (isStateSlice) {
            val stateVersion = readStateSliceVersion(remoteRegion)
            if (stateVersion != null &&
                !AddressPackVersions.isNewer(remote.version, stateVersion) &&
                !stateVersion.endsWith("-sample")
            ) {
                val fromCache = readCache() ?: current.copy(source = AddressPackSource.CACHE)
                return AddressPackRefreshResult.Unchanged(fromCache)
            }
        }
        // ATNA-187 PR3: refuse before any download when free space < 1.3× expected.
        refuseIfInsufficientSpace(remoteRegion, current)?.let { return it }
        // Full AU state packs: stream to disk → gunzip → SQLite (never hold
        // NSW/VIC/QLD bodies as one ByteArray — phone OOM risk).
        if (isStateSlice && downloader is UrlAddressPackDownloader) {
            return refreshStateSliceStreaming(
                remote = remote,
                remoteRegion = remoteRegion,
                current = current,
                onDownloadBytes = onDownloadBytes,
                onImportRows = onImportRows,
            )
        }
        val bytes =
            downloader.download(remote).getOrElse { err ->
                return AddressPackRefreshResult.Failed(
                    reason = err.message ?: "Download failed",
                    fallback = current,
                )
            }
        onDownloadBytes?.invoke(bytes.size.toLong())
        val inflated =
            UrlAddressPackDownloader.maybeGunzip(
                bytes,
                remote.downloadUrl.orEmpty(),
            )
        if (isStateSlice && inflated.size > AddressPackSqliteStore.IN_MEMORY_MERGE_LIMIT_BYTES) {
            return importLargeStateSlice(
                remote = remote,
                remoteRegion = remoteRegion,
                current = current,
                inflated = inflated,
                onImportRows = onImportRows,
            )
        }
        val verified =
            if (atomicInstall) {
                PackFileVerifier.verifyAddressPackJson(inflated.toString(Charsets.UTF_8)).getOrElse { err ->
                    return AddressPackRefreshResult.Failed(
                        reason = err.message ?: "Address pack verification failed",
                        fallback = current,
                    )
                }
            } else {
                AddressPackJson.parse(inflated.toString(Charsets.UTF_8))
            }
        val remotePack =
            verified.copy(
                manifest = remote.copy(region = remoteRegion),
                source = AddressPackSource.CACHE,
            )
        if (isStateSlice) {
            writeStateSlice(remotePack)
            // Small fixtures also land in SQLite so autocomplete uses one index.
            val imported =
                runCatching {
                    importState(
                        state = remoteRegion,
                        version = remote.version,
                        json = inflated,
                        onImportRows = onImportRows,
                    )
                }
            if (readyComplete) {
                val count =
                    imported.getOrElse { err ->
                        return AddressPackRefreshResult.Failed(
                            reason = err.message ?: "SQLite import failed",
                            fallback = current,
                        )
                    }
                writeStateSliceVersion(remoteRegion, remote.version, count)
            } else {
                imported.getOrNull()
                writeStateSliceVersion(remoteRegion, remote.version, remotePack.addresses.size)
            }
        }
        val toStore =
            if (isStateSlice) {
                AddressPackMerge.mergeStateSlice(current, remotePack)
            } else {
                remotePack.copy(
                    manifest = remote.copy(region = OwnedAddressPack.REGION),
                    source = AddressPackSource.CACHE,
                )
            }
        writeCache(toStore)
        return AddressPackRefreshResult.Updated(toStore)
    }

    private fun refreshStateSliceStreaming(
        remote: AddressPackManifest,
        remoteRegion: String,
        current: AddressPack,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)? = null,
        onImportRows: ((rowsCommitted: Int) -> Unit)? = null,
    ): AddressPackRefreshResult {
        val urlDownloader = downloader as UrlAddressPackDownloader
        val downloadDir = File(cacheDir, DOWNLOADS_DIR_NAME)
        val gzFile = File(downloadDir, "${remoteRegion.lowercase()}-${remote.version}.json.gz")
        val jsonFile = File(downloadDir, "${remoteRegion.lowercase()}-${remote.version}.json")
        return runCatching {
            val downloaded =
                urlDownloader
                    .downloadToFile(
                        manifest = remote,
                        dest = gzFile,
                        onBytes = onDownloadBytes,
                        atomicInstall = atomicInstall,
                    ).getOrThrow()
            // Snap badge bytes once the HTTP stream ends (ATNA-173).
            onDownloadBytes?.invoke(downloaded.length())
            val inflate = inflateStateSlice(downloaded, jsonFile).getOrThrow()
            val imported =
                inflate.inputStream().buffered().use { input ->
                    importState(
                        state = remoteRegion,
                        version = remote.version,
                        input = input,
                        onImportRows = onImportRows,
                    )
                }
            if (atomicInstall) {
                PackFileVerifier
                    .verifySqliteHeader(context.getDatabasePath(AddressPackSqliteStore.DB_NAME))
                    .getOrThrow()
            }
            runCatching { inflate.delete() }
            val bumped = bumpStateSliceCache(current, remote)
            writeCache(bumped)
            writeStateSliceVersion(remoteRegion, remote.version, imported)
            AddressPackRefreshResult.Updated(bumped) as AddressPackRefreshResult
        }.getOrElse { err ->
            failedRefresh(err.message ?: "State pack refresh failed", current)
        }
    }

    private fun failedRefresh(
        reason: String,
        current: AddressPack,
    ): AddressPackRefreshResult.Failed = AddressPackRefreshResult.Failed(reason = reason, fallback = current)

    /** Gunzip [downloaded] into [jsonFile], verifying when [atomicInstall] is on. */
    private fun inflateStateSlice(
        downloaded: File,
        jsonFile: File,
    ): Result<File> {
        if (!atomicInstall) {
            return runCatching {
                UrlAddressPackDownloader.gunzipFile(downloaded, jsonFile)
            }
        }
        val stagedJson = AtomicFiles.stagedSibling(jsonFile)
        return runCatching {
            UrlAddressPackDownloader.gunzipFile(downloaded, stagedJson)
            verifyInflatedStateSlice(stagedJson).getOrThrow()
            if (!AtomicFiles.replace(stagedJson, jsonFile)) {
                stagedJson.delete()
                error("Atomic promote failed for inflated JSON")
            }
            jsonFile
        }.onFailure { stagedJson.delete() }
    }

    private fun verifyInflatedStateSlice(stagedJson: File): Result<Unit> {
        if (stagedJson.length() == 0L) {
            return Result.failure(IllegalStateException("Inflated address pack empty"))
        }
        if (stagedJson.length() > AddressPackSqliteStore.IN_MEMORY_MERGE_LIMIT_BYTES) {
            return Result.success(Unit)
        }
        return PackFileVerifier.verifyAddressPackJson(stagedJson.readText()).map { }
    }

    private fun bumpStateSliceCache(
        current: AddressPack,
        remote: AddressPackManifest,
    ): AddressPack = current.copy(
        manifest =
        current.manifest.copy(
            region = OwnedAddressPack.REGION,
            version = remote.version,
            recordCount = current.addresses.size,
            downloadUrl = remote.downloadUrl ?: current.manifest.downloadUrl,
            source = remote.source,
            generatedAt = remote.generatedAt,
        ),
        source = AddressPackSource.CACHE,
    )

    private fun importLargeStateSlice(
        remote: AddressPackManifest,
        remoteRegion: String,
        current: AddressPack,
        inflated: ByteArray,
        onImportRows: ((rowsCommitted: Int) -> Unit)? = null,
    ): AddressPackRefreshResult {
        val imported =
            runCatching {
                importState(
                    state = remoteRegion,
                    version = remote.version,
                    json = inflated,
                    onImportRows = onImportRows,
                )
            }.getOrElse { err ->
                return AddressPackRefreshResult.Failed(
                    reason = err.message ?: "SQLite import failed",
                    fallback = current,
                )
            }
        val bumped =
            current.copy(
                manifest =
                current.manifest.copy(
                    region = OwnedAddressPack.REGION,
                    version = remote.version,
                    recordCount = current.addresses.size,
                    downloadUrl = remote.downloadUrl ?: current.manifest.downloadUrl,
                    source = remote.source,
                    generatedAt = remote.generatedAt,
                ),
                source = AddressPackSource.CACHE,
            )
        writeCache(bumped)
        writeStateSliceVersion(remoteRegion, remote.version, imported)
        return AddressPackRefreshResult.Updated(bumped)
    }

    override fun refreshTile(
        spec: AddressTileSpec,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
        onImportRows: ((rowsCommitted: Int) -> Unit)?,
    ): AddressPackRefreshResult {
        val current = loadActive()
        val existing = runCatching { sqliteStore().tileVersion(spec.tileId) }.getOrNull()
        if (existing != null && existing == spec.version) {
            return AddressPackRefreshResult.Unchanged(current)
        }
        refuseIfLowSpace(spec)?.let { reason ->
            return failedRefresh(reason, current)
        }
        val urlDownloader = downloader as? UrlAddressPackDownloader
            ?: return failedRefresh("Tile download requires HTTPS downloader", current)
        return downloadAndImportTile(
            spec = spec,
            current = current,
            urlDownloader = urlDownloader,
            onDownloadBytes = onDownloadBytes,
            onImportRows = onImportRows,
        )
    }

    private fun refuseIfLowSpace(spec: AddressTileSpec): String? {
        val expected = spec.bytes ?: return null
        if (!freeSpaceEnabled) return null
        val decision = PackFreeSpaceGate.check(
            expectedBytes = expected,
            usableBytes = usableBytes(),
        )
        return (decision as? PackFreeSpaceGate.Decision.Refuse)?.reason
    }

    private fun downloadAndImportTile(
        spec: AddressTileSpec,
        current: AddressPack,
        urlDownloader: UrlAddressPackDownloader,
        onDownloadBytes: ((bytesDownloaded: Long) -> Unit)?,
        onImportRows: ((rowsCommitted: Int) -> Unit)?,
    ): AddressPackRefreshResult {
        val downloadDir = File(cacheDir, DOWNLOADS_DIR_NAME)
        val gzFile = File(downloadDir, "${spec.tileId}-${spec.version}.json.gz")
        val jsonFile = File(downloadDir, "${spec.tileId}-${spec.version}.json")
        return runCatching {
            val downloaded = urlDownloader.downloadToFile(
                manifest = tileDownloadManifest(spec),
                dest = gzFile,
                onBytes = onDownloadBytes,
                atomicInstall = atomicInstall,
            ).getOrThrow()
            onDownloadBytes?.invoke(downloaded.length())
            importVerifiedTile(spec, downloaded, jsonFile, onImportRows)
            AddressPackRefreshResult.Updated(current)
        }.getOrElse { err ->
            failedRefresh(err.message ?: "Tile refresh failed", current)
        }
    }

    private fun importVerifiedTile(
        spec: AddressTileSpec,
        downloaded: File,
        jsonFile: File,
        onImportRows: ((rowsCommitted: Int) -> Unit)?,
    ) {
        if (!AddressTileIntegrity.matches(downloaded, spec.sha256)) {
            downloaded.delete()
            error("Tile hash mismatch for ${spec.tileId}")
        }
        val inflate = inflateStateSlice(downloaded, jsonFile).getOrThrow()
        val imported = inflate.inputStream().buffered().use { input ->
            sqliteStore().importTileJson(
                tileId = spec.tileId,
                version = spec.version,
                input = input,
                onCheckpoint = onImportRows,
            )
        }
        if (imported <= 0 && spec.recordCount > 0) {
            error("Tile import wrote 0 rows for ${spec.tileId}")
        }
        runCatching { inflate.delete() }
        runCatching { downloaded.delete() }
    }

    private fun tileDownloadManifest(spec: AddressTileSpec): AddressPackManifest = AddressPackManifest(
        region = OwnedAddressPack.REGION,
        version = spec.version,
        generatedAt = "2026-12-04",
        source = AddressSource(
            name = "Geoscape G-NAF",
            url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
            retrievedAt = "2026-12-04",
        ),
        recordCount = spec.recordCount,
        schemaVersion = AddressPackManifest.SCHEMA_VERSION,
        downloadUrl = spec.url,
    )

    /**
     * Cold-start refresh of every AU full G-NAF state Release asset (ATNA-146).
     * One G-NAF path only — merges each state slice into the AU cache.
     * Optional [onProgress] reports per-state start/finish for CabView UI.
     */
    override fun refreshAllStatePacks(
        specs: List<OwnedAddressPack.StatePackSpec>,
        onProgress: ((AddressPackImportEvent) -> Unit)?,
    ): List<AddressPackRefreshResult> {
        val results = ArrayList<AddressPackRefreshResult>(specs.size)
        specs.forEachIndexed { index, spec ->
            onProgress?.invoke(
                AddressPackImportEvent.StateStarted(
                    index = index,
                    total = specs.size,
                    state = spec.state,
                ),
            )
            val result = refresh(spec.toManifest(), onDownloadBytes = null)
            results += result
            onProgress?.invoke(
                AddressPackImportEvent.StateFinished(
                    index = index,
                    total = specs.size,
                    state = spec.state,
                    result = result,
                ),
            )
            // Fail-fast so CabView Retry can re-run remaining states cleanly.
            if (result is AddressPackRefreshResult.Failed) {
                return results
            }
        }
        return results
    }

    private fun readCache(): AddressPack? {
        val manifestObj = readManifestFile() ?: return null
        val version = manifestObj.optString("version").trim()
        if (version.isEmpty()) return null
        val bodyFile = File(cacheDir, ADDRESSES_FILE)
        if (!bodyFile.isFile) return null
        val pack = AddressPackJson.parse(bodyFile.readText())
        return pack.copy(
            manifest =
            pack.manifest.copy(
                version = version,
                region = manifestObj.optString("region").trim().ifBlank { region },
                downloadUrl = manifestObj.optString("downloadUrl").takeIf { it.isNotBlank() },
            ),
            source = AddressPackSource.CACHE,
        )
    }

    private fun writeCache(pack: AddressPack) {
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val manifestJson =
            JSONObject()
                .put("region", pack.manifest.region)
                .put("version", pack.manifest.version)
                .put("downloadUrl", pack.manifest.downloadUrl)
        val manifestText = manifestJson.toString()
        val bodyText = AddressPackJson.stringify(pack)
        if (atomicInstall) {
            PackFileVerifier.verifyCacheManifest(manifestText).getOrThrow()
            PackFileVerifier.verifyAddressPackJson(bodyText).getOrThrow()
            AtomicFiles.writeText(File(cacheDir, MANIFEST_FILE), manifestText)
            AtomicFiles.writeText(File(cacheDir, ADDRESSES_FILE), bodyText)
        } else {
            File(cacheDir, MANIFEST_FILE).writeText(manifestText)
            File(cacheDir, ADDRESSES_FILE).writeText(bodyText)
        }
    }

    private fun writeStateSlice(pack: AddressPack) {
        val state =
            pack.manifest.region
                .trim()
                .uppercase()
        val stateDir = File(cacheDir, STATES_DIR_NAME)
        if (!stateDir.exists()) stateDir.mkdirs()
        val body = AddressPackJson.stringify(pack)
        val target = File(stateDir, "${state.lowercase()}.json")
        if (atomicInstall) {
            PackFileVerifier.verifyAddressPackJson(body).getOrThrow()
            AtomicFiles.writeText(target, body)
        } else {
            target.writeText(body)
        }
    }

    private fun readStateSliceVersion(state: String): String? {
        runCatching { sqliteStore().stateVersion(state) }.getOrNull()?.let { return it }
        val meta = File(File(cacheDir, STATES_DIR_NAME), "${state.lowercase()}.meta.json")
        if (meta.isFile) {
            return runCatching {
                JSONObject(meta.readText()).optString("version").trim().takeIf { it.isNotEmpty() }
            }.getOrNull()
        }
        val file = File(File(cacheDir, STATES_DIR_NAME), "${state.lowercase()}.json")
        if (!file.isFile) return null
        // Avoid parsing multi-hundred-MiB state JSON just for the version stamp.
        if (file.length() > AddressPackSqliteStore.IN_MEMORY_MERGE_LIMIT_BYTES) return null
        return runCatching {
            JSONObject(file.readText())
                .getJSONObject("manifest")
                .optString("version")
                .trim()
                .takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun writeStateSliceVersion(
        state: String,
        version: String,
        recordCount: Int,
    ) {
        val stateDir = File(cacheDir, STATES_DIR_NAME)
        if (!stateDir.exists()) stateDir.mkdirs()
        val meta =
            JSONObject()
                .put("state", state.uppercase())
                .put("version", version)
                .put("recordCount", recordCount)
        val text = meta.toString()
        val target = File(stateDir, "${state.lowercase()}.meta.json")
        if (atomicInstall) {
            PackFileVerifier.verifyCacheManifest(text).getOrThrow()
            AtomicFiles.writeText(target, text)
        } else {
            target.writeText(text)
        }
    }

    /** Test / readiness helper — Missing ≠ Unreadable when [readyComplete]. */
    fun readManifest(): PackManifestRead = PackManifestReader.read(File(cacheDir, MANIFEST_FILE))

    private fun readManifestFile(): JSONObject? = when (val read = readManifest()) {
        is PackManifestRead.Ok -> {
            read.json
        }

        is PackManifestRead.Missing -> {
            null
        }

        is PackManifestRead.Unreadable -> {
            if (readyComplete) null else null
        }
    }

    companion object {
        const val CACHE_DIR_NAME: String = "address_packs"
        const val MANIFEST_FILE: String = "manifest.json"
        const val ADDRESSES_FILE: String = "addresses.json"
        const val STATES_DIR_NAME: String = "states"
        const val DOWNLOADS_DIR_NAME: String = "downloads"
    }
}
