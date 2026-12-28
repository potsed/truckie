package com.truckie1.app.ui

/**
 * Static copy audits for CabView (TDD). UI strings must say Vehicle (never Truck
 * as a product noun) and must not surface unhelpful commentary when CabView is on.
 */
object CabViewCopyAudit {
    private val truckWord = Regex("""\btrucks?\b""", RegexOption.IGNORE_CASE)

    /**
     * Commentary / stub / help phrases that must not appear on CabView surfaces.
     * Includes legacy string bodies kept for flag-off rollback.
     */
    val forbiddenCommentarySnippets: Set<String> = setOf(
        "Offline maps land in a later milestone",
        "path-stub",
        "degraded stub",
        "Tap row = set active",
        "Third-party libraries, map data, and attribution",
        "Use sample vehicles and routes instead of your saved data",
        "Truckie always calculates the route in-app via PathRouter",
        "Applied on in-app Valhalla truck Navigate and Optimise",
        "Leave blank for video-matching rates",
        "Choose a verified suggestion",
        "free-text addresses are not allowed",
        "Optimize for this vehicle",
        "Tap + to add one",
        "Tap + Add stop",
        "will appear here",
        "Android Auto: flag",
        "Android Auto: available",
        "Android Auto requires API",
        "Sample data is read-only",
        "optional handoff after the constrained path",
        "Inventory source: assets/licenses",
        "Pickup / load",
        "Drop-off / unload",
    )

    /**
     * Labels / copy that CabView surfaces are allowed to show (spot-check set).
     * Must stay commentary-free and Vehicle-terminology clean.
     */
    val cabViewVisibleLabels: Set<String> = setOf(
        "Navigation app",
        "Truckie",
        "Google Maps",
        "Tolls",
        "Avoid all",
        "Allow some",
        "Allow all",
        "Unavailable",
        "Appearance",
        "System",
        "Light",
        "Dark",
        "Demo mode",
        "Licenses",
        "Legal obligations",
        "Vehicle profiles",
        "Add Vehicle",
        "No Vehicles yet",
        "Active",
        "Identity",
        "Dimensions",
        "Mass ratings",
        "Toll tag",
        "Driver",
        "Checks",
        "Notes",
        "No licence on file",
        "Pickup",
        "Drop-off",
        "No stops yet",
        "Add stop",
        "Route name",
        "Navigate",
        "Optimize",
        "Up",
        "Down",
        "Delete",
        "Create route",
        "Confirm",
        "Save",
        "Edit",
        "Settings",
        "Home",
        "Trip",
        "Vehicles",
        DemoModePillCatalog.LABEL,
        DataPackDownloadPillCatalog.TITLE,
        PackDownloadCancelCatalog.CANCEL_LABEL,
        AddressPackSettingsCatalog.SECTION_TITLE,
        AddressPackSettingsCatalog.DOWNLOAD_LABEL,
        AddressPackSettingsCatalog.INSTALLED_LABEL,
        com.truckie1.app.trips.MissingAddressPackPrompt.TITLE,
        com.truckie1.app.trips.MissingAddressPackPrompt.ACTION_LABEL,
        LegalBridgeNoticeCatalog.SETTINGS_LINE,
        LegalBridgeNoticeCatalog.BODY,
        LegalBridgeNoticeCatalog.UNDERSTAND_LABEL,
        AddressPackDownloadNoticeCatalog.BODY,
        AddressPackDownloadNoticeCatalog.UNDERSTAND_LABEL,
        PackDownloadTermsNoticeCatalog.ACKNOWLEDGMENT_BODY,
        PackDownloadTermsNoticeCatalog.UNDERSTAND_LABEL,
        PackDownloadTermsNoticeCatalog.OBLIGATIONS_LABEL,
    )

    /** @deprecated Use [cabViewVisibleLabels]. */
    val cabViewSettingsAllowedLabels: Set<String>
        get() = cabViewVisibleLabels.filter {
            it in setOf(
                "Navigation app",
                "Truckie",
                "Google Maps",
                "Tolls",
                "Avoid all",
                "Allow some",
                "Allow all",
                "Appearance",
                "System",
                "Light",
                "Dark",
                "Demo mode",
                "Licenses",
                "Legal obligations",
                LegalBridgeNoticeCatalog.SETTINGS_LINE,
            )
        }.toSet()

    /**
     * True when [text] uses Truck/Trucks as a product noun.
     * Allows the product name Truckie (matched first and removed).
     */
    fun containsForbiddenTruckNoun(text: String): Boolean {
        val scrubbed = text.replace("Truckie", " ", ignoreCase = true)
        return truckWord.containsMatchIn(scrubbed)
    }

    fun containsForbiddenCommentary(text: String): Boolean = forbiddenCommentarySnippets.any { text.contains(it, ignoreCase = true) }

    /** Assert CabView-visible copy is clean. */
    fun assertCleanCabViewCopy(text: String): Boolean = !containsForbiddenCommentary(text) && !containsForbiddenTruckNoun(text)
}
