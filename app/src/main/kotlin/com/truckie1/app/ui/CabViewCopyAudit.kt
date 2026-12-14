package com.truckie1.app.ui

/**
 * Static copy audits for CabView (TDD). UI strings must say Vehicle (never Truck
 * as a product noun) and must not surface unhelpful commentary when CabView is on.
 */
object CabViewCopyAudit {
    private val truckWord = Regex("""\btrucks?\b""", RegexOption.IGNORE_CASE)

    /**
     * Commentary / stub phrases that CabView Settings and Navigate must not show.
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
    )

    /**
     * True when [text] uses Truck/Trucks as a product noun.
     * Allows the product name Truckie (matched first and removed).
     */
    fun containsForbiddenTruckNoun(text: String): Boolean {
        val scrubbed = text.replace("Truckie", " ", ignoreCase = true)
        return truckWord.containsMatchIn(scrubbed)
    }

    fun containsForbiddenCommentary(text: String): Boolean =
        forbiddenCommentarySnippets.any { text.contains(it, ignoreCase = true) }

    /** CabView Settings surfaces that remain after commentary removal. */
    val cabViewSettingsAllowedLabels: Set<String> = setOf(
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
        LegalBridgeNoticeCatalog.SETTINGS_LINE,
    )
}
