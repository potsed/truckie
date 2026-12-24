package com.truckie1.app.ui

import com.truckie1.profiles.Vehicle

/**
 * Maps a Truckie [Vehicle] onto Linkt Brisbane toll classes.
 *
 * Official Linkt criteria (Brisbane):
 * https://www.linkt.com.au/help/travelling-toll-roads/vehicle-class/brisbane
 *
 * Motorcycle → class 1. Heavy commercial (3+ axles, articulated/bus, or GVM
 * over 4.5 t) → class 4. Two-axle commercial GVM 1.5–4.5 t → class 3.
 * Otherwise class 2. Null vehicle → no class (price Unavailable).
 *
 * Gherkin: features/allow_some_toll_list.feature
 */
object TollVehicleClassPolicy {
    const val VEHICLE_CLASS_MOTORCYCLE: String = "class_1_motorcycle"
    const val VEHICLE_CLASS_CAR: String = "class_2_car"
    const val VEHICLE_CLASS_LCV: String = "class_3_lcv"

    /** Linkt Brisbane HCV: rigid trucks with 3 or more axles. */
    const val HCV_MIN_AXLES: Int = 3
    const val LCV_AXLE_COUNT: Int = 2

    /** Linkt Brisbane LCV lower GVM bound (tonnes), exclusive of lighter cars. */
    const val LCV_MIN_GVM_T: Double = 1.5

    /** Linkt Brisbane LCV upper GVM bound (tonnes); above this is HCV. */
    const val LCV_MAX_GVM_T: Double = 4.5

    fun linktClass(vehicle: Vehicle?): String? {
        if (vehicle == null) return null
        val type = vehicle.vehicleType.trim().lowercase()
        return when {
            isMotorcycle(type) -> VEHICLE_CLASS_MOTORCYCLE
            isHeavyCommercial(vehicle, type) -> TollRoadFeePolicy.VEHICLE_CLASS_HCV
            isLightCommercial(vehicle) -> VEHICLE_CLASS_LCV
            else -> VEHICLE_CLASS_CAR
        }
    }

    private fun isMotorcycle(type: String): Boolean = type.contains("motorcycle") || type.contains("motorbike")

    private fun isHeavyCommercial(vehicle: Vehicle, type: String): Boolean {
        if (vehicle.axleCount >= HCV_MIN_AXLES) return true
        if (vehicle.gvmT > LCV_MAX_GVM_T) return true
        return type.contains("articulated") ||
            type.contains("semi") ||
            type.contains("b-double") ||
            type.contains("road train") ||
            type.contains("bus")
    }

    private fun isLightCommercial(vehicle: Vehicle): Boolean = vehicle.axleCount == LCV_AXLE_COUNT &&
        vehicle.gvmT > LCV_MIN_GVM_T &&
        vehicle.gvmT <= LCV_MAX_GVM_T
}
