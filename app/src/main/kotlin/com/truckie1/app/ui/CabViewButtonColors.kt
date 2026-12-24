package com.truckie1.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * CabView button fill and label colours.
 *
 * Dark filled primary uses [ColorScheme.primaryContainer] with
 * [ColorScheme.onPrimaryContainer] (white). [ColorScheme.onPrimary] is navy in
 * dark mode so amber CTAs stay readable, and must not label navy fills.
 * Outlined secondary labels stay navy in light mode and switch to on-surface
 * white in dark mode.
 *
 * Gherkin: features/cabview_redesign.feature
 */
object CabViewButtonColors {
    fun primaryContainer(scheme: ColorScheme, amber: Boolean): Color = if (amber) scheme.secondary else scheme.primaryContainer

    fun primaryLabel(scheme: ColorScheme, amber: Boolean): Color = if (amber) scheme.onSecondary else scheme.onPrimaryContainer

    fun secondaryLabel(scheme: ColorScheme): Color = if (isDark(scheme)) scheme.onSurface else CabViewPalette.Navy

    private fun isDark(scheme: ColorScheme): Boolean = scheme.background == CabViewPalette.Navy
}
