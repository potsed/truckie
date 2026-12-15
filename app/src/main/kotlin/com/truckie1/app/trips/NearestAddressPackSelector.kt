package com.truckie1.app.trips

import com.truckie1.flags.FeatureFlags
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Resolves which AU G-NAF state packs to download for a location.
 *
 * 1. Covering states (point inside approximate state bounds)
 * 2. Neighbours whose coverage is within [NearestAddressPackCatalog.BORDER_BUFFER_KM]
 * 3. If none (offshore / overseas) → single nearest state by distance to coverage
 *
 * Flag off → full [OwnedAddressPack.AU_STATES] catalog.
 */
object NearestAddressPackSelector {

    /**
     * Approximate mainland coverage as one or more axis-aligned boxes
     * (GDA2020-ish). Split where a single rectangle would falsely cover a
     * neighbour (e.g. VIC must not swallow ACT/Canberra). Not cadastral.
     */
    private val STATE_BOXES: Map<String, List<LatLonBox>> = mapOf(
        "ACT" to listOf(
            LatLonBox(south = -35.92, north = -35.12, west = 148.76, east = 149.40),
        ),
        "TAS" to listOf(
            LatLonBox(south = -43.65, north = -40.55, west = 144.55, east = 148.50),
        ),
        // West/central VIC + Gippsland only. East edge kept west of ACT so
        // Canberra is not within the 250 km buffer of VIC coverage.
        "VIC" to listOf(
            LatLonBox(south = -39.20, north = -34.00, west = 140.96, east = 145.20),
            LatLonBox(south = -39.20, north = -37.70, west = 145.20, east = 150.00),
        ),
        // Eastern NSW (incl. ACT surrounds) + western NSW. Western box stops
        // north enough that the VIC/SA border is outside the 250 km buffer.
        "NSW" to listOf(
            LatLonBox(south = -37.50, north = -28.15, west = 148.00, east = 153.64),
            LatLonBox(south = -33.50, north = -28.15, west = 141.00, east = 148.00),
        ),
        "QLD" to listOf(
            LatLonBox(south = -29.18, north = -9.14, west = 138.00, east = 153.55),
        ),
        "SA" to listOf(
            LatLonBox(south = -38.11, north = -26.00, west = 129.00, east = 141.00),
        ),
        "NT" to listOf(
            LatLonBox(south = -26.00, north = -10.90, west = 129.00, east = 138.00),
        ),
        "WA" to listOf(
            LatLonBox(south = -35.13, north = -13.69, west = 112.92, east = 129.00),
        ),
    )

    fun resolveLocation(location: GeoPoint?): GeoPoint =
        location ?: NearestAddressPackCatalog.DEFAULT_LOCATION

    fun selectStates(
        location: GeoPoint?,
        flags: FeatureFlags,
        bufferKm: Double = NearestAddressPackCatalog.BORDER_BUFFER_KM,
    ): List<String> {
        if (!NearestAddressPackCatalog.isEnabled(flags)) {
            return OwnedAddressPack.AU_STATES
        }
        val fix = resolveLocation(location)
        val withinBuffer = LinkedHashSet<String>()
        var nearestState: String? = null
        var nearestKm = Double.POSITIVE_INFINITY

        for (state in OwnedAddressPack.AU_STATES) {
            val distanceKm = distanceToStateKm(fix, state)
            if (distanceKm < nearestKm) {
                nearestKm = distanceKm
                nearestState = state
            }
            if (distanceKm <= bufferKm) {
                withinBuffer += state
            }
        }

        if (withinBuffer.isEmpty()) {
            val fallback = nearestState ?: "QLD"
            return listOf(fallback)
        }

        // Stable catalog order for badge / import predictability.
        return OwnedAddressPack.AU_STATES.filter { it in withinBuffer }
    }

    fun selectSpecs(
        location: GeoPoint?,
        flags: FeatureFlags,
        allSpecs: List<OwnedAddressPack.StatePackSpec> = OwnedAddressPack.statePackSpecs(),
        bufferKm: Double = NearestAddressPackCatalog.BORDER_BUFFER_KM,
    ): List<OwnedAddressPack.StatePackSpec> {
        val states = selectStates(location, flags, bufferKm).toSet()
        return allSpecs.filter { it.state.trim().uppercase() in states }
    }

    /**
     * States mentioned on a route that are not yet installed — used for the
     * minimal missing-pack download prompt (same flag).
     */
    fun missingStatesForAddresses(
        addressStates: List<String>,
        installedStates: Set<String>,
        flags: FeatureFlags,
    ): List<String> {
        if (!NearestAddressPackCatalog.shouldOfferOnDemandPacks(flags)) return emptyList()
        val installed = installedStates.map { it.trim().uppercase() }.toSet()
        val missing = LinkedHashSet<String>()
        for (raw in addressStates) {
            val state = raw.trim().uppercase()
            if (state in OwnedAddressPack.AU_STATES && state !in installed) {
                missing += state
            }
        }
        return OwnedAddressPack.AU_STATES.filter { it in missing }
    }

    fun promptMessage(state: String): String {
        val normalized = state.trim().uppercase()
        return "Download the $normalized address pack for verified addresses."
    }

    private fun distanceToStateKm(point: GeoPoint, state: String): Double {
        val boxes = STATE_BOXES[state] ?: return Double.POSITIVE_INFINITY
        var best = Double.POSITIVE_INFINITY
        for (box in boxes) {
            val d = distanceToBoxKm(point, box)
            if (d < best) best = d
            if (best == 0.0) return 0.0
        }
        return best
    }

    private fun distanceToBoxKm(point: GeoPoint, box: LatLonBox): Double {
        if (box.contains(point)) return 0.0
        val nearest = box.nearestPoint(point)
        return AddressPackImportOrder.haversineKm(point, nearest)
    }

    private data class LatLonBox(
        val south: Double,
        val north: Double,
        val west: Double,
        val east: Double,
    ) {
        fun contains(point: GeoPoint): Boolean =
            point.lat in south..north && point.lon in west..east

        fun nearestPoint(point: GeoPoint): GeoPoint {
            val lat = min(north, max(south, point.lat))
            val lon = min(east, max(west, point.lon))
            // If already clamped inside on both axes but !contains, shouldn't happen.
            // Prefer edge when outside: if point is outside, at least one axis clamps to edge.
            if (abs(lat - point.lat) < 1e-9 && abs(lon - point.lon) < 1e-9 && !contains(point)) {
                // Degenerate — return SW corner.
                return GeoPoint(south, west)
            }
            return GeoPoint(lat, lon)
        }
    }
}
