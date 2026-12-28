package com.truckie1.profiles

import kotlin.math.min
import kotlin.math.round

/**
 * Vehicle definition fields. Metres and tonnes are stored to 3 decimal places.
 * Official Australian plated terms on this model are GVM and GCM.
 *
 * Kerb weight is the mandatory operating baseline: unladen vehicle with full
 * fuel and all fluids. Tare is an optional registration reference.
 */
data class VehicleDefinitionDraft(
    val rego: String,
    val make: String,
    val model: String,
    val year: Int,
    val unladenHeightM: Double,
    val widthM: Double,
    val lengthM: Double,
    val kerbWeightT: Double,
    val gvmT: Double,
    val axleCount: Int,
    val presetId: String? = null,
    val myCode: String? = null,
    val vin: String? = null,
    val bodyType: String? = null,
    val tareT: Double? = null,
    val sundriesAllowanceT: Double? = null,
    val roofAccessoryOffsetM: Double = VehicleDefinitionRules.DEFAULT_ROOF_OFFSET_M,
    val wheelbaseM: Double? = null,
    val rearOverhangM: Double? = null,
    val gcmT: Double? = null,
    val brakedTowingT: Double? = null,
    val maxTowballT: Double? = null,
    val maxSingleAxleLoadT: Double? = null,
    val fluids: VehicleFluids = VehicleFluids(),
    val networkScheme: String = VehicleDefinitionRules.DEFAULT_NETWORK_SCHEME,
    val isHazmat: Boolean = false,
    val hardwareUnitId: String? = null,
    val vehicleType: String? = null,
)

/**
 * Validated vehicle definition plus calculated values. Calculated values are
 * never typed by the driver.
 */
data class VehicleDefinition(
    val rego: String,
    val make: String,
    val model: String,
    val year: Int,
    val unladenHeightM: Double,
    val widthM: Double,
    val lengthM: Double,
    val kerbWeightT: Double,
    val gvmT: Double,
    val axleCount: Int,
    val presetId: String?,
    val myCode: String?,
    val vin: String?,
    val bodyType: String?,
    val tareT: Double?,
    val sundriesAllowanceT: Double,
    val roofAccessoryOffsetM: Double,
    val wheelbaseM: Double?,
    val rearOverhangM: Double?,
    val gcmT: Double?,
    val brakedTowingT: Double?,
    val maxTowballT: Double?,
    val maxSingleAxleLoadT: Double?,
    val fluids: VehicleFluids,
    val networkScheme: String,
    val isHazmat: Boolean,
    val hardwareUnitId: String?,
    val vehicleType: String?,
) {
    val totalUnladenHeightM: Double
        get() = VehicleDefinitionRules.round3(unladenHeightM + roofAccessoryOffsetM)

    val readyToWorkMassT: Double
        get() = VehicleDefinitionRules.round3(kerbWeightT + sundriesAllowanceT)

    /** Remaining GVM cargo. Negative when ready-to-work weight is already over GVM. */
    val maxLegalCargoT: Double
        get() = VehicleDefinitionRules.round3(gvmT - readyToWorkMassT)

    val vehicleOverloaded: Boolean
        get() = readyToWorkMassT > gvmT

    val isHeavyVehicle: Boolean
        get() = gvmT > VehicleDefinitionRules.HEAVY_VEHICLE_GVM_T

    val estimatedMaxAxleT: Double
        get() = maxSingleAxleLoadT ?: (gvmT / axleCount)

    val maxLegalRearOverhangM: Double?
        get() = wheelbaseM?.let {
            VehicleDefinitionRules.round3(
                min(
                    it * VehicleDefinitionRules.REAR_OVERHANG_WHEELBASE_FRACTION,
                    VehicleDefinitionRules.REAR_OVERHANG_CAP_M,
                ),
            )
        }

    val requiredLicenceClass: String
        get() = VehicleDefinitionRules.requiredLicenceClass(
            gvmT = gvmT,
            axleCount = axleCount,
            gcmT = gcmT,
        )

    val enclosedBody: Boolean
        get() = VehicleDefinitionRules.isEnclosedBody(bodyType)
}

/** Live trip dimensions and weights. Calculated, never typed. */
data class VehicleLiveTrip(
    val effectiveHeightM: Double,
    val effectiveWidthM: Double,
    val effectiveLengthM: Double,
    val effectiveMassT: Double,
    val remainingPayloadT: Double,
) {
    companion object {
        fun from(
            definition: VehicleDefinition,
            cargoHeightM: Double = 0.0,
            cargoWidthM: Double = 0.0,
            cargoLengthM: Double = 0.0,
            cargoWeightT: Double = 0.0,
            trailerWeightT: Double = 0.0,
        ): VehicleLiveTrip {
            val height = if (definition.enclosedBody) {
                definition.totalUnladenHeightM
            } else {
                maxOf(definition.totalUnladenHeightM, cargoHeightM)
            }
            val effective = VehicleDefinitionRules.round3(
                definition.readyToWorkMassT + cargoWeightT + trailerWeightT,
            )
            return VehicleLiveTrip(
                effectiveHeightM = VehicleDefinitionRules.round3(height),
                effectiveWidthM = VehicleDefinitionRules.round3(maxOf(definition.widthM, cargoWidthM)),
                effectiveLengthM = VehicleDefinitionRules.round3(maxOf(definition.lengthM, cargoLengthM)),
                effectiveMassT = effective,
                remainingPayloadT = VehicleDefinitionRules.round3(
                    definition.maxLegalCargoT - cargoWeightT - trailerWeightT,
                ),
            )
        }
    }
}

object VehicleDefinitionRules {
    const val DEFAULT_ROOF_OFFSET_M: Double = 0.0
    const val DEFAULT_NETWORK_SCHEME: String = "GENERAL_ACCESS"
    const val HEAVY_VEHICLE_GVM_T: Double = 4.500
    const val LIGHT_RIGID_MAX_GVM_T: Double = 8.000
    const val SUNDRIES_LIGHT_T: Double = 0.160
    const val SUNDRIES_OVER_4_5_T: Double = 0.230
    const val SUNDRIES_OVER_16_T: Double = 0.310
    const val SUNDRIES_GCM_OVER_32_T: Double = 0.460
    const val COMBINATION_GCM_T: Double = 32.000
    const val MEDIUM_GVM_T: Double = 16.000
    const val REAR_OVERHANG_WHEELBASE_FRACTION: Double = 0.60
    const val REAR_OVERHANG_CAP_M: Double = 3.700
    const val MIN_YEAR: Int = 1970
    const val MIN_UNLADEN_HEIGHT_M: Double = 1.000
    const val MIN_WIDTH_M: Double = 1.200
    const val MAX_WIDTH_M: Double = 3.500
    const val MIN_LENGTH_M: Double = 3.000
    const val MAX_LENGTH_M: Double = 53.500
    const val MIN_KERB_WEIGHT_T: Double = 0.500
    const val MIN_AXLE_COUNT: Int = 2
    const val MAX_AXLE_COUNT: Int = 12
    const val VIN_LENGTH: Int = 17
    const val ROUND_SCALE: Double = 1000.0
    private val REGO_PATTERN = Regex("^[A-Z0-9]+$")

    sealed class Result {
        data class Ok(val definition: VehicleDefinition) : Result()
        data class Err(val message: String) : Result()
    }

    fun round3(value: Double): Double = round(value * ROUND_SCALE) / ROUND_SCALE

    /**
     * Default sundries allowance. GCM is checked first when the driver entered it.
     */
    fun defaultSundriesAllowanceT(gvmT: Double, gcmT: Double?): Double = when {
        gcmT != null && gcmT > COMBINATION_GCM_T -> SUNDRIES_GCM_OVER_32_T
        gvmT > MEDIUM_GVM_T -> SUNDRIES_OVER_16_T
        gvmT > HEAVY_VEHICLE_GVM_T -> SUNDRIES_OVER_4_5_T
        else -> SUNDRIES_LIGHT_T
    }

    fun validate(draft: VehicleDefinitionDraft, currentYear: Int): Result {
        validationError(draft, currentYear)?.let { return Result.Err(it) }
        return Result.Ok(toDefinition(draft))
    }

    private fun validationError(draft: VehicleDefinitionDraft, currentYear: Int): String? = identityError(draft, currentYear)
        ?: measureError(draft)
        ?: optionalError(draft)

    private fun identityError(draft: VehicleDefinitionDraft, currentYear: Int): String? {
        val rego = Vehicle.normalizeRego(draft.rego)
        if (rego.isEmpty()) return "Rego is required"
        if (!rego.matches(REGO_PATTERN)) return "Rego must be letters and numbers"
        if (!AustralianVehicleMakes.isListedOrCustom(draft.make.trim())) return "Make is required"
        if (draft.model.trim().isEmpty()) return "Model is required"
        if (draft.year !in MIN_YEAR..(currentYear + 1)) {
            return "Year must be between $MIN_YEAR and ${currentYear + 1}"
        }
        val vin = draft.vin.blankToNull()?.uppercase()
        if (vin != null && (vin.length != VIN_LENGTH || !vin.matches(REGO_PATTERN))) {
            return "VIN must be 17 letters or numbers"
        }
        return null
    }

    private fun measureError(draft: VehicleDefinitionDraft): String? {
        val height = round3(draft.unladenHeightM)
        val width = round3(draft.widthM)
        val length = round3(draft.lengthM)
        val kerb = round3(draft.kerbWeightT)
        val gvm = round3(draft.gvmT)
        if (height <= MIN_UNLADEN_HEIGHT_M) return "Unladen height must be greater than 1.000 m"
        if (width < MIN_WIDTH_M || width > MAX_WIDTH_M) return "Width must be 1.200 to 3.500 m"
        if (length < MIN_LENGTH_M || length > MAX_LENGTH_M) return "Length must be 3.000 to 53.500 m"
        if (kerb <= MIN_KERB_WEIGHT_T) return "Kerb weight must be greater than 0.500 t"
        if (gvm <= kerb) return "GVM must be greater than kerb weight"
        if (draft.axleCount !in MIN_AXLE_COUNT..MAX_AXLE_COUNT) return "Axles must be 2 to 12"
        return null
    }

    private fun optionalError(draft: VehicleDefinitionDraft): String? = ratingError(draft)
        ?: dimensionOptionError(draft)
        ?: draft.fluids.validationError()

    private fun ratingError(draft: VehicleDefinitionDraft): String? {
        val gcm = draft.gcmT?.let { round3(it) }
        val gvm = round3(draft.gvmT)
        if (gcm != null && gcm < gvm) return "GCM must be at least GVM"
        if (round3(draft.roofAccessoryOffsetM) < 0.0) return "Roof accessory offset cannot be negative"
        val tare = draft.tareT?.let { round3(it) }
        if (tare != null && tare <= 0.0) return "Tare must be greater than 0"
        val sundries = draft.sundriesAllowanceT?.let { round3(it) }
        if (sundries != null && sundries < 0.0) return "Sundries allowance cannot be negative"
        return null
    }

    private fun dimensionOptionError(draft: VehicleDefinitionDraft): String? = optionalPositive(draft.wheelbaseM, "Wheelbase")
        ?: optionalNonNegative(draft.rearOverhangM, "Rear overhang")
        ?: optionalPositive(draft.brakedTowingT, "Braked towing")
        ?: optionalPositive(draft.maxTowballT, "Max towball")
        ?: optionalPositive(draft.maxSingleAxleLoadT, "Max single axle load")

    private fun toDefinition(draft: VehicleDefinitionDraft): VehicleDefinition {
        val gvm = round3(draft.gvmT)
        val gcm = draft.gcmT?.let { round3(it) }
        val sundries = draft.sundriesAllowanceT?.let { round3(it) }
            ?: defaultSundriesAllowanceT(gvm, gcm)
        return VehicleDefinition(
            rego = Vehicle.normalizeRego(draft.rego),
            make = draft.make.trim(),
            model = draft.model.trim(),
            year = draft.year,
            unladenHeightM = round3(draft.unladenHeightM),
            widthM = round3(draft.widthM),
            lengthM = round3(draft.lengthM),
            kerbWeightT = round3(draft.kerbWeightT),
            gvmT = gvm,
            axleCount = draft.axleCount,
            presetId = draft.presetId.blankToNull(),
            myCode = draft.myCode.blankToNull(),
            vin = draft.vin.blankToNull()?.uppercase(),
            bodyType = draft.bodyType.blankToNull(),
            tareT = draft.tareT?.let { round3(it) },
            sundriesAllowanceT = sundries,
            roofAccessoryOffsetM = round3(draft.roofAccessoryOffsetM),
            wheelbaseM = draft.wheelbaseM?.let { round3(it) },
            rearOverhangM = draft.rearOverhangM?.let { round3(it) },
            gcmT = gcm,
            brakedTowingT = draft.brakedTowingT?.let { round3(it) },
            maxTowballT = draft.maxTowballT?.let { round3(it) },
            maxSingleAxleLoadT = draft.maxSingleAxleLoadT?.let { round3(it) },
            fluids = draft.fluids.rounded(),
            networkScheme = draft.networkScheme.trim().ifEmpty { DEFAULT_NETWORK_SCHEME },
            isHazmat = draft.isHazmat,
            hardwareUnitId = draft.hardwareUnitId.blankToNull(),
            vehicleType = draft.vehicleType.blankToNull(),
        )
    }

    /**
     * Australian licence class from GVM, axle count, and GCM.
     * GVM at or below 4.5 t is C. At or below 8.0 t is LR. Above 8.0 t with
     * 2 axles is MR. GCM above 32 t is HC. Otherwise HR.
     */
    fun requiredLicenceClass(
        gvmT: Double,
        axleCount: Int,
        gcmT: Double?,
    ): String {
        if (gvmT <= HEAVY_VEHICLE_GVM_T) return "C"
        if (gvmT <= LIGHT_RIGID_MAX_GVM_T) return "LR"
        if (axleCount <= 2) return "MR"
        if (gcmT != null && gcmT > COMBINATION_GCM_T) return "HC"
        return "HR"
    }

    fun isEnclosedBody(bodyType: String?): Boolean {
        val key = bodyType?.trim()?.uppercase()?.replace(' ', '_') ?: return false
        return key == "PANEL_VAN" || key == "PANTECH"
    }

    private fun optionalPositive(value: Double?, label: String): String? {
        if (value == null) return null
        if (value <= 0.0) return "$label must be greater than 0"
        return null
    }

    private fun optionalNonNegative(value: Double?, label: String): String? {
        if (value == null) return null
        if (value < 0.0) return "$label cannot be negative"
        return null
    }

    private fun String?.blankToNull(): String? = this?.trim()?.ifEmpty { null }
}

/**
 * Makes commonly registered in Australia, plus any custom make the driver types.
 * This is a convenience list, not an official registration extract.
 */
object AustralianVehicleMakes {
    val listed: List<String> = listOf(
        "Ford",
        "Holden",
        "Toyota",
        "Isuzu",
        "Hino",
        "Fuso",
        "Mitsubishi",
        "Mercedes-Benz",
        "Volvo",
        "Kenworth",
        "Mack",
        "Scania",
        "Iveco",
        "UD",
        "Freightliner",
        "Western Star",
        "Hyundai",
        "LDV",
        "Volkswagen",
        "Fiat",
        "Renault",
        "Nissan",
        "Mazda",
    )

    fun isListedOrCustom(make: String): Boolean = make.trim().isNotEmpty()
}

/** Maps a validated definition onto the stored [Vehicle] used by routing. */
fun VehicleDefinition.toVehicle(
    nickname: String,
    vehicleType: String,
    electronicTollTagSerial: String?,
    existingMassT: Double?,
    existingTareT: Double?,
    notes: String? = null,
): Vehicle {
    val storedGcm = gcmT ?: gvmT
    val storedTare = tareT ?: existingTareT ?: kerbWeightT
    return Vehicle(
        rego = rego,
        nickname = nickname.trim().ifEmpty { rego },
        vehicleType = vehicleType.trim().ifEmpty { bodyType ?: "Rigid" },
        make = make,
        model = model,
        year = year,
        heightM = totalUnladenHeightM,
        widthM = widthM,
        lengthM = lengthM,
        massT = existingMassT ?: readyToWorkMassT,
        tareT = storedTare,
        gvmT = gvmT,
        gcmT = storedGcm,
        axleCount = axleCount,
        networkClass = networkScheme,
        notes = notes,
        electronicTollTagSerial = electronicTollTagSerial,
        unladenHeightM = unladenHeightM,
        presetId = presetId,
        myCode = myCode,
        vin = vin,
        bodyType = bodyType,
        roofAccessoryOffsetM = roofAccessoryOffsetM,
        wheelbaseM = wheelbaseM,
        rearOverhangM = rearOverhangM,
        gcmEnteredT = gcmT,
        brakedTowingT = brakedTowingT,
        maxTowballT = maxTowballT,
        maxSingleAxleLoadT = maxSingleAxleLoadT,
        kerbWeightT = kerbWeightT,
        tareEnteredT = tareT,
        sundriesAllowanceT = sundriesAllowanceT,
        fluids = fluids,
        networkScheme = networkScheme,
        isHazmat = isHazmat,
        hardwareUnitId = hardwareUnitId,
    )
}
