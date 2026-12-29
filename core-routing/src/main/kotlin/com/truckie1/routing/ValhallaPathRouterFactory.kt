package com.truckie1.routing

/**
 * Resolves stub vs live Valhalla [PathRouter] (ATNA-113).
 *
 * Live when [liveEnabled] and [baseUrl] are set (`ff_valhalla_live` + endpoint).
 * Optional [apiKey] becomes `Authorization: Bearer` (Simple Routing interim).
 * FOSSGIS / self-hosted: base URL only, leave API key blank.
 */
object ValhallaPathRouterFactory {
    fun create(
        liveEnabled: Boolean,
        baseUrl: String?,
        apiKey: String? = null,
        httpClient: ((url: String, body: String, bearerToken: String?) -> String)? = null,
        tollRoadExclusionSource: TollRoadExclusionSource? = null,
    ): PathRouter {
        val trimmed = baseUrl?.trim().orEmpty()
        if (!liveEnabled || trimmed.isEmpty()) {
            return StubPathRouter()
        }
        val key = apiKey?.trim()?.ifEmpty { null }
        return if (httpClient != null) {
            LiveValhallaPathRouter(
                baseUrl = trimmed,
                apiKey = key,
                httpClient = httpClient,
                tollRoadExclusionSource = tollRoadExclusionSource,
            )
        } else {
            LiveValhallaPathRouter(
                baseUrl = trimmed,
                apiKey = key,
                tollRoadExclusionSource = tollRoadExclusionSource,
            )
        }
    }
}
