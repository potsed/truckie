package com.truckie1.app.ui

/**
 * Required legal disclaimer for low-bridge / restriction data (CabView).
 *
 * Shown once as a dismissible card before driving starts ("I understand"),
 * then persisted so it does not return. Settings keeps a short muted line.
 *
 * Daniel override vs Stitch "no disclaimers": this is the only commentary
 * allowed on Navigate / Settings.
 */
object LegalBridgeNoticeCatalog {
    const val PREFS_NAME: String = "truckie_cabview"
    const val KEY_DISMISSED: String = "legal_bridge_notice_dismissed"

    const val BODY: String =
        "Low bridge and restriction data comes from several sources and may " +
            "be incomplete or inaccurate. Always watch for low bridges and signs."

    /** Short Settings footer line (same meaning, one sentence pair). */
    const val SETTINGS_LINE: String =
        "Low bridge and restriction data may be incomplete or inaccurate. " +
            "Always watch for low bridges and signs."

    const val UNDERSTAND_LABEL: String = "I understand"
    const val TEST_TAG: String = "legal_bridge_notice"
    const val DISMISS_TEST_TAG: String = "legal_bridge_notice_dismiss"
    const val SETTINGS_LINE_TEST_TAG: String = "settings_legal_bridge_line"

    /**
     * Show the dismissible card when CabView is on, Navigate is active, and
     * the driver has not yet dismissed it.
     */
    fun shouldShowCard(
        cabViewEnabled: Boolean,
        navigating: Boolean,
        dismissed: Boolean,
    ): Boolean = cabViewEnabled && navigating && !dismissed

    fun shouldShowSettingsLine(cabViewEnabled: Boolean): Boolean = cabViewEnabled
}

interface LegalBridgeNoticeStore {
    fun isDismissed(): Boolean
    fun dismiss()
}

/** Unit-test store (no Android SharedPreferences). */
class InMemoryLegalBridgeNoticeStore(
    initiallyDismissed: Boolean = false,
) : LegalBridgeNoticeStore {
    private var dismissed = initiallyDismissed

    override fun isDismissed(): Boolean = dismissed

    override fun dismiss() {
        dismissed = true
    }
}
