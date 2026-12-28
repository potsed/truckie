package com.truckie1.app.profiles

import com.truckie1.profiles.VehicleFluids

/**
 * Form strings for optional fluid capacities and specifications.
 * Blank values stay unset. Capacities are litres.
 */
data class VehicleFluidForm(
    val fuelCapacityL: String = "",
    val fuelSpec: String = "",
    val adBlueCapacityL: String = "",
    val adBlueSpec: String = "",
    val washerCapacityL: String = "",
    val washerSpec: String = "",
    val brakeFluidCapacityL: String = "",
    val brakeFluidSpec: String = "",
    val hydraulicFluidCapacityL: String = "",
    val hydraulicFluidSpec: String = "",
    val powerSteeringCapacityL: String = "",
    val powerSteeringSpec: String = "",
    val engineOilCapacityL: String = "",
    val engineOilSpec: String = "",
    val coolantCapacityL: String = "",
    val coolantSpec: String = "",
    val transmissionOilCapacityL: String = "",
    val transmissionOilSpec: String = "",
)

fun VehicleFluids.toForm(): VehicleFluidForm = VehicleFluidForm(
    fuelCapacityL = fuelCapacityL?.toString().orEmpty(),
    fuelSpec = fuelSpec.orEmpty(),
    adBlueCapacityL = adBlueCapacityL?.toString().orEmpty(),
    adBlueSpec = adBlueSpec.orEmpty(),
    washerCapacityL = washerCapacityL?.toString().orEmpty(),
    washerSpec = washerSpec.orEmpty(),
    brakeFluidCapacityL = brakeFluidCapacityL?.toString().orEmpty(),
    brakeFluidSpec = brakeFluidSpec.orEmpty(),
    hydraulicFluidCapacityL = hydraulicFluidCapacityL?.toString().orEmpty(),
    hydraulicFluidSpec = hydraulicFluidSpec.orEmpty(),
    powerSteeringCapacityL = powerSteeringCapacityL?.toString().orEmpty(),
    powerSteeringSpec = powerSteeringSpec.orEmpty(),
    engineOilCapacityL = engineOilCapacityL?.toString().orEmpty(),
    engineOilSpec = engineOilSpec.orEmpty(),
    coolantCapacityL = coolantCapacityL?.toString().orEmpty(),
    coolantSpec = coolantSpec.orEmpty(),
    transmissionOilCapacityL = transmissionOilCapacityL?.toString().orEmpty(),
    transmissionOilSpec = transmissionOilSpec.orEmpty(),
)
