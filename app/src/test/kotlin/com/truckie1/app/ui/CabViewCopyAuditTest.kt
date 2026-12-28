package com.truckie1.app.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.truckie1.app.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Gherkin: features/cabview_redesign.feature — commentary + Vehicle terminology.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class CabViewCopyAuditTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun vehicleTerminologyRejectsTruckNoun() {
        assertTrue(CabViewCopyAudit.containsForbiddenTruckNoun("Edit truck profile"))
        assertTrue(CabViewCopyAudit.containsForbiddenTruckNoun("Trucks list"))
        assertTrue(
            CabViewCopyAudit.containsForbiddenTruckNoun(
                "Applied on in-app Valhalla truck Navigate and Optimise.",
            ),
        )
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Vehicle profiles"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Truckie"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Navigation app"))
        assertFalse(CabViewCopyAudit.containsForbiddenTruckNoun("Add Vehicle"))
    }

    @Test
    fun cabViewVisibleLabelsAreCommentaryFreeAndVehicleClean() {
        CabViewCopyAudit.cabViewVisibleLabels.forEach { label ->
            assertTrue(
                "CabView label must be clean: $label",
                CabViewCopyAudit.assertCleanCabViewCopy(label),
            )
        }
    }

    @Test
    fun forbiddenCommentarySnippetsAreDetected() {
        CabViewCopyAudit.forbiddenCommentarySnippets.forEach { snippet ->
            assertTrue(
                "Snippet must match itself: $snippet",
                CabViewCopyAudit.containsForbiddenCommentary(snippet),
            )
        }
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
        assertTrue(CabViewCopyAudit.assertCleanCabViewCopy(LegalBridgeNoticeCatalog.BODY))
    }

    @Test
    fun cabViewStringResourcesAreCommentaryFree() {
        // Resources shown when ff_cabview_redesign is on (not flag-off rollback strings).
        val cabViewResIds = listOf(
            R.string.nav_home,
            R.string.nav_plan_trip,
            R.string.nav_vehicles,
            R.string.nav_driver,
            R.string.nav_settings,
            R.string.driver_title,
            R.string.driver_placeholder_body,
            R.string.driver_checks_entry,
            R.string.driver_notes_entry,
            R.string.vehicle_active_badge,
            R.string.no_vehicles_yet_cabview,
            R.string.add_vehicle_cabview,
            R.string.vehicle_section_identity,
            R.string.vehicle_section_dimensions,
            R.string.vehicle_section_mass,
            R.string.vehicle_section_toll,
            R.string.settings_nav_app_section_cabview,
            R.string.settings_nav_app_truckie_cabview,
            R.string.settings_toll_section_cabview,
            R.string.settings_appearance_label,
            R.string.settings_appearance_system,
            R.string.settings_appearance_light,
            R.string.settings_appearance_dark,
            R.string.settings_demo_mode_label,
            R.string.settings_licenses_label,
            R.string.settings_legal_obligations_label,
            R.string.legal_obligations_title,
            R.string.settings_toll_avoid_all,
            R.string.settings_toll_allow_some,
            R.string.settings_toll_allow_all,
            R.string.settings_toll_unavailable,
            R.string.legal_bridge_notice_body,
            R.string.legal_bridge_notice_understand,
            R.string.settings_legal_bridge_line,
            R.string.no_stops_yet_cabview,
            R.string.no_route_stops_yet_cabview,
            R.string.stop_kind_pickup_cabview,
            R.string.stop_kind_drop_off_cabview,
            R.string.add_stop_hint_cabview,
            R.string.route_name_cabview,
            R.string.add_or_find_stops_cabview,
            R.string.move_up_cabview,
            R.string.move_down_cabview,
            R.string.delete_cabview,
            R.string.add_stop_cabview,
            R.string.cargo_expand_cabview,
            R.string.cargo_collapse_cabview,
            R.string.create_route_title,
            R.string.navigate_route,
            R.string.run_optimize,
            R.string.optimize_fastest,
            R.string.optimize_cost_effective,
            R.string.blocked_route_title,
            R.string.edit_stops,
            R.string.edit_vehicle,
            R.string.demo_mode_pill_label,
            R.string.vehicle_profiles,
            R.string.home_title,
            R.string.settings,
            R.string.save,
            R.string.edit,
            R.string.confirm_route,
        )
        cabViewResIds.forEach { resId ->
            val value = context.getString(resId)
            assertTrue(
                "CabView string R must be clean: $value",
                CabViewCopyAudit.assertCleanCabViewCopy(value),
            )
        }
    }

    @Test
    fun legacyRollbackStringsStillContainForbiddenCommentary() {
        // Kept for flag-off; must remain detected so CabView never shows them.
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                context.getString(R.string.settings_stub_note),
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                context.getString(R.string.tap_row_set_active),
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                context.getString(R.string.verified_address_hint),
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                context.getString(R.string.optimize_for_vehicle),
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                context.getString(R.string.settings_demo_mode_note),
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenTruckNoun(
                context.getString(R.string.settings_toll_note),
            ),
        )
        assertTrue(
            CabViewCopyAudit.containsForbiddenCommentary(
                context.getString(R.string.stop_kind_pickup_load),
            ),
        )
    }
}
