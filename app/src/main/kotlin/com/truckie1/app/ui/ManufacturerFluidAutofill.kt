package com.truckie1.app.ui

import com.truckie1.app.profiles.FluidLookupQuery
import com.truckie1.app.profiles.ManufacturerFluidDataset
import com.truckie1.app.profiles.ManufacturerFluidEntry
import com.truckie1.app.profiles.vehicleFluidFields

/** Transient form tracking. Saved and driver-edited fluid values are never replaced. */
data class ManufacturerFluidState(
    val enabled: Boolean = false,
    val variantId: String? = null,
    val autoFilled: Map<String, String> = emptyMap(),
    val edited: Set<String> = emptySet(),
    val matchModelDetails: Boolean = false,
)

internal object ManufacturerFluidAutofill {
    fun candidates(
        state: VehicleEditFormState,
        dataset: ManufacturerFluidDataset,
    ): List<ManufacturerFluidEntry> = dataset.candidates(query(state))

    fun update(
        previous: VehicleEditFormState,
        next: VehicleEditFormState,
        dataset: ManufacturerFluidDataset,
    ): VehicleEditFormState {
        if (!enabled(next)) return next
        val changedFields = vehicleFluidFields
            .filter { it.get(previous.fluids) != it.get(next.fluids) }
            .map { it.key }
        val tracking = next.manufacturerFluids.copy(
            edited = previous.manufacturerFluids.edited + changedFields,
        )
        val tracked = next.copy(manufacturerFluids = tracking)
        val lookupChanged = query(previous) != query(next) ||
            previous.manufacturerFluids.variantId != next.manufacturerFluids.variantId
        if (!lookupChanged) return tracked

        val candidates = candidates(tracked, dataset)
        val variant = tracking.variantId?.takeIf { id -> candidates.any { it.id == id } }
        return refresh(tracked.copy(manufacturerFluids = tracking.copy(variantId = variant)), dataset)
    }

    fun refresh(state: VehicleEditFormState, dataset: ManufacturerFluidDataset): VehicleEditFormState {
        if (!enabled(state)) return state
        val values = dataset.values(query(state), state.manufacturerFluids.variantId)
        var fluids = state.fluids
        val autoFilled = mutableMapOf<String, String>()
        vehicleFluidFields.forEach { field ->
            val current = field.get(fluids)
            val tracking = state.manufacturerFluids
            val wasAutomatic = field.key in tracking.autoFilled
            val replaceable = field.key !in tracking.edited && (current.isBlank() || wasAutomatic)
            if (replaceable) {
                val value = values[field.key].orEmpty()
                fluids = field.set(fluids, value)
                if (value.isNotEmpty()) autoFilled[field.key] = value
            }
        }
        return state.copy(
            fluids = fluids,
            manufacturerFluids = state.manufacturerFluids.copy(autoFilled = autoFilled),
        )
    }

    fun enabled(state: VehicleEditFormState): Boolean = state.showVehicleDefinitionFields && state.manufacturerFluids.enabled

    private fun query(state: VehicleEditFormState) = FluidLookupQuery(
        make = state.make,
        model = state.model,
        year = state.year,
        wheelbaseM = state.wheelbaseM,
        matchModelDetails = state.manufacturerFluids.matchModelDetails,
    )
}
