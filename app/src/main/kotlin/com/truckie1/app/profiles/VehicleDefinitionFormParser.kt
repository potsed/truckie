package com.truckie1.app.profiles

import com.truckie1.profiles.Vehicle
import com.truckie1.profiles.VehicleDefinitionDraft
import com.truckie1.profiles.VehicleDefinitionRules
import com.truckie1.profiles.VehicleFluids
import com.truckie1.profiles.toVehicle

/**
 * Parses the definition form. The driver is not asked for Mass (t).
 * Existing saved [Vehicle.massT] and legacy tare are kept when present.
 */
object VehicleDefinitionFormParser {
    data class Input(
        val rego: String,
        val nickname: String = "",
        val vehicleType: String = "",
        val make: String,
        val model: String,
        val year: String,
        val unladenHeightM: String,
        val widthM: String,
        val lengthM: String,
        val kerbWeightT: String,
        val gvmT: String,
        val axleCount: String,
        val presetId: String = "",
        val myCode: String = "",
        val vin: String = "",
        val bodyType: String = "",
        val tareT: String = "",
        val sundriesAllowanceT: String = "",
        val roofAccessoryOffsetM: String = "",
        val wheelbaseM: String = "",
        val rearOverhangM: String = "",
        val gcmT: String = "",
        val brakedTowingT: String = "",
        val maxTowballT: String = "",
        val maxSingleAxleLoadT: String = "",
        val networkScheme: String = "",
        val isHazmat: Boolean = false,
        val hardwareUnitId: String = "",
        val electronicTollTagSerial: String = "",
        val fluids: VehicleFluidForm = VehicleFluidForm(),
    )

    sealed class Result {
        data class Ok(val vehicle: Vehicle) : Result()
        data class Err(val message: String) : Result()
    }

    fun parse(
        input: Input,
        currentYear: Int,
        existingMassT: Double? = null,
        existingTareT: Double? = null,
    ): Result {
        val required = parseRequired(input)
        val optional = parseOptional(input)
        val fluids = parseFluids(input.fluids)
        if (required is ParsedDraft.Err) return Result.Err(required.message)
        if (optional is ParsedDraft.Err) return Result.Err(optional.message)
        if (fluids is ParsedFluids.Err) return Result.Err(fluids.message)
        if (required !is ParsedDraft.Required || optional !is ParsedDraft.Optional) {
            return Result.Err("Vehicle fields could not be read")
        }
        if (fluids !is ParsedFluids.Ok) return Result.Err("Vehicle fields could not be read")
        val draft = required.withOptional(input, optional, fluids.value)
        return when (val checked = VehicleDefinitionRules.validate(draft, currentYear)) {
            is VehicleDefinitionRules.Result.Err -> Result.Err(checked.message)

            is VehicleDefinitionRules.Result.Ok -> Result.Ok(
                checked.definition.toVehicle(
                    nickname = input.nickname,
                    vehicleType = input.vehicleType,
                    electronicTollTagSerial = input.electronicTollTagSerial.trim().ifEmpty { null },
                    existingMassT = existingMassT,
                    existingTareT = existingTareT,
                ),
            )
        }
    }

    private sealed class ParsedDraft {
        data class Required(
            val year: Int,
            val height: Double,
            val width: Double,
            val length: Double,
            val kerb: Double,
            val gvm: Double,
            val axles: Int,
        ) : ParsedDraft() {
            fun withOptional(
                input: Input,
                optional: Optional,
                fluids: VehicleFluids,
            ): VehicleDefinitionDraft = VehicleDefinitionDraft(
                rego = input.rego,
                make = input.make,
                model = input.model,
                year = year,
                unladenHeightM = height,
                widthM = width,
                lengthM = length,
                kerbWeightT = kerb,
                gvmT = gvm,
                axleCount = axles,
                presetId = input.presetId,
                myCode = input.myCode,
                vin = input.vin,
                bodyType = input.bodyType,
                tareT = optional.tare,
                sundriesAllowanceT = optional.sundries,
                roofAccessoryOffsetM = optional.roof
                    ?: VehicleDefinitionRules.DEFAULT_ROOF_OFFSET_M,
                wheelbaseM = optional.wheelbase,
                rearOverhangM = optional.overhang,
                gcmT = optional.gcm,
                brakedTowingT = optional.towing,
                maxTowballT = optional.towball,
                maxSingleAxleLoadT = optional.axleLoad,
                fluids = fluids,
                networkScheme = input.networkScheme.ifBlank {
                    VehicleDefinitionRules.DEFAULT_NETWORK_SCHEME
                },
                isHazmat = input.isHazmat,
                hardwareUnitId = input.hardwareUnitId,
                vehicleType = input.vehicleType,
            )
        }

        data class Optional(
            val tare: Double?,
            val sundries: Double?,
            val roof: Double?,
            val wheelbase: Double?,
            val overhang: Double?,
            val gcm: Double?,
            val towing: Double?,
            val towball: Double?,
            val axleLoad: Double?,
        ) : ParsedDraft()

        data class Err(val message: String) : ParsedDraft()
    }

    private fun parseRequired(input: Input): ParsedDraft {
        val year = input.year.toIntOrNull() ?: return ParsedDraft.Err("Year must be a number")
        val height = input.unladenHeightM.toDoubleOrNull()
            ?: return ParsedDraft.Err("Unladen height must be a number")
        val width = input.widthM.toDoubleOrNull() ?: return ParsedDraft.Err("Width must be a number")
        val length = input.lengthM.toDoubleOrNull() ?: return ParsedDraft.Err("Length must be a number")
        val kerb = input.kerbWeightT.toDoubleOrNull()
            ?: return ParsedDraft.Err("Kerb weight must be a number")
        val gvm = input.gvmT.toDoubleOrNull() ?: return ParsedDraft.Err("GVM must be a number")
        val axles = input.axleCount.toIntOrNull() ?: return ParsedDraft.Err("Axles must be a number")
        return ParsedDraft.Required(year, height, width, length, kerb, gvm, axles)
    }

    private fun parseOptional(input: Input): ParsedDraft {
        val tare = optionalNumber(input.tareT, "Tare")
        val sundries = optionalNumber(input.sundriesAllowanceT, "Sundries allowance")
        val roof = optionalNumber(input.roofAccessoryOffsetM, "Roof accessory offset")
        val wheelbase = optionalNumber(input.wheelbaseM, "Wheelbase")
        val overhang = optionalNumber(input.rearOverhangM, "Rear overhang")
        val gcm = optionalNumber(input.gcmT, "GCM")
        val towing = optionalNumber(input.brakedTowingT, "Braked towing")
        val towball = optionalNumber(input.maxTowballT, "Max towball")
        val axleLoad = optionalNumber(input.maxSingleAxleLoadT, "Max single axle load")
        val error = listOf(tare, sundries, roof, wheelbase, overhang, gcm, towing, towball, axleLoad)
            .filterIsInstance<ParsedNumber.Err>()
            .firstOrNull()
        if (error != null) return ParsedDraft.Err(error.message)
        return ParsedDraft.Optional(
            tare = tare.okValue(),
            sundries = sundries.okValue(),
            roof = roof.okValue(),
            wheelbase = wheelbase.okValue(),
            overhang = overhang.okValue(),
            gcm = gcm.okValue(),
            towing = towing.okValue(),
            towball = towball.okValue(),
            axleLoad = axleLoad.okValue(),
        )
    }

    private sealed class ParsedFluids {
        data class Ok(val value: VehicleFluids) : ParsedFluids()
        data class Err(val message: String) : ParsedFluids()
    }

    private fun parseFluids(form: VehicleFluidForm): ParsedFluids {
        val fuel = optionalNumber(form.fuelCapacityL, "Fuel capacity")
        val adBlue = optionalNumber(form.adBlueCapacityL, "AdBlue capacity")
        val washer = optionalNumber(form.washerCapacityL, "Window washer capacity")
        val brake = optionalNumber(form.brakeFluidCapacityL, "Brake fluid capacity")
        val hydraulic = optionalNumber(form.hydraulicFluidCapacityL, "Hydraulic fluid capacity")
        val steering = optionalNumber(form.powerSteeringCapacityL, "Power steering fluid capacity")
        val oil = optionalNumber(form.engineOilCapacityL, "Engine oil capacity")
        val coolant = optionalNumber(form.coolantCapacityL, "Coolant capacity")
        val transmission = optionalNumber(form.transmissionOilCapacityL, "Transmission oil capacity")
        val error = listOf(fuel, adBlue, washer, brake, hydraulic, steering, oil, coolant, transmission)
            .filterIsInstance<ParsedNumber.Err>()
            .firstOrNull()
        if (error != null) return ParsedFluids.Err(error.message)
        return ParsedFluids.Ok(
            VehicleFluids(
                fuelCapacityL = fuel.okValue(),
                fuelSpec = form.fuelSpec,
                adBlueCapacityL = adBlue.okValue(),
                adBlueSpec = form.adBlueSpec,
                washerCapacityL = washer.okValue(),
                washerSpec = form.washerSpec,
                brakeFluidCapacityL = brake.okValue(),
                brakeFluidSpec = form.brakeFluidSpec,
                hydraulicFluidCapacityL = hydraulic.okValue(),
                hydraulicFluidSpec = form.hydraulicFluidSpec,
                powerSteeringCapacityL = steering.okValue(),
                powerSteeringSpec = form.powerSteeringSpec,
                engineOilCapacityL = oil.okValue(),
                engineOilSpec = form.engineOilSpec,
                coolantCapacityL = coolant.okValue(),
                coolantSpec = form.coolantSpec,
                transmissionOilCapacityL = transmission.okValue(),
                transmissionOilSpec = form.transmissionOilSpec,
            ),
        )
    }

    private fun ParsedNumber.okValue(): Double? = when (this) {
        is ParsedNumber.Ok -> value
        is ParsedNumber.Err -> error(message)
    }

    private sealed class ParsedNumber {
        data class Ok(val value: Double?) : ParsedNumber()
        data class Err(val message: String) : ParsedNumber()
    }

    private fun optionalNumber(raw: String, label: String): ParsedNumber {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedNumber.Ok(null)
        val value = trimmed.toDoubleOrNull() ?: return ParsedNumber.Err("$label must be a number")
        return ParsedNumber.Ok(value)
    }
}
