package com.truckie1.app.profiles

/** Access to individual fluid form fields by their bundled dataset key. */
internal class FluidField(
    val key: String,
    val get: (VehicleFluidForm) -> String,
    val set: (VehicleFluidForm, String) -> VehicleFluidForm,
)

internal val vehicleFluidFields: List<FluidField> = listOf(
    FluidField("fuelCapacityL", { it.fuelCapacityL }, { f, v -> f.copy(fuelCapacityL = v) }),
    FluidField("fuelSpec", { it.fuelSpec }, { f, v -> f.copy(fuelSpec = v) }),
    FluidField("adBlueCapacityL", { it.adBlueCapacityL }, { f, v -> f.copy(adBlueCapacityL = v) }),
    FluidField("adBlueSpec", { it.adBlueSpec }, { f, v -> f.copy(adBlueSpec = v) }),
    FluidField("washerCapacityL", { it.washerCapacityL }, { f, v -> f.copy(washerCapacityL = v) }),
    FluidField("washerSpec", { it.washerSpec }, { f, v -> f.copy(washerSpec = v) }),
    FluidField("brakeFluidCapacityL", { it.brakeFluidCapacityL }, { f, v -> f.copy(brakeFluidCapacityL = v) }),
    FluidField("brakeFluidSpec", { it.brakeFluidSpec }, { f, v -> f.copy(brakeFluidSpec = v) }),
    FluidField(
        "hydraulicFluidCapacityL",
        { it.hydraulicFluidCapacityL },
        { f, v -> f.copy(hydraulicFluidCapacityL = v) },
    ),
    FluidField("hydraulicFluidSpec", { it.hydraulicFluidSpec }, { f, v -> f.copy(hydraulicFluidSpec = v) }),
    FluidField(
        "powerSteeringCapacityL",
        { it.powerSteeringCapacityL },
        { f, v -> f.copy(powerSteeringCapacityL = v) },
    ),
    FluidField("powerSteeringSpec", { it.powerSteeringSpec }, { f, v -> f.copy(powerSteeringSpec = v) }),
    FluidField("engineOilCapacityL", { it.engineOilCapacityL }, { f, v -> f.copy(engineOilCapacityL = v) }),
    FluidField("engineOilSpec", { it.engineOilSpec }, { f, v -> f.copy(engineOilSpec = v) }),
    FluidField("coolantCapacityL", { it.coolantCapacityL }, { f, v -> f.copy(coolantCapacityL = v) }),
    FluidField("coolantSpec", { it.coolantSpec }, { f, v -> f.copy(coolantSpec = v) }),
    FluidField(
        "transmissionOilCapacityL",
        { it.transmissionOilCapacityL },
        { f, v -> f.copy(transmissionOilCapacityL = v) },
    ),
    FluidField("transmissionOilSpec", { it.transmissionOilSpec }, { f, v -> f.copy(transmissionOilSpec = v) }),
)
