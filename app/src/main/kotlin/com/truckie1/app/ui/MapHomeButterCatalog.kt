package com.truckie1.app.ui

/**
 * Project Butter — map-home recomposition / overlay thrash budgets.
 *
 * Location fixes update a narrow approach state for the route polyline only;
 * they must not bump the full-tree uiTick (which used to recreate autocomplete,
 * reload bridges, and rebind every GeoJSON source).
 *
 * Gherkin: features/project_butter_maphome.feature
 */
object MapHomeButterCatalog {
    /** GPS / fused fixes must not call the map-home uiTick bump. */
    const val bumpsUiTickOnLocationFix: Boolean = false

    /** Drive polyline approach via a dedicated Compose state, not uiTick. */
    const val narrowsLocationToApproachState: Boolean = true

    /** Autocomplete factory must not key on uiTick. */
    const val autocompleteStableAcrossLocationFixes: Boolean = true

    /**
     * Import progress snapshot lives under the floating [DataPackDownloadPill]
     * leaf (and Settings), never map-home / drawer (ATNA-169 / Project Butter).
     */
    const val importSnapshotScopedToBadgeLeaf: Boolean = true

    /**
     * Recenter / Navigation visibility (`followState.showsRecenter`) is read
     * inside the map-controls leaf only — not as an extra map-home root path.
     */
    const val mapControlsStateReadsScopedToLeaf: Boolean = true
}
