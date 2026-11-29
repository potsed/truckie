package com.truckie1.app.routing

import com.truckie1.app.BuildConfig
import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Live Valhalla PathRouter for select-user / dogfood (ATNA-113 / ATNA-123).
 *
 * **Interim (dogfood, no secrets):** FOSSGIS public Valhalla
 * (`https://valhalla1.openstreetmap.de`) — covers Australia, no API key.
 * **Optional key interim:** Simple Routing when `VALHALLA_API_KEY` is set
 * (free tier is NA/EU — not AU).
 * **Long-term / offline:** self-hosted or on-device Valhalla tiles — set
 * [configuredBaseUrl], clear API key. Same [LiveValhallaPathRouter] client.
 *
 * Stub PathRouter is tests / degraded only when live is unavailable
 * (`ff_valhalla_live` or `ff_async_routing_io` off).
 *
 * Gherkin: features/route_follow_roads.feature
 * Docs: docs/valhalla-live.md
 */
object ValhallaLiveCatalog {
    const val FLAG_KEY: String = FlagKeys.VALHALLA_LIVE

    /** Select-user / debug dogfood prefers live when credentials are configured. */
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    /** Production default stays off until credentials + AU tiles are confirmed. */
    const val DEFAULT_ENABLED: Boolean = false

    const val prefersLivePathRouterForDetours: Boolean = true
    const val stubIsDegradedFallbackOnly: Boolean = true

    /** When BuildConfig base + API key are blank, use FOSSGIS public interim. */
    const val usesPublicInterimWhenUnconfigured: Boolean = true

    /** Simple Routing hosted Valhalla — OSS-compatible /route + Bearer key. */
    const val SIMPLE_ROUTING_DEFAULT_BASE_URL: String =
        "https://api.simplerouting.io/valhalla"

    /**
     * FOSSGIS community Valhalla (planet tiles including AU). No API key.
     * Interim dogfood only — not an SLA; prefer OCI self-host for permanent.
     */
    const val FOSSGIS_PUBLIC_BASE_URL: String =
        "https://valhalla1.openstreetmap.de"

    const val SETTINGS_ROUTING_STATUS_TAG: String = "settings_routing_geometry_status"
    const val HOME_SHEET_ROUTING_STATUS_TAG: String = "home_routing_geometry_status"

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.VALHALLA_LIVE)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.VALHALLA_LIVE, enabled)
    }

    fun configuredBaseUrl(): String =
        BuildConfig.VALHALLA_BASE_URL.trim()

    fun configuredApiKey(): String =
        BuildConfig.VALHALLA_API_KEY.trim()

    fun hasConfiguredApiKey(): Boolean = configuredApiKey().isNotEmpty()

    /**
     * Effective Valhalla base (no trailing slash):
     * 1. Explicit BuildConfig / secrets `VALHALLA_BASE_URL`
     * 2. Simple Routing default when an API key is present
     * 3. FOSSGIS public interim (AU-capable, no key) when unconfigured
     */
    fun effectiveBaseUrl(): String {
        val configured = configuredBaseUrl()
        if (configured.isNotEmpty()) return configured.trimEnd('/')
        if (hasConfiguredApiKey()) return SIMPLE_ROUTING_DEFAULT_BASE_URL
        if (usesPublicInterimWhenUnconfigured) {
            return FOSSGIS_PUBLIC_BASE_URL.trimEnd('/')
        }
        return ""
    }

    fun hasLiveEndpoint(): Boolean = effectiveBaseUrl().isNotEmpty()

    /** @deprecated Prefer [hasLiveEndpoint] — FOSSGIS interim needs no key. */
    fun hasLiveCredentials(): Boolean = hasLiveEndpoint()

    fun isPublicInterim(): Boolean {
        val url = effectiveBaseUrl()
        return url.contains("openstreetmap.de")
    }

    fun isSimpleRoutingInterim(): Boolean {
        val url = effectiveBaseUrl()
        return url.contains("simplerouting.io")
    }

    fun isHostedInterim(): Boolean =
        isPublicInterim() || isSimpleRoutingInterim()

    fun isSelfHosted(): Boolean {
        val url = effectiveBaseUrl()
        return url.isNotEmpty() && !isHostedInterim()
    }

    fun isLivePathRouterActive(flags: FeatureFlags): Boolean {
        if (!isEnabled(flags)) return false
        val url = effectiveBaseUrl()
        if (url.isEmpty()) return false
        // Hosted Simple Routing requires a Bearer key; FOSSGIS / self-host omit it.
        if (isSimpleRoutingInterim() && !hasConfiguredApiKey()) return false
        return true
    }

    fun missingForLiveRouting(flags: FeatureFlags): String {
        val missing = mutableListOf<String>()
        if (!isEnabled(flags)) {
            missing += "ff_valhalla_live is off"
        }
        if (!flags.isEnabled(FlagKeys.ASYNC_ROUTING_IO)) {
            missing += "ff_async_routing_io is off (live HTTP requires async I/O)"
        }
        val url = effectiveBaseUrl()
        if (url.isEmpty()) {
            missing += "VALHALLA_BASE_URL unset and public interim disabled"
        } else if (isSimpleRoutingInterim() && !hasConfiguredApiKey()) {
            missing += "VALHALLA_API_KEY is unset (required for Simple Routing)"
        }
        return missing.joinToString("; ")
    }

    fun followsRoadNetwork(flags: FeatureFlags): Boolean =
        isLivePathRouterActive(flags) && flags.isEnabled(FlagKeys.ASYNC_ROUTING_IO)

    fun isDegradedStubActive(flags: FeatureFlags): Boolean = !followsRoadNetwork(flags)

    fun degradedStubNotice(flags: FeatureFlags): String {
        if (followsRoadNetwork(flags)) return ""
        val gaps = missingForLiveRouting(flags).ifBlank { "live Valhalla is unavailable" }
        return "Degraded stub PathRouter (straight geometry, not road network). " +
            "Enable ff_valhalla_live (+ ff_async_routing_io) for FOSSGIS public " +
            "interim, or set VALHALLA_BASE_URL for OCI self-host. Missing: $gaps"
    }

    /**
     * Compact home-sheet signal when stub is active. Blank when live road
     * network PathRouter is in use.
     */
    fun homeSheetDegradedNotice(flags: FeatureFlags): String {
        if (followsRoadNetwork(flags)) return ""
        return "Routing: straight stub (not roads). Turn on ff_valhalla_live " +
            "or set VALHALLA_BASE_URL — see Settings → Route geometry."
    }

    fun routingGeometryStatus(flags: FeatureFlags): String {
        if (followsRoadNetwork(flags)) {
            val url = effectiveBaseUrl()
            return when {
                isPublicInterim() && configuredBaseUrl().isEmpty() &&
                    !hasConfiguredApiKey() ->
                    "Routing: Valhalla public interim FOSSGIS (road network · AU). " +
                        "Prefer OCI VALHALLA_BASE_URL for permanent dogfood · $url"
                isSimpleRoutingInterim() ->
                    "Routing: Valhalla hosted interim Simple Routing (road network). " +
                        "Free tier is NA/EU — AU needs FOSSGIS interim or OCI · $url"
                isSelfHosted() ->
                    "Routing: Valhalla self-hosted (road network) · $url"
                else ->
                    "Routing: Valhalla live (road network) · $url"
            }
        }
        return "Routing: degraded stub (straight / not road network). " +
            degradedStubNotice(flags)
    }

    fun selfHostedSwapSteps(): List<String> = listOf(
        "Deploy infra/oci-valhalla (OCI Free Tier) or local compose — QLD/SEQ " +
            "tiles first; see docs/oci-valhalla-runbook.md",
        "Set truckie.valhalla.baseUrl / TRUCKIE_VALHALLA_BASE_URL / VALHALLA_BASE_URL " +
            "(secrets.properties or local.properties) to https://<host> " +
            "(path prefix that serves /route)",
        "Clear VALHALLA_API_KEY / TRUCKIE_VALHALLA_API_KEY (Bearer unused for self-host)",
        "Rebuild with ff_valhalla_live on — same LiveValhallaPathRouter client",
    )

    /** Operator notes for AU dogfood coverage (ATNA-123). */
    fun dogfoodAuCoverageNotes(): List<String> = listOf(
        "Default interim (no secrets): FOSSGIS public Valhalla at " +
            "$FOSSGIS_PUBLIC_BASE_URL — planet tiles include AU; community host, " +
            "no SLA / rate limits may apply",
        "Simple Routing free tier (VALHALLA_API_KEY) documents NA/EU — Brisbane " +
            "routes return no suitable edges; do not rely on it for AU dogfood",
        "Permanent AU dogfood: apply infra/oci-valhalla (QLD/SEQ), set " +
            "VALHALLA_BASE_URL=https://<domain>, clear VALHALLA_API_KEY, " +
            "ff_valhalla_live on — see docs/oci-valhalla-runbook.md",
        "Full AU tiles usually exceed Always Free disk — SEQ bbox is the Free " +
            "Tier default; widen later",
    )

    /** Operator catalog for OCI Free Tier host (ATNA-9). */
    val ociHostStackPath: String = OciValhallaHostCatalog.STACK_PATH
}
