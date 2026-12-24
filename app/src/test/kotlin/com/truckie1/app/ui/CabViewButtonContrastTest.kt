package com.truckie1.app.ui

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Gherkin: features/cabview_redesign.feature — dark-mode button label contrast.
 * Pure JVM — no android.graphics (not mocked in local unit tests).
 */
class CabViewButtonContrastTest {

    @Test
    fun darkFilledPrimaryLabelContrastsWithNavyContainer() {
        val scheme = CabViewColorScheme.dark()
        val fill = CabViewButtonColors.primaryContainer(scheme, amber = false)
        val label = CabViewButtonColors.primaryLabel(scheme, amber = false)
        assertEquals(scheme.primaryContainer, fill)
        assertEquals(scheme.onPrimaryContainer, label)
        assertTrue(
            "Dark filled primary label must contrast with navy container (got ${contrastRatio(fill.toArgb(), label.toArgb())})",
            contrastRatio(fill.toArgb(), label.toArgb()) >= 4.5,
        )
    }

    @Test
    fun darkOutlinedSecondaryLabelContrastsWithDarkBackground() {
        val scheme = CabViewColorScheme.dark()
        val label = CabViewButtonColors.secondaryLabel(scheme)
        val background = scheme.background
        assertTrue(
            "Dark outlined secondary label must contrast with dark background (got ${contrastRatio(background.toArgb(), label.toArgb())})",
            contrastRatio(background.toArgb(), label.toArgb()) >= 4.5,
        )
    }

    @Test
    fun amberPrimaryKeepsNavyLabelOnAmberFill() {
        val dark = CabViewColorScheme.dark()
        val light = CabViewColorScheme.light()
        assertEquals(CabViewPalette.Amber, CabViewButtonColors.primaryContainer(dark, amber = true))
        assertEquals(CabViewPalette.Navy, CabViewButtonColors.primaryLabel(dark, amber = true))
        assertEquals(CabViewPalette.Amber, CabViewButtonColors.primaryContainer(light, amber = true))
        assertEquals(CabViewPalette.Navy, CabViewButtonColors.primaryLabel(light, amber = true))
        assertTrue(
            contrastRatio(
                CabViewButtonColors.primaryContainer(dark, amber = true).toArgb(),
                CabViewButtonColors.primaryLabel(dark, amber = true).toArgb(),
            ) >= 4.5,
        )
    }

    @Test
    fun lightModeKeepsWhiteOnNavyAndNavyOutlinedLabels() {
        val scheme = CabViewColorScheme.light()
        assertEquals(CabViewPalette.Navy, CabViewButtonColors.primaryContainer(scheme, amber = false))
        assertEquals(CabViewPalette.OnPrimary, CabViewButtonColors.primaryLabel(scheme, amber = false))
        assertEquals(CabViewPalette.Navy, CabViewButtonColors.secondaryLabel(scheme))
        assertTrue(
            contrastRatio(
                CabViewButtonColors.primaryContainer(scheme, amber = false).toArgb(),
                CabViewButtonColors.primaryLabel(scheme, amber = false).toArgb(),
            ) >= 4.5,
        )
        assertTrue(
            contrastRatio(
                scheme.surface.toArgb(),
                CabViewButtonColors.secondaryLabel(scheme).toArgb(),
            ) >= 4.5,
        )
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
