package com.truckie1.app.packs

enum class PackUpdatePackType {
    BRIDGE,
    TOLL,
    ADDRESS,
}

data class PackUpdateCheckResult(
    val examined: Set<PackUpdatePackType>,
    val downloadRequested: Set<PackUpdatePackType>,
)

/**
 * Shared pack update checker (pure — inject needs-update + request callbacks).
 * Unit tests use tiny fixtures; production wires real repos / WorkManager.
 */
class PackUpdateChecker(
    private val bridgeEnabled: Boolean,
    private val tollEnabled: Boolean,
    private val addressEnabled: Boolean,
    private val bridgeNeedsUpdate: () -> Boolean,
    private val tollNeedsUpdate: () -> Boolean,
    private val addressNeedsUpdate: () -> Boolean,
    private val requestDownload: (PackUpdatePackType) -> Unit,
    private val isCancelled: () -> Boolean = { false },
) {
    fun runCheck(): PackUpdateCheckResult {
        val examined = linkedSetOf<PackUpdatePackType>()
        val requested = linkedSetOf<PackUpdatePackType>()

        fun consider(
            type: PackUpdatePackType,
            enabled: Boolean,
            needsUpdate: () -> Boolean,
        ) {
            if (!enabled || isCancelled()) return
            examined.add(type)
            if (needsUpdate()) {
                requestDownload(type)
                requested.add(type)
            }
        }
        consider(PackUpdatePackType.BRIDGE, bridgeEnabled, bridgeNeedsUpdate)
        consider(PackUpdatePackType.TOLL, tollEnabled, tollNeedsUpdate)
        consider(PackUpdatePackType.ADDRESS, addressEnabled, addressNeedsUpdate)
        return PackUpdateCheckResult(examined = examined, downloadRequested = requested)
    }
}
