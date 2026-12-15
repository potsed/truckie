package com.truckie1.app.packs

/**
 * Pre-download free-space check (tiny pure logic — inject usable bytes in tests).
 *
 * Required bytes = ceil(expectedBytes × [PackFreeSpaceCatalog.ROOM_FACTOR]).
 * When [enabled] is false, always allows.
 */
object PackFreeSpaceGate {
    sealed class Decision {
        data object Allow : Decision()

        data class Refuse(
            val reason: String,
            val requiredBytes: Long,
            val usableBytes: Long,
        ) : Decision()
    }

    fun requiredBytes(
        expectedBytes: Long,
        roomFactor: Double = PackFreeSpaceCatalog.ROOM_FACTOR,
    ): Long {
        if (expectedBytes <= 0L) return 0L
        return kotlin.math.ceil(expectedBytes.toDouble() * roomFactor).toLong()
    }

    fun check(
        expectedBytes: Long,
        usableBytes: Long,
        enabled: Boolean = true,
        roomFactor: Double = PackFreeSpaceCatalog.ROOM_FACTOR,
    ): Decision {
        if (!enabled) return Decision.Allow
        val required = requiredBytes(expectedBytes, roomFactor)
        if (usableBytes >= required) return Decision.Allow
        return Decision.Refuse(
            reason = "Not enough free space: need $required bytes (1.3×), have $usableBytes",
            requiredBytes = required,
            usableBytes = usableBytes,
        )
    }
}
