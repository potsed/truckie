package com.truckie1.profiles

/**
 * Vehicle profile keyed by Australian registration (rego).
 * UI and public APIs use "Vehicle", never "Truck".
 *
 * Clearance buffer and load/cargo height live on trip/settings — not on this profile.
 */
data class Vehicle(
    val rego: String,
    val nickname: String,
    val vehicleType: String,
    val make: String,
    val model: String,
    val year: Int,
    val heightM: Double,
    val widthM: Double,
    val lengthM: Double,
    /**
     * Legacy stored operating value (tonnes). Kept so existing saved vehicles
     * still load. Routing and payload use [routingBaselineT], [gvmT], and cargo.
     * Toll class uses [gvmT]. The definition form does not ask the driver for
     * this value.
     */
    val massT: Double,
    /** Unladen weight (tonnes). Stored column remains tareT. */
    val tareT: Double,
    /** Gross Vehicle Mass rating (tonnes). Official Australian term: GVM. */
    val gvmT: Double,
    /** Gross Combination Mass rating (tonnes). Official Australian term: GCM. */
    val gcmT: Double,
    val axleCount: Int = 2,
    val networkClass: String? = null,
    val notes: String? = null,
    /**
     * Optional electronic toll tag (e-TAG) serial linked to this vehicle
     * (ATNA-132). Null / blank = no tag → video-matching rates from the toll
     * pack. Non-blank = tagged rates (video matching omitted).
     */
    val electronicTollTagSerial: String? = null,
    val unladenHeightM: Double = heightM,
    val presetId: String? = null,
    val myCode: String? = null,
    val vin: String? = null,
    val bodyType: String? = null,
    val roofAccessoryOffsetM: Double = VehicleDefinitionRules.DEFAULT_ROOF_OFFSET_M,
    val wheelbaseM: Double? = null,
    val rearOverhangM: Double? = null,
    /** Driver-entered GCM. Null when GCM was left blank on the definition form. */
    val gcmEnteredT: Double? = null,
    val brakedTowingT: Double? = null,
    val maxTowballT: Double? = null,
    val maxSingleAxleLoadT: Double? = null,
    /**
     * Driver-entered kerb weight: unladen vehicle with full fuel and all fluids.
     * Null on vehicles saved before this field. Routing then keeps using [tareT].
     */
    val kerbWeightT: Double? = null,
    /** Optional Queensland registration tare. Null when the driver left it blank. */
    val tareEnteredT: Double? = null,
    /**
     * Optional sundries allowance for driver, water, tie-downs, tools, and
     * personal items. Null on legacy vehicles until the driver saves the form.
     */
    val sundriesAllowanceT: Double? = null,
    /** Optional fluid capacities. Not added to kerb weight. */
    val fluids: VehicleFluids = VehicleFluids(),
    val networkScheme: String? = null,
    val isHazmat: Boolean = false,
    val hardwareUnitId: String? = null,
) {
    /** Alias used by older call sites / Home labels. */
    val displayName: String get() = nickname

    /** Alias for height-focused Home summary. */
    val grossMassT: Double get() = massT

    val totalUnladenHeightM: Double
        get() = VehicleDefinitionRules.round3(unladenHeightM + roofAccessoryOffsetM)

    val readyToWorkMassT: Double?
        get() = kerbWeightT?.let { kerb ->
            val sundries = sundriesAllowanceT
                ?: VehicleDefinitionRules.defaultSundriesAllowanceT(gvmT, gcmEnteredT)
            VehicleDefinitionRules.round3(kerb + sundries)
        }

    /**
     * Routing and payload baseline. Saved kerb plus sundries when kerb is set.
     * Legacy vehicles without kerb keep the previous tare baseline.
     */
    val routingBaselineT: Double
        get() = readyToWorkMassT ?: tareT

    val maxLegalCargoT: Double?
        get() = readyToWorkMassT?.let { ready ->
            VehicleDefinitionRules.round3(gvmT - ready)
        }

    val vehicleOverloaded: Boolean
        get() = readyToWorkMassT?.let { it > gvmT } ?: false

    val isHeavyVehicle: Boolean
        get() = gvmT > VehicleDefinitionRules.HEAVY_VEHICLE_GVM_T

    /** True when a non-blank e-TAG serial is linked (tagged rates). */
    val hasLinkedElectronicTollTag: Boolean
        get() = !electronicTollTagSerial.isNullOrBlank()

    init {
        require(rego.isNotBlank()) { "rego must not be blank" }
        require(year in 1900..2100) { "year out of range" }
        require(heightM > 0) { "heightM must be positive" }
        require(widthM > 0) { "widthM must be positive" }
        require(lengthM > 0) { "lengthM must be positive" }
        require(massT > 0) { "massT must be positive" }
        require(tareT > 0) { "tareT must be positive" }
        require(gvmT > 0) { "gvmT must be positive" }
        require(gcmT > 0) { "gcmT must be positive" }
        require(axleCount > 0) { "axleCount must be positive" }
    }

    companion object {
        fun normalizeRego(raw: String): String = raw.trim().uppercase().replace("[\\s\\-]+".toRegex(), "")
    }
}

interface VehicleProfileRepository {
    fun save(vehicle: Vehicle)
    fun findByRego(rego: String): Vehicle?
    fun all(): List<Vehicle>
    var activeRego: String?

    /** Sets active vehicle; returns false if rego is unknown. */
    fun setActive(rego: String): Boolean
}

class InMemoryVehicleProfileRepository : VehicleProfileRepository {
    private val byRego = linkedMapOf<String, Vehicle>()
    override var activeRego: String? = null

    override fun save(vehicle: Vehicle) {
        val key = Vehicle.normalizeRego(vehicle.rego)
        byRego[key] = vehicle.copy(rego = key)
        if (activeRego == null) activeRego = key
    }

    override fun findByRego(rego: String): Vehicle? = byRego[Vehicle.normalizeRego(rego)]

    override fun all(): List<Vehicle> = byRego.values.toList()

    override fun setActive(rego: String): Boolean {
        val key = Vehicle.normalizeRego(rego)
        if (!byRego.containsKey(key)) return false
        activeRego = key
        return true
    }
}
