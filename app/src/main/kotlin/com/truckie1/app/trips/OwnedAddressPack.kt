package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys

/**
 * Owned AU address pack — Truckie's stop-geocode **source of truth**
 * (ATNA-109 / ATNA-111 / ATNA-115 / ATNA-146).
 *
 * Gherkin: features/owned_au_address_pack.feature
 * Plan: docs/au-address-datasource.md
 * ETL: docs/owned-address-pack.md + tools/gnaf-etl/
 *
 * **G-NAF data first only** — one G-NAF-backed pack/search path. Do not merge
 * other address datasets. Nominatim = typeahead UI at most until G-NAF resolves
 * the hit (not SoT).
 *
 * National coverage uses **full G-NAF state slices for every AU state/territory**
 * (ACT…WA) as gzipped GitHub Release JSON. APK still ships a tiny multi-state
 * sample only — never a full national dump. Cold start streams every state pack
 * into the on-device SQLite index (bridges pattern). Lookup scope is **all of
 * Australia**, not a QLD-only dogfood slice.
 */
object OwnedAddressPack {
    const val FLAG_KEY: String = FlagKeys.OWNED_ADDRESS_PACK

    /** Ship / select-user default after ATNA-115. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    /** Bootstrap / AU national dogfood stamp (tiny multi-state sample). */
    const val BOOTSTRAP_VERSION: String = "0.2.0-national-sample"

    /**
     * Full G-NAF remote state-pack semver (ATNA-146). Non-sample — Release
     * assets are complete per-state extracts, not #100 national samples.
     */
    const val REMOTE_VERSION: String = "1.0.0"

    /** Remote packs are full G-NAF coverage (not bootstrap samples). */
    val COVERAGE: AddressPackCoverage = AddressPackCoverage.FULL

    /** Active on-device pack region after national expansion (ATNA-115). */
    const val REGION: String = "AU"

    val AU_STATES: List<String> = listOf(
        "ACT", "NSW", "NT", "QLD", "SA", "TAS", "VIC", "WA",
    )

    const val ASSET_PATH: String = "addresses/au_sample_addresses.json"

    const val REPO_URL: String = "https://github.com/potsed/truckie"

    /**
     * GitHub Release asset URL for a combined AU G-NAF pack envelope (gzipped JSON).
     * Prefer per-state slices via [statePackSpecs] for size; this remains the
     * optional whole-AU download path.
     */
    const val DOWNLOAD_URL: String =
        "$REPO_URL/releases/download/address-pack-v$REMOTE_VERSION/" +
            "au-gnaf-$REMOTE_VERSION.json.gz"

    const val SCHEMA_NOTE: String =
        "JSON primary: manifest + addresses[]. Required per row: id, lat, lon, " +
            "formatted, number, street, locality, state, postcode, precision, " +
            "source{name,url,retrievedAt}. Prefer null over inventing. " +
            "SoT rows use unit/house/building precision. Full G-NAF-only national " +
            "state slices (ACT–WA) as .json.gz Release assets; one pack/search path."

    data class StatePackSpec(
        val state: String,
        val remoteVersion: String = REMOTE_VERSION,
        val downloadUrl: String,
        val coverage: AddressPackCoverage = COVERAGE,
        /**
         * Expected compressed `.json.gz` size for badge MB totals.
         * Null when unknown — aggregate badge MB figure is then omitted.
         */
        val expectedCompressedBytes: Long? = expectedCompressedBytesFor(state),
        /**
         * Expected address row count for import-phase badge progress
         * (checkpoint heartbeats). Null when unknown — row figure omitted.
         */
        val expectedRecordCount: Int? = expectedRecordCountFor(state),
    ) {
        fun toManifest(
            generatedAt: String = "2026-12-04",
            retrievedAt: String = "2026-12-04",
        ): AddressPackManifest = AddressPackManifest(
            region = state,
            version = remoteVersion,
            generatedAt = generatedAt,
            source = AddressSource(
                name = "Geoscape G-NAF",
                url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
                retrievedAt = retrievedAt,
            ),
            recordCount = 0,
            schemaVersion = AddressPackManifest.SCHEMA_VERSION,
            downloadUrl = downloadUrl,
        )
    }

    /**
     * Release asset sizes for address-pack-v1.0.0 (compressed MiB → bytes).
     * Source: docs/owned-address-pack.md / Release notes. Unknown states → null.
     */
    fun expectedCompressedBytesFor(state: String): Long? = when (state.trim().uppercase()) {
        "ACT" -> mib(10.7)
        "NSW" -> mib(241.5)
        "NT" -> mib(5.0)
        "QLD" -> mib(163.0)
        "SA" -> mib(61.2)
        "TAS" -> mib(16.3)
        "VIC" -> mib(206.5)
        "WA" -> mib(69.2)
        else -> null
    }

    /**
     * Full G-NAF Nov 2026 row counts (docs/owned-address-pack.md). Used so the
     * badge can show import progress between download end and pack completion
     * (ATNA-173 — Daniel's 6 min QLD plateau at 21%).
     */
    fun expectedRecordCountFor(state: String): Int? = when (state.trim().uppercase()) {
        "ACT" -> 284_601
        "NSW" -> 5_242_331
        "NT" -> 120_476
        "QLD" -> 3_593_588
        "SA" -> 1_292_693
        "TAS" -> 377_422
        "VIC" -> 4_432_279
        "WA" -> 1_686_741
        else -> null
    }

    /**
     * Sum of expected compressed sizes. Null if any spec lacks a size
     * (badge must omit MB rather than invent a partial total).
     */
    fun aggregateCompressedBytes(specs: List<StatePackSpec>): Long? {
        if (specs.isEmpty()) return null
        var sum = 0L
        for (spec in specs) {
            val bytes = spec.expectedCompressedBytes ?: return null
            sum += bytes
        }
        return sum.takeIf { it > 0L }
    }

    private fun mib(value: Double): Long = (value * 1024.0 * 1024.0).toLong()

    fun statePackSpecs(version: String = REMOTE_VERSION): List<StatePackSpec> =
        AU_STATES.map { state ->
            StatePackSpec(
                state = state,
                remoteVersion = version,
                downloadUrl = "$REPO_URL/releases/download/address-pack-v$version/" +
                    "${state.lowercase()}-gnaf-$version.json.gz",
                coverage = COVERAGE,
                expectedCompressedBytes = expectedCompressedBytesFor(state),
                expectedRecordCount = expectedRecordCountFor(state),
            )
        }

    fun isValidPackRegion(region: String): Boolean {
        val normalized = region.trim().uppercase()
        return normalized == REGION || normalized in AU_STATES
    }

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.OWNED_ADDRESS_PACK)

    /**
     * When the flag is off, owned pack must not be consulted for autocomplete.
     */
    fun shouldConsultPack(flags: FeatureFlags): Boolean = isEnabled(flags)

    fun bootstrapManifest(): AddressPackManifest = AddressPackManifest(
        region = REGION,
        version = BOOTSTRAP_VERSION,
        generatedAt = "2026-12-04",
        source = AddressSource(
            name = "Geoscape G-NAF",
            url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
            retrievedAt = "2026-12-04",
        ),
        recordCount = 0,
        schemaVersion = AddressPackManifest.SCHEMA_VERSION,
        downloadUrl = null,
    )

    fun remoteManifest(): AddressPackManifest = AddressPackManifest(
        region = REGION,
        version = REMOTE_VERSION,
        generatedAt = "2026-12-04",
        source = AddressSource(
            name = "Geoscape G-NAF",
            url = "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
            retrievedAt = "2026-12-04",
        ),
        recordCount = 0,
        schemaVersion = AddressPackManifest.SCHEMA_VERSION,
        downloadUrl = DOWNLOAD_URL,
    )

    fun downloaderFor(flags: FeatureFlags): AddressPackDownloader =
        if (isEnabled(flags)) {
            UrlAddressPackDownloader()
        } else {
            NoOpAddressPackDownloader
        }
}
