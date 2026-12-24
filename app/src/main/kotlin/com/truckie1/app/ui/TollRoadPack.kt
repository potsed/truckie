package com.truckie1.app.ui

/**
 * Versioned Australia-first toll-roads library pack (ATNA-131).
 *
 * Local-first lifecycle mirrors bridges / owned address packs:
 * [TollRoadPackRepository.loadActive] never networks;
 * [TollRoadPackRepository.refresh] downloads only when remote is newer.
 *
 * Gherkin: features/au_toll_roads_pack.feature
 * Spec: docs/au-toll-roads-pack.md
 */
enum class TollRoadPackSource {
    CACHE,
    BUNDLED_SAMPLE,
}

data class TollSource(
    val name: String,
    val url: String,
    val retrievedAt: String,
) {
    init {
        require(name.isNotBlank()) { "source.name required" }
        require(url.isNotBlank()) { "source.url required" }
        require(retrievedAt.isNotBlank()) { "source.retrievedAt required" }
    }
}

data class TollRoadPackManifest(
    val region: String,
    val pack: String,
    val version: String,
    val schemaVersion: Int = 1,
    val currency: String = "AUD",
    val amountsIncludeGst: Boolean = true,
    val generatedAt: String? = null,
    val coverage: String? = null,
    val disclaimer: String? = null,
    val sources: List<TollSource> = emptyList(),
    val notes: List<String> = emptyList(),
    val downloadUrl: String? = null,
) {
    init {
        require(region.isNotBlank()) { "region required" }
        require(pack.isNotBlank()) { "pack required" }
        require(version.isNotBlank()) { "version required" }
        require(schemaVersion > 0) { "schemaVersion must be positive" }
    }
}

data class TollOsmRef(
    val type: String,
    val id: Long,
)

/** Official centreline vertex stored on a pack position. */
data class TollPathPoint(
    val latitude: Double,
    val longitude: Double,
)

data class TollPosition(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val role: String = "toll_point",
    val osm: TollOsmRef? = null,
    val source: TollSource? = null,
    val notes: String? = null,
    /** Open OSM centreline when the pack stores one. Empty when unknown. */
    val path: List<TollPathPoint> = emptyList(),
) {
    init {
        require(id.isNotBlank()) { "position.id required" }
        require(name.isNotBlank()) { "position.name required" }
    }
}

/**
 * Published toll amount for one vehicle class / period.
 * Provenance [source] is required — prefer operator sites (e.g. Linkt).
 */
data class TollFee(
    val type: String,
    val vehicleClass: String? = null,
    val amountAud: Double? = null,
    val ratePercent: Double? = null,
    val currency: String = "AUD",
    val includesGst: Boolean = true,
    val period: String = "all_day",
    val unit: String? = null,
    val appliesWhen: String? = null,
    val effectiveFrom: String? = null,
    val source: TollSource,
    val notes: String? = null,
) {
    init {
        require(type.isNotBlank()) { "fee.type required" }
    }
}

data class TollAdminFeeException(
    val roadId: String,
    val unit: String,
    val notes: String? = null,
)

data class TollAdminFee(
    val type: String,
    val amountAud: Double? = null,
    val ratePercent: Double? = null,
    val currency: String = "AUD",
    val includesGst: Boolean = true,
    val unit: String,
    val appliesWhen: String,
    val exceptions: List<TollAdminFeeException> = emptyList(),
    val source: TollSource,
    val notes: String? = null,
) {
    init {
        require(type.isNotBlank()) { "adminFee.type required" }
        require(unit.isNotBlank()) { "adminFee.unit required" }
        require(appliesWhen.isNotBlank()) { "adminFee.appliesWhen required" }
    }
}

data class TollOperator(
    val id: String,
    val name: String,
    val payment: String = "electronic_only",
    val accountUrl: String? = null,
    val source: TollSource? = null,
    val adminFees: List<TollAdminFee> = emptyList(),
) {
    init {
        require(id.isNotBlank()) { "operator.id required" }
        require(name.isNotBlank()) { "operator.name required" }
    }
}

data class TollPoint(
    val id: String,
    val name: String,
    val positionId: String? = null,
    val positionIds: List<String> = emptyList(),
    val fees: List<TollFee> = emptyList(),
    val notes: String? = null,
) {
    init {
        require(id.isNotBlank()) { "tollPoint.id required" }
        require(name.isNotBlank()) { "tollPoint.name required" }
    }
}

data class TollRoad(
    val id: String,
    val name: String,
    val state: String,
    val operatorId: String,
    val concessionaire: String? = null,
    val concessionWith: String? = null,
    val tollingServices: String? = null,
    val payment: String = "electronic_only",
    val refHints: List<String> = emptyList(),
    val source: TollSource? = null,
    val positions: List<TollPosition> = emptyList(),
    val tollPoints: List<TollPoint> = emptyList(),
) {
    init {
        require(id.isNotBlank()) { "road.id required" }
        require(name.isNotBlank()) { "road.name required" }
        require(state.isNotBlank()) { "road.state required" }
        require(operatorId.isNotBlank()) { "road.operatorId required" }
    }
}

data class TollRoadPack(
    val manifest: TollRoadPackManifest,
    val operators: List<TollOperator>,
    val roads: List<TollRoad>,
    val source: TollRoadPackSource,
)

sealed class TollRoadPackRefreshResult {
    data class Updated(val pack: TollRoadPack) : TollRoadPackRefreshResult()
    data class Unchanged(val pack: TollRoadPack) : TollRoadPackRefreshResult()
    data class Failed(val reason: String, val fallback: TollRoadPack) : TollRoadPackRefreshResult()
}

fun interface TollRoadPackDownloader {
    fun download(manifest: TollRoadPackManifest): Result<ByteArray>
}

object NoOpTollRoadPackDownloader : TollRoadPackDownloader {
    override fun download(manifest: TollRoadPackManifest): Result<ByteArray> = Result.failure(
        IllegalStateException("No remote toll pack host configured"),
    )
}

class UrlTollRoadPackDownloader(
    private val openStream: (String) -> ByteArray = { url ->
        java.net.URI.create(url).toURL().openStream().use { it.readBytes() }
    },
) : TollRoadPackDownloader {
    override fun download(manifest: TollRoadPackManifest): Result<ByteArray> {
        val url = manifest.downloadUrl?.trim().orEmpty()
        if (url.isEmpty()) {
            return Result.failure(IllegalStateException("Toll pack downloadUrl missing"))
        }
        if (!url.startsWith("https://")) {
            return Result.failure(IllegalStateException("Toll pack URL must be HTTPS"))
        }
        return runCatching { openStream(url) }
    }
}

class FixedPayloadTollRoadPackDownloader(
    private val payload: ByteArray,
) : TollRoadPackDownloader {
    override fun download(manifest: TollRoadPackManifest): Result<ByteArray> = Result.success(payload)
}

class CountingTollRoadPackDownloader(
    private val delegate: TollRoadPackDownloader,
) : TollRoadPackDownloader {
    var downloadCount: Int = 0
        private set

    override fun download(manifest: TollRoadPackManifest): Result<ByteArray> {
        downloadCount += 1
        return delegate.download(manifest)
    }
}

object TollRoadPackLifecycle {
    const val IS_LOCAL_FIRST: Boolean = true
    const val LOAD_ACTIVE_USES_NETWORK: Boolean = false
    const val REFRESH_ONLY_WHEN_VERSION_NEWER: Boolean = true
    const val SEEDS_BUNDLED_SAMPLE_TO_DISK: Boolean = true
}

object TollRoadPackVersions {
    fun isNewer(candidate: String, current: String): Boolean {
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
