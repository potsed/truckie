package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * AU toll-roads pack catalog + Allow-some readiness (ATNA-131).
 *
 * Defaults **on**. Flag remains for later configurations. This catalog exposes
 * stable pack road ids/names. Individual choices: [TollRoadSelection].
 *
 * Gherkin: features/au_toll_roads_pack.feature
 */
object TollRoadCatalog {
    const val FLAG_KEY: String = FlagKeys.AU_TOLL_ROADS_PACK

    const val DEFAULT_ENABLED: Boolean = AuTollRoadsPack.DEFAULT_ENABLED
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = AuTollRoadsPack.ENABLED_BY_DEFAULT_IN_DEBUG

    data class AllowSomeRoadCandidate(
        val id: String,
        val name: String,
        val state: String,
        val operatorId: String,
    )

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.AU_TOLL_ROADS_PACK)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.AU_TOLL_ROADS_PACK, enabled)
    }

    /**
     * Roads the driver may later allowlist under Allow-some.
     * Empty when the flag is off.
     */
    fun allowSomeCandidates(
        flags: FeatureFlags,
        pack: TollRoadPack?,
    ): List<AllowSomeRoadCandidate> {
        if (!isEnabled(flags) || pack == null) return emptyList()
        return pack.roads.map {
            AllowSomeRoadCandidate(
                id = it.id,
                name = it.name,
                state = it.state,
                operatorId = it.operatorId,
            )
        }
    }
}
