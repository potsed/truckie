package com.truckie1.app.ui

import androidx.compose.ui.graphics.toArgb
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Gherkin: features/cabview_redesign.feature — ATNA-149 Phase 1.
 */
class CabViewCatalogTest {

    @Test
    fun flagKeyAndDefaults() {
        assertEquals("ff_cabview_redesign", FlagKeys.CABVIEW_REDESIGN)
        assertEquals(FlagKeys.CABVIEW_REDESIGN, CabViewCatalog.FLAG_KEY)
        assertFalse(CabViewCatalog.DEFAULT_ENABLED)
        assertTrue(CabViewCatalog.ENABLED_BY_DEFAULT_IN_DEBUG)
        assertFalse(CabViewCatalog.usesSpokeCloneLayout)
        assertTrue(CabViewCatalog.saysVehicleNeverTruck)
        assertTrue(CabViewCatalog.removesUnhelpfulCommentary)
        assertTrue(CabViewCatalog.keepsRequiredLegalDisclaimers)
        assertTrue(CabViewCatalog.supportsLightAndDark)
        assertTrue(CabViewCatalog.bundlesPlusJakartaSansAndInter)
        assertEquals("CabView", CabViewCatalog.DESIGN_SYSTEM_NAME)
        assertEquals("#0F1E36", CabViewCatalog.COURSE_POINTER_COLOR_HEX)
        assertTrue(CabViewCatalog.navigateButtonUsesAmber)
        assertTrue(CabViewCatalog.hidesVerifiedAddressHints)
        assertTrue(CabViewCatalog.hidesOptimizeLeadInCopy)
        assertTrue(CabViewCatalog.hidesListHomeAutoStatus)
        assertTrue(CabViewCatalog.hidesBottomTabBar)
        assertTrue(CabViewCatalog.showsDriverPlaceholder)
        assertTrue(CabViewCatalog.hidesTripClearanceLine)
        assertTrue(CabViewCatalog.collapsesAddStopCargoByDefault)
        assertTrue(CabViewCatalog.listHomeUsesCabViewLayout)
        assertTrue(CabViewCatalog.appliesCabViewXmlTheme)
        val flags = LocalFeatureFlags()
        assertFalse(CabViewCatalog.isEnabled(flags))
        CabViewCatalog.setEnabled(flags, true)
        assertTrue(CabViewCatalog.isEnabled(flags))
        assertTrue(CabViewCatalog.shouldHideCommentary(flags))
    }

    @Test
    fun lightAndDarkThemeTokensMatchCabViewPalette() {
        val light = CabViewColorScheme.light()
        assertEquals(CabViewPalette.Navy, light.primaryContainer)
        assertEquals(CabViewPalette.Amber, light.secondary)
        assertEquals(CabViewPalette.Surface, light.background)
        assertEquals(CabViewPalette.SurfaceLowest, light.surface)
        assertEquals(CabViewPalette.OnSurface, light.onSurface)
        val dark = CabViewColorScheme.dark()
        assertEquals(CabViewPalette.Navy, dark.background)
        assertEquals(CabViewPalette.NavyElevated, dark.surface)
        assertEquals(CabViewPalette.Amber, dark.secondary)
        assertTrue(
            "navy on white must be WCAG AA",
            contrastRatio(
                CabViewPalette.Navy.toArgb(),
                CabViewPalette.OnPrimary.toArgb(),
            ) >= 4.5,
        )
        assertEquals(36, CabViewTypographyTokens.displayLgSizeSp)
        assertEquals(17, CabViewTypographyTokens.bodyLgSizeSp)
        assertEquals(8, CabViewSpacing.sm.value.toInt())
        assertEquals(56, CabViewSpacing.primaryCabAction.value.toInt())
    }

    @Test
    fun appearanceResolverFollowsSystemLightDark() {
        assertFalse(
            CabViewThemeResolver.useDark(ThemeAppearanceMode.LIGHT, systemDark = true),
        )
        assertTrue(
            CabViewThemeResolver.useDark(ThemeAppearanceMode.DARK, systemDark = false),
        )
        assertTrue(
            CabViewThemeResolver.useDark(ThemeAppearanceMode.SYSTEM, systemDark = true),
        )
        assertFalse(
            CabViewThemeResolver.useDark(ThemeAppearanceMode.SYSTEM, systemDark = false),
        )
    }

    @Test
    fun vehicleProfilePillFormatsHeightAndMass() {
        assertEquals("4.3m  42.5t", VehicleProfilePillFormatter.format(4.3, 42.5))
        assertEquals("4m  12t", VehicleProfilePillFormatter.format(4.0, 12.0))
        assertEquals(null, VehicleProfilePillFormatter.format(null, 12.0))
        assertEquals(null, VehicleProfilePillFormatter.format(4.3, null))
    }

    private fun contrastRatio(colorA: Int, colorB: Int): Double {
        val l1 = relativeLuminance(colorA)
        val l2 = relativeLuminance(colorB)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(value: Int): Double {
            val s = value / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel((color shr 16) and 0xFF)
        val g = channel((color shr 8) and 0xFF)
        val b = channel(color and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
