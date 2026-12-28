package com.truckie1.routing

import com.truckie1.trips.RouteEndpoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import kotlin.math.roundToLong

/**
 * Live Valhalla HTTP PathRouter (ATNA-113) + native optimized tour (ATNA-124).
 *
 * Interim dogfood: FOSSGIS public Valhalla (`https://valhalla1.openstreetmap.de`,
 * no key, AU tiles) or Simple Routing with optional Bearer [apiKey].
 * Long-term: same client against self-hosted / on-device tiles — swap [baseUrl],
 * clear key.
 *
 * Truck costing from [TruckRoutingModel] / vehicle profile.
 * Shape is Valhalla encoded polyline **precision 6**.
 * Optimise prefers [optimizedTour] (`/optimized_route`) over N× `/route`.
 */
class LiveValhallaPathRouter(
    private val baseUrl: String,
    private val apiKey: String? = null,
    private val httpClient: (url: String, body: String, bearerToken: String?) -> String =
        ::defaultHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val tollRoadExclusionSource: TollRoadExclusionSource? = null,
) : PathRouter,
    OptimizedTourRouter {

    override suspend fun path(
        start: RouteEndpoint,
        end: RouteEndpoint,
        preferences: TruckRoutingPreferences,
        customModel: TruckRoutingModel?,
        avoidUnderBridges: List<RoutingBridgeConstraint>,
    ): PathResult = withContext(ioDispatcher) {
        val model = customModel ?: TruckRoutingModel.default(preferences = preferences)
        execute(
            url = baseUrl.trimEnd('/') + "/route",
            model = model,
            failurePrefix = "Valhalla request failed",
            build = { tolls -> buildRouteRequestBody(start, end, model, avoidUnderBridges, tolls) },
            parse = { raw -> parseTripResponse(raw, preferences, model.toRequestSnippet()) },
            pathOf = { (it as? PathResult.Ok)?.path },
            blocked = { PathResult.Blocked(reason = it) },
        )
    }

    override suspend fun optimizedTour(
        locations: List<RouteEndpoint>,
        preferences: TruckRoutingPreferences,
        customModel: TruckRoutingModel?,
        avoidUnderBridges: List<RoutingBridgeConstraint>,
    ): OptimizedTourResult = withContext(ioDispatcher) {
        if (locations.size < OptimizedTourRouter.MIN_LOCATIONS) {
            return@withContext OptimizedTourResult.Blocked(
                reason = "Valhalla /optimized_route needs at least " +
                    "${OptimizedTourRouter.MIN_LOCATIONS} locations",
            )
        }
        if (locations.size > OptimizedTourRouter.PRACTICAL_MAX_LOCATIONS) {
            return@withContext OptimizedTourResult.Blocked(
                reason = "Tour has ${locations.size} locations; " +
                    "cap is ${OptimizedTourRouter.PRACTICAL_MAX_LOCATIONS} for dogfood hosts",
            )
        }
        val model = customModel ?: TruckRoutingModel.default(preferences = preferences)
        execute(
            url = baseUrl.trimEnd('/') + "/optimized_route",
            model = model,
            failurePrefix = "Valhalla optimized_route failed",
            build = { tolls -> buildOptimizedRequestBody(locations, model, avoidUnderBridges, tolls) },
            parse = { raw -> parseOptimizedResponse(raw, preferences, model.toRequestSnippet(), locations.size) },
            pathOf = { (it as? OptimizedTourResult.Ok)?.path },
            blocked = { OptimizedTourResult.Blocked(reason = it) },
        )
    }

    /**
     * Sends all disallowed toll locations when they fit Valhalla's limit.
     * For larger packs, excludes only the disallowed roads encountered by the route.
     */
    @Suppress("LongParameterList")
    private fun <T> execute(
        url: String,
        model: TruckRoutingModel,
        failurePrefix: String,
        build: (List<LatLngPoint>) -> String,
        parse: (String) -> T,
        pathOf: (T) -> RoutePath?,
        blocked: (String) -> T,
    ): T {
        val ids = ValhallaTollExclusions.activeIds(model.preferences)
        val exclusions = try {
            if (ids.isEmpty()) {
                emptyList()
            } else {
                val source = tollRoadExclusionSource
                    ?: throw TollRoadExclusionException("Toll road data is unavailable")
                source.resolve(ids)
            }
        } catch (e: TollRoadExclusionException) {
            return blocked(e.message ?: "Toll road data is unavailable")
        }
        val all = exclusions.flatMap { it.locations }.distinct()
        val adaptive = all.size > ValhallaTollExclusions.MAX_LOCATIONS
        var selected = if (adaptive) emptyList<TollRoadExclusion>() else exclusions
        while (true) {
            val locations = selected.flatMap { it.locations }.distinct()
            val raw = try {
                httpClient(url, build(locations), apiKey?.trim()?.ifEmpty { null })
            } catch (e: Exception) {
                return blocked("$failurePrefix: ${e.message}")
            }
            val result = parse(raw)
            val path = pathOf(result)
            val conflicts = if (adaptive && path != null) {
                exclusions.filter { ValhallaTollExclusions.crosses(path.points, it) }
            } else {
                emptyList()
            }
            if (conflicts.isEmpty()) return result
            val added = conflicts.filterNot { it in selected }
            val next = selected + added
            if (added.isEmpty() ||
                next.flatMap { it.locations }.distinct().size > ValhallaTollExclusions.MAX_LOCATIONS
            ) {
                return blocked("No route found avoiding disallowed toll roads")
            }
            selected = next
        }
    }

    private fun buildRouteRequestBody(
        start: RouteEndpoint,
        end: RouteEndpoint,
        model: TruckRoutingModel,
        avoidUnderBridges: List<RoutingBridgeConstraint>,
        tolls: List<LatLngPoint>,
    ): String = buildLocationsRequestBody(
        locationsJson = """
            {"lat": ${start.latitude}, "lon": ${start.longitude}},
            {"lat": ${end.latitude}, "lon": ${end.longitude}}
        """.trimIndent(),
        model = model,
        avoidUnderBridges = avoidUnderBridges,
        tolls = tolls,
    )

    private fun buildOptimizedRequestBody(
        locations: List<RouteEndpoint>,
        model: TruckRoutingModel,
        avoidUnderBridges: List<RoutingBridgeConstraint>,
        tolls: List<LatLngPoint>,
    ): String {
        val locationsJson = locations.joinToString(",\n") { loc ->
            """{"lat": ${loc.latitude}, "lon": ${loc.longitude}}"""
        }
        return buildLocationsRequestBody(locationsJson, model, avoidUnderBridges, tolls)
    }

    private fun buildLocationsRequestBody(
        locationsJson: String,
        model: TruckRoutingModel,
        avoidUnderBridges: List<RoutingBridgeConstraint>,
        tolls: List<LatLngPoint>,
    ): String {
        val exclude = excludePolygonsJson(avoidUnderBridges)
        val excludeBlock = (
            if (exclude == "[]") {
                ""
            } else {
                """,
          "exclude_polygons": $exclude"""
            }
            ) + ValhallaTollExclusions.json(tolls)
        return """
        {
          "locations": [
            $locationsJson
          ],
          "costing": "${ValhallaTruckCosting.COSTING}",
          "directions_options": { "units": "kilometers" },
          "costing_options": {
            "truck": ${ValhallaTruckCosting.optionsJson(model)}
          }$excludeBlock
        }
        """.trimIndent()
    }

    private fun excludePolygonsJson(avoid: List<RoutingBridgeConstraint>): String {
        if (avoid.isEmpty()) return "[]"
        // Safety net: never exceed Valhalla circumference budget even if a
        // caller passes the full uncleared pack (ATNA-127 / FOSSGIS error 167).
        val capped = avoid.take(ValhallaExcludePolygons.MAX_POLYGONS)
        val polys = capped.joinToString(", ") { bridge ->
            val halfSide = bridge.nearPathM.takeIf { it > 0.0 }
                ?: BridgePassagePolicy.NEAR_PATH_M
            val d = halfSide / 111_320.0
            val south = bridge.latitude - d
            val north = bridge.latitude + d
            val west = bridge.longitude - d
            val east = bridge.longitude + d
            // Valhalla rings are [lon, lat]
            """[[$west, $south], [$east, $south], [$east, $north], [$west, $north], [$west, $south]]"""
        }
        return "[ $polys ]"
    }

    private fun parseTripResponse(
        raw: String,
        preferences: TruckRoutingPreferences,
        customModelSnippet: String,
        idPrefix: String = "valhalla",
    ): PathResult {
        if (raw.contains("\"error\"") && !raw.contains("\"trip\"")) {
            val msg = Regex(""""error"\s*:\s*"([^"]+)"""").find(raw)?.groupValues?.get(1)
            return PathResult.Blocked(reason = msg ?: "Valhalla returned an error")
        }
        if (!raw.contains("\"trip\"")) {
            return PathResult.Blocked(reason = "Valhalla response was not a trip JSON")
        }
        val points = extractShapePoints(raw)
        if (points.size < 2) {
            return PathResult.Blocked(reason = "Valhalla path needs at least two coordinates")
        }
        val timeSec = extractTripTimeSeconds(raw)
        val durationSeconds = if (timeSec > 0.0) {
            timeSec.roundToLong().coerceAtLeast(1L)
        } else {
            (points.size - 1).coerceAtLeast(1) * 60L
        }
        return PathResult.Ok(
            RoutePath(
                id = "$idPrefix-${points.first().latitude},${points.first().longitude}" +
                    "->${points.last().latitude},${points.last().longitude}",
                points = points,
                durationSeconds = durationSeconds,
                source = RoutePath.SOURCE_VALHALLA,
                preferences = preferences,
                customModelSnippet = customModelSnippet,
            ),
        )
    }

    private fun parseOptimizedResponse(
        raw: String,
        preferences: TruckRoutingPreferences,
        customModelSnippet: String,
        locationCount: Int,
    ): OptimizedTourResult {
        when (
            val pathResult = parseTripResponse(
                raw = raw,
                preferences = preferences,
                customModelSnippet = customModelSnippet,
                idPrefix = "valhalla-opt",
            )
        ) {
            is PathResult.Blocked -> return OptimizedTourResult.Blocked(pathResult.reason)

            is PathResult.Ok -> {
                val indices = extractOriginalIndices(raw)
                if (indices.size != locationCount) {
                    return OptimizedTourResult.Blocked(
                        reason = "Valhalla optimized_route returned ${indices.size} " +
                            "location indices; expected $locationCount",
                    )
                }
                if (indices.first() != 0 || indices.last() != locationCount - 1) {
                    return OptimizedTourResult.Blocked(
                        reason = "Valhalla optimized_route must keep start and end fixed",
                    )
                }
                if (indices.toSet().size != locationCount || indices.any { it !in 0 until locationCount }) {
                    return OptimizedTourResult.Blocked(
                        reason = "Valhalla optimized_route returned invalid original_index set",
                    )
                }
                return OptimizedTourResult.Ok(
                    orderedOriginalIndices = indices,
                    path = pathResult.path,
                )
            }
        }
    }

    internal fun extractOriginalIndices(raw: String): List<Int> {
        val locationsBlock = Regex(""""locations"\s*:\s*\[(.*?)\]\s*,\s*"legs"""", RegexOption.DOT_MATCHES_ALL)
            .find(raw)
            ?.groupValues
            ?.get(1)
            ?: return emptyList()
        return Regex(""""original_index"\s*:\s*(\d+)""")
            .findAll(locationsBlock)
            .map { it.groupValues[1].toInt() }
            .toList()
    }

    internal fun extractShapePoints(raw: String): List<LatLngPoint> {
        val shapes = Regex(""""shape"\s*:\s*"((?:\\.|[^"\\])*)"""")
            .findAll(raw)
            .map { it.groupValues[1].replace("\\\"", "\"").replace("\\\\", "\\") }
            .toList()
        if (shapes.isEmpty()) return emptyList()
        val out = ArrayList<LatLngPoint>()
        for (shape in shapes) {
            val decoded = EncodedPolylineDecoder.decode(shape, precision = 6)
            if (out.isEmpty()) {
                out += decoded
            } else if (decoded.isNotEmpty()) {
                // Skip duplicate join vertex between legs.
                out += decoded.drop(1)
            }
        }
        return out
    }

    private fun extractTripTimeSeconds(raw: String): Double {
        // Prefer trip.summary.time (seconds).
        val summary = Regex(""""summary"\s*:\s*\{[^}]*"time"\s*:\s*([0-9.]+)""")
            .findAll(raw)
            .mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList()
        return summary.maxOrNull() ?: 0.0
    }

    companion object {
        fun defaultHttpClient(url: String, body: String, bearerToken: String?): String {
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                // Optimized tours (matrix + TSP) can exceed a single /route.
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (!bearerToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
            }
            try {
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(body) }
                val stream = if (connection.responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream ?: connection.inputStream
                }
                return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
