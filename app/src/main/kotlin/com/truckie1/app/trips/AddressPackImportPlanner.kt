package com.truckie1.app.trips

/**
 * Plans nearest-first, skip-complete G-NAF state imports.
 * In-progress checkpoints are consumed when that state's turn arrives (resume).
 */
data class AddressPackImportCheckpoint(
    val state: String,
    val version: String,
    val rowsCommitted: Int,
)

data class AddressPackImportPlan(
    val orderedStates: List<String>,
    val pending: List<OwnedAddressPack.StatePackSpec>,
    val alreadyComplete: Int,
    val totalStates: Int,
)

object AddressPackImportPlanner {
    fun plan(
        specs: List<OwnedAddressPack.StatePackSpec>,
        completedVersions: Map<String, String>,
        checkpoints: Map<String, AddressPackImportCheckpoint> = emptyMap(),
        location: GeoPoint? = null,
        registrationState: String? = null,
    ): AddressPackImportPlan {
        // Checkpoints are applied during importStateJson resume; planner only
        // needs them so callers can surface "resuming STATE" in progress UI.
        checkpoints.size
        val ordered = AddressPackImportOrder.orderSpecs(
            specs = specs,
            location = location,
            registrationState = registrationState,
        )
        val pending = ordered.filter { spec ->
            val state = spec.state.trim().uppercase()
            val doneVersion = completedVersions[state]
            doneVersion == null || doneVersion != spec.remoteVersion
        }
        return AddressPackImportPlan(
            orderedStates = ordered.map { it.state.trim().uppercase() },
            pending = pending,
            alreadyComplete = ordered.size - pending.size,
            totalStates = ordered.size,
        )
    }
}
