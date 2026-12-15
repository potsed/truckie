package com.truckie1.app.packs

/**
 * Global pack update check frequency (ATNA-187).
 *
 * Options are Daily / Weekly / Monthly only — there is no Off
 * (bridge / map updates are safety-relevant).
 */
enum class PackUpdateFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    ;

    companion object {
        val OPTIONS: List<PackUpdateFrequency> = entries.toList()

        fun parse(
            raw: String?,
            default: PackUpdateFrequency = PackUpdateFrequency.MONTHLY,
        ): PackUpdateFrequency = runCatching { valueOf(raw!!.trim().uppercase()) }
            .getOrDefault(default)
    }
}
