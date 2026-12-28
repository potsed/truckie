package com.truckie1.profiles

/**
 * Optional fluid capacities and specifications. Capacities are litres.
 * These values are reference only. Kerb weight already includes full fuel and
 * all fluids, so fluid amounts are never added to kerb, payload, or routing.
 */
data class VehicleFluids(
    val fuelCapacityL: Double? = null,
    val fuelSpec: String? = null,
    val adBlueCapacityL: Double? = null,
    val adBlueSpec: String? = null,
    val washerCapacityL: Double? = null,
    val washerSpec: String? = null,
    val brakeFluidCapacityL: Double? = null,
    val brakeFluidSpec: String? = null,
    val hydraulicFluidCapacityL: Double? = null,
    val hydraulicFluidSpec: String? = null,
    val powerSteeringCapacityL: Double? = null,
    val powerSteeringSpec: String? = null,
    val engineOilCapacityL: Double? = null,
    val engineOilSpec: String? = null,
    val coolantCapacityL: Double? = null,
    val coolantSpec: String? = null,
    val transmissionOilCapacityL: Double? = null,
    val transmissionOilSpec: String? = null,
) {
    fun validationError(): String? {
        val capacities = listOf(
            fuelCapacityL to "Fuel capacity",
            adBlueCapacityL to "AdBlue capacity",
            washerCapacityL to "Window washer capacity",
            brakeFluidCapacityL to "Brake fluid capacity",
            hydraulicFluidCapacityL to "Hydraulic fluid capacity",
            powerSteeringCapacityL to "Power steering fluid capacity",
            engineOilCapacityL to "Engine oil capacity",
            coolantCapacityL to "Coolant capacity",
            transmissionOilCapacityL to "Transmission oil capacity",
        )
        return capacities.firstNotNullOfOrNull { (value, label) -> capacityError(value, label) }
    }

    fun rounded(): VehicleFluids = copy(
        fuelCapacityL = fuelCapacityL?.let(VehicleDefinitionRules::round3),
        fuelSpec = fuelSpec.blankToNull(),
        adBlueCapacityL = adBlueCapacityL?.let(VehicleDefinitionRules::round3),
        adBlueSpec = adBlueSpec.blankToNull(),
        washerCapacityL = washerCapacityL?.let(VehicleDefinitionRules::round3),
        washerSpec = washerSpec.blankToNull(),
        brakeFluidCapacityL = brakeFluidCapacityL?.let(VehicleDefinitionRules::round3),
        brakeFluidSpec = brakeFluidSpec.blankToNull(),
        hydraulicFluidCapacityL = hydraulicFluidCapacityL?.let(VehicleDefinitionRules::round3),
        hydraulicFluidSpec = hydraulicFluidSpec.blankToNull(),
        powerSteeringCapacityL = powerSteeringCapacityL?.let(VehicleDefinitionRules::round3),
        powerSteeringSpec = powerSteeringSpec.blankToNull(),
        engineOilCapacityL = engineOilCapacityL?.let(VehicleDefinitionRules::round3),
        engineOilSpec = engineOilSpec.blankToNull(),
        coolantCapacityL = coolantCapacityL?.let(VehicleDefinitionRules::round3),
        coolantSpec = coolantSpec.blankToNull(),
        transmissionOilCapacityL = transmissionOilCapacityL?.let(VehicleDefinitionRules::round3),
        transmissionOilSpec = transmissionOilSpec.blankToNull(),
    )

    private fun capacityError(value: Double?, label: String): String? {
        if (value == null) return null
        if (value <= 0.0) return "$label must be greater than 0"
        return null
    }

    private fun String?.blankToNull(): String? = this?.trim()?.ifEmpty { null }
}

/**
 * Manufacturer fluid lookup by make, model, year, and variant.
 * No verified automatic source covers these capacities, so lookup never
 * returns invented values.
 */
object ManufacturerFluidLookup {
    const val UNAVAILABLE_REASON: String =
        "No verified manufacturer source returns fuel, AdBlue, washer, brake, " +
            "hydraulic, power steering, engine oil, coolant, and transmission oil " +
            "capacities for a make, model, year, and variant."

    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    fun lookup(
        make: String,
        model: String,
        year: Int,
        variant: String?,
    ): VehicleFluids? = null
}
