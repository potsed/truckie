package com.truckie1.app.ui

import com.truckie1.profiles.Vehicle
import com.truckie1.trips.Cargo
import com.truckie1.trips.CargoAction
import com.truckie1.trips.Route
import com.truckie1.trips.RouteEndpoint
import com.truckie1.trips.RouteStatus
import com.truckie1.trips.RouteStop
import com.truckie1.trips.StopKind
import com.truckie1.trips.TripStop
import java.time.LocalDate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class DemoStopAreaKind {
    INDUSTRIAL,
    RESIDENTIAL,
}

/**
 * Fixed SEQ sample run for `ff_demo_mode` (ATNA-56 / ATNA-75 / ATNA-128):
 * DHL Boronia Rd depot, **Daniel’s dogfood stop list** (7 stops: Stapylton /
 * Yatala / Luscombe / Eight Mile Plains / Wynnum), cargo on pickups/drops,
 * time-window notes (Cat deliver by 2:00 pm; Brandl pickup before 4:00 pm),
 * and a 3.5 m vehicle — rich enough to dogfood map / markers / height filter /
 * Optimise / Navigate **without writes** (demo stores are read-only).
 *
 * Locality spelling: Nominatim / AU usage is **Stapylton** QLD 4207 (Daniel
 * typed Staypleton / Stapleton). Christensen (not Christenson). Tingal Rd is
 * Wynnum 4178 (beside the curated Colina St low bridge).
 *
 * Product surface labels are **neutral** (look like normal driver data). The only
 * in-app "demo" chrome is the floating DEMO MODE pill — not route/vehicle copy.
 *
 * Gherkin: features/demo_mode.feature
 */
object DemoDataset {
    /** Stable internal id — not shown as a "Demo …" label in UI. */
    const val ROUTE_ID: String = "demo-route-seq-dhl"
    /** Neutral route name shown in the sheet (no "Demo" wording). */
    const val ROUTE_NAME: String = "Airport run"
    /** Neutral rego shown in Vehicles (no DEMO* prefix). */
    const val VEHICLE_REGO: String = "104YQ3"

    /**
     * QR SEQ underbridge next to the Wynnum Tingal Rd stop
     * (`qld-qr-wynnum-colina-street-berrima-street`, 1.9 m) — conflicts with the
     * 3.5 m vehicle so W5-8 filtering is exercisable on the sample route.
     */
    const val NEAR_LOW_BRIDGE_ID: String = "qld-qr-wynnum-colina-street-berrima-street"
    const val NEAR_LOW_BRIDGE_NAME: String = "Colina Street / Berrima Street (Wynnum)"
    const val NEAR_LOW_BRIDGE_CLEARANCE_M: Double = 1.9
    const val NEAR_LOW_BRIDGE_LAT: Double = -27.443741
    const val NEAR_LOW_BRIDGE_LNG: Double = 153.168832
    /** Max distance (metres) for a stop to count as "near" a low bridge. */
    const val NEAR_LOW_BRIDGE_MAX_M: Double = 250.0

    /** Seed stop count (Daniel dogfood list). */
    const val STOP_COUNT: Int = 7

    /** DHL Express, 1A Boronia Road, Brisbane Airport QLD 4008. */
    val depot: RouteEndpoint = RouteEndpoint(
        addressLabel = "DHL Express, 1A Boronia Road, Brisbane Airport QLD 4008",
        latitude = -27.419949,
        longitude = 153.099544,
    )

    val vehicle: Vehicle = Vehicle(
        rego = VEHICLE_REGO,
        nickname = "Rigid 3.5",
        vehicleType = "Rigid",
        make = "Hino",
        model = "500",
        year = 2024,
        heightM = 3.5,
        widthM = 2.5,
        lengthM = 8.0,
        massT = 8.0,
        tareT = 5.0,
        gvmT = 12.0,
        gcmT = 12.0,
        axleCount = 2,
        notes = null,
    )

    data class DemoStop(
        val id: String,
        val addressLabel: String,
        val suburb: String,
        val latitude: Double,
        val longitude: Double,
        val kind: StopKind,
        val areaKind: DemoStopAreaKind,
        /** When true, stop is within [NEAR_LOW_BRIDGE_MAX_M] of [NEAR_LOW_BRIDGE_ID]. */
        val nearLowBridge: Boolean = false,
        /** Seeded cargo so stop-cargo / clearance-with-load / Optimize mass paths work without writes. */
        val cargo: List<Cargo> = emptyList(),
        /**
         * Driver-facing time window / consignee note (shown in [addressLabel]).
         * Brisbane local wall time — not a hard Optimise constraint yet.
         */
        val timeWindowNote: String? = null,
    )

    /**
     * Cargo taller than the 3.5 m shell so on-board clearance rises after pickups
     * (exercises `ff_stop_cargo` / ClearanceCalculator without adding stops).
     * Peak mass stays under GVM (tare 5 + 2.0 + 2.5 = 9.5 t &lt; 12 t).
     */
    private val cargoCrates = Cargo(
        description = "Crates",
        heightM = 3.8,
        widthM = 2.2,
        lengthM = 3.0,
        massT = 2.0,
        action = CargoAction.PICK_UP,
    )
    private val cargoPallets = Cargo(
        description = "Pallets",
        heightM = 3.2,
        widthM = 2.4,
        lengthM = 4.0,
        massT = 2.5,
        action = CargoAction.PICK_UP,
    )

    /**
     * Daniel’s dogfood stop list (seed order; Optimise may reorder ids).
     * Coords from Nominatim AU (housenumber where available); labels G-NAF-style.
     */
    val stops: List<DemoStop> = listOf(
        DemoStop(
            id = "demo-stop-pickup-quarry-stapylton",
            addressLabel = formatAddress(
                base = "28 Quarry Road, Stapylton QLD 4207",
                note = null,
            ),
            suburb = "Stapylton",
            latitude = -27.7301630,
            longitude = 153.2427127,
            kind = StopKind.PICKUP_LOAD,
            areaKind = DemoStopAreaKind.INDUSTRIAL,
            cargo = listOf(cargoCrates),
        ),
        DemoStop(
            id = "demo-stop-delivery-elderslie-yatala",
            addressLabel = formatAddress(
                base = "79 Elderslie Road, Yatala QLD 4207",
                note = "Cat · deliver by 2:00 pm",
            ),
            suburb = "Yatala",
            latitude = -27.7439086,
            longitude = 153.2322788,
            kind = StopKind.DROP_OFF_UNLOAD,
            areaKind = DemoStopAreaKind.INDUSTRIAL,
            cargo = listOf(cargoCrates.copy(action = CargoAction.DROP_OFF)),
            timeWindowNote = "Cat · deliver by 2:00 pm",
        ),
        DemoStop(
            id = "demo-stop-delivery-tonka-luscombe",
            addressLabel = formatAddress(
                base = "U2 21-23 Tonka Street, Luscombe QLD 4207",
                note = null,
            ),
            suburb = "Luscombe",
            latitude = -27.7668058,
            longitude = 153.2178882,
            kind = StopKind.DROP_OFF_UNLOAD,
            areaKind = DemoStopAreaKind.INDUSTRIAL,
        ),
        DemoStop(
            id = "demo-stop-delivery-christensen-13-stapylton",
            addressLabel = formatAddress(
                base = "13 Christensen Road, Stapylton QLD 4207",
                note = null,
            ),
            suburb = "Stapylton",
            latitude = -27.7369601,
            longitude = 153.2311118,
            kind = StopKind.DROP_OFF_UNLOAD,
            areaKind = DemoStopAreaKind.INDUSTRIAL,
        ),
        DemoStop(
            id = "demo-stop-delivery-christensen-119-stapylton",
            addressLabel = formatAddress(
                base = "119 Christensen Road, Stapylton QLD 4207",
                note = null,
            ),
            suburb = "Stapylton",
            latitude = -27.7388468,
            longitude = 153.2352877,
            kind = StopKind.DROP_OFF_UNLOAD,
            areaKind = DemoStopAreaKind.INDUSTRIAL,
        ),
        DemoStop(
            id = "demo-stop-pickup-brandl-emp",
            addressLabel = formatAddress(
                base = "61 Brandl Street, Eight Mile Plains QLD 4113",
                note = "Pickup before 4:00 pm",
            ),
            suburb = "Eight Mile Plains",
            latitude = -27.5790509,
            longitude = 153.1008346,
            kind = StopKind.PICKUP_LOAD,
            areaKind = DemoStopAreaKind.INDUSTRIAL,
            cargo = listOf(cargoPallets),
            timeWindowNote = "Pickup before 4:00 pm",
        ),
        // Residential delivery beside QR Colina St / Berrima St underbridge (1.9 m).
        DemoStop(
            id = "demo-stop-delivery-tingal-wynnum",
            addressLabel = formatAddress(
                base = "174 Tingal Road, Wynnum QLD 4178",
                note = null,
            ),
            suburb = "Wynnum",
            latitude = -27.4438260,
            longitude = 153.1692271,
            kind = StopKind.DROP_OFF_UNLOAD,
            areaKind = DemoStopAreaKind.RESIDENTIAL,
            nearLowBridge = true,
            cargo = listOf(cargoPallets.copy(action = CargoAction.DROP_OFF)),
        ),
    )

    fun isDemoVehicleRego(rego: String): Boolean =
        Vehicle.normalizeRego(rego) == Vehicle.normalizeRego(VEHICLE_REGO)

    fun isDemoRouteId(routeId: String): Boolean = routeId == ROUTE_ID

    fun stopsNearLowBridge(): List<DemoStop> = stops.filter { it.nearLowBridge }

    fun stopsWithTimeWindows(): List<DemoStop> =
        stops.filter { !it.timeWindowNote.isNullOrBlank() }

    /** Haversine distance in metres between a stop and the curated low bridge. */
    fun distanceToNearLowBridgeM(stop: DemoStop): Double =
        haversineM(
            stop.latitude,
            stop.longitude,
            NEAR_LOW_BRIDGE_LAT,
            NEAR_LOW_BRIDGE_LNG,
        )

    fun buildRoute(today: LocalDate = LocalDate.now()): Route =
        Route(
            id = ROUTE_ID,
            name = ROUTE_NAME,
            dateEpochDay = today.toEpochDay(),
            status = RouteStatus.ACTIVE,
            start = depot,
            end = depot,
            stops = stops.mapIndexed { index, stop ->
                RouteStop(
                    id = stop.id,
                    addressLabel = stop.addressLabel,
                    latitude = stop.latitude,
                    longitude = stop.longitude,
                    kind = stop.kind,
                    order = index,
                    cargo = stop.cargo,
                )
            },
        )

    /**
     * Trip-stop projection of [buildRoute] stops (cargo + coords) for Optimise /
     * clearance helpers. Production reads trip stops from [ActiveTourSession]
     * via [com.truckie1.trips.TripStopProjection]; this helper keeps tests DRY.
     */
    fun buildTripStops(): List<TripStop> =
        com.truckie1.trips.TripStopProjection.toTripStops(buildRoute().stops)

    /** True when visible product copy would reveal demo mode (forbidden except pill). */
    fun hasDemoRevealingProductCopy(routeName: String?, vehicleNickname: String?, vehicleNotes: String?): Boolean {
        fun looksDemo(value: String?): Boolean =
            value?.contains("demo", ignoreCase = true) == true
        return looksDemo(routeName) || looksDemo(vehicleNickname) || looksDemo(vehicleNotes)
    }

    /**
     * Read-only dogfood checklist: seed must already exercise these flows
     * without mutations (add stop / edit vehicle / reorder).
     */
    fun supportsReadOnlyDogfood(): Boolean {
        val route = buildRoute()
        val tripStops = buildTripStops()
        return route.hasEndpoints &&
            route.isRoundTrip &&
            route.stops.size == STOP_COUNT &&
            tripStops.size == STOP_COUNT &&
            tripStops.all { it.latitude != null && it.longitude != null } &&
            tripStops.count { it.cargo.any { c -> c.action == CargoAction.PICK_UP } } >= 2 &&
            tripStops.count { it.cargo.any { c -> c.action == CargoAction.DROP_OFF } } >= 2 &&
            vehicle.heightM == 3.5 &&
            stopsNearLowBridge().isNotEmpty() &&
            stopsWithTimeWindows().size >= 2 &&
            !hasDemoRevealingProductCopy(route.name, vehicle.nickname, vehicle.notes)
    }

    private fun formatAddress(base: String, note: String?): String =
        if (note.isNullOrBlank()) base else "$base — $note"

    private fun haversineM(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
