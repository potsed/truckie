package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags

/**
 * Map-home Recenter + Navigation (orientation lock) attach to the map layer
 * so the route drag sheet draws over them (ATNA-170).
 *
 * Compose Box children later in the tree paint above earlier ones — these
 * controls must be composed **before** the sheet Surface, as map-layer
 * content. Sizes / spacing / styling stay on [MapChromeIconControls].
 *
 * Gherkin: features/map_controls_under_drawer.feature
 */
object MapControlsUnderDrawerCatalog {
    const val FLAG_KEY: String = FlagKeys.MAP_CONTROLS_UNDER_DRAWER

    /** Defaults on — drawer-over-controls is select-user SoT. */
    const val DEFAULT_ENABLED: Boolean = true
    const val ENABLED_BY_DEFAULT_IN_DEBUG: Boolean = true

    const val attachesControlsToMapLayer: Boolean = true
    const val drawerDrawsAboveMapControls: Boolean = true
    const val controlsFloatAboveDrawer: Boolean = false
    const val keepsExistingSizesSpacingAndStyling: Boolean = true
    const val introducesCommentaryText: Boolean = false
    /** Project Butter: `followState.showsRecenter` only in the controls leaf. */
    const val scopesFollowStateReadsToLeaf: Boolean = true

    val endPaddingDp: Int = MapChromeIconControls.endPaddingDp
    val recenterBottomPaddingDp: Int = MapChromeIconControls.bottomPaddingAboveNavBarsDp
    val orientationLockBottomPaddingWhenRecenterHiddenDp: Int =
        MapChromeIconControls.bottomPaddingAboveNavBarsDp
    val orientationLockBottomPaddingWhenRecenterVisibleDp: Int =
        MapChromeIconControls.bottomPaddingAboveNavBarsDp +
            MapChromeIconControls.stackedControlStepDp

    fun isEnabled(flags: FeatureFlags): Boolean =
        flags.isEnabled(FlagKeys.MAP_CONTROLS_UNDER_DRAWER)

    fun setEnabled(flags: LocalFeatureFlags, enabled: Boolean) {
        flags.setEnabled(FlagKeys.MAP_CONTROLS_UNDER_DRAWER, enabled)
    }
}

/**
 * Pure Compose chrome stack order for map-home (bottom → top).
 */
object MapControlsUnderDrawer {
    enum class ChromeLayer {
        MapSurface,
        /** Recenter + Navigation orientation lock — map-attached. */
        MapAttachedControls,
        OverflowMenu,
        NextDestinationBanner,
        RouteDragSheet,
        LegalBridgeNotice,
    }

    /** Bottom → top when [MapControlsUnderDrawerCatalog] is enabled. */
    fun chromeBottomToTop(): List<ChromeLayer> = listOf(
        ChromeLayer.MapSurface,
        ChromeLayer.MapAttachedControls,
        ChromeLayer.OverflowMenu,
        ChromeLayer.NextDestinationBanner,
        ChromeLayer.RouteDragSheet,
        ChromeLayer.LegalBridgeNotice,
    )

    fun drawerDrawsAboveMapControls(
        order: List<ChromeLayer> = chromeBottomToTop(),
    ): Boolean {
        val controls = order.indexOf(ChromeLayer.MapAttachedControls)
        val sheet = order.indexOf(ChromeLayer.RouteDragSheet)
        return controls >= 0 && sheet >= 0 && controls < sheet
    }

    fun controlsFloatAboveDrawer(
        order: List<ChromeLayer> = chromeBottomToTop(),
    ): Boolean = !drawerDrawsAboveMapControls(order)
}
