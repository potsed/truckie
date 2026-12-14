package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gherkin: features/cabview_redesign.feature — commentary + Vehicle terminology.
 */
class CabViewCopyAuditTest {

    @Test
    fun vehicleTerminologyRejectsTruckNoun() {
        assertTrue(CabViewCopyAudit.containsForbiddenTruckNoun("Edit truck profile"))
        assertTrue(CabViewCopyAudit.containsForbiddenTruckNoun("Trucks list"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Vehicle profiles"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Truckie"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Navigation app"))
    }

    @Test
    fun cabViewSettingsLabelsAreCommentaryFree() {
        CabViewCopyAudit.cabViewSettingsAllowedLabels.forEach { label ->
            assertFalse(
                "Allowed CabView label must not carry forbidden commentary: $label",
                CabViewCopyAudit.containsForbiddenCommentary(label),
            )
        }
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                "Offline maps land in a later milestone.",
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                "Use sample vehicles and routes instead of your saved data.",
            ),
        )
    }

    @Test
    fun legalNoticeIsNotForbiddenCommentary() {
        assertFalse(
            CabViewCopyAudit.containsForbiddenCommentary(LegalBridgeNoticeCatalog.BODY),
        )
        assertFalse(
            CabViewCopyAudit.containsForbiddenCommentary(
                LegalBridgeNoticeCatalog.SETTINGS_LINE,
            ),
        )
    }
}
