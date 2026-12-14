package com.truckie1.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.truckie1.app.settings.ThemeAppearanceMode

/**
 * High-contrast Truckie palette (PR #6 intent): navy chrome/text, sky surfaces,
 * white labels on filled primary buttons. Retained when CabView is off.
 */
object TruckiePalette {
    val Navy = Color(0xFF0B1F33)
    val Amber = Color(0xFFE0A100)
    val Sky = Color(0xFFD8E6F2)
    val OnPrimary = Color(0xFFFFFFFF)
    val Surface = Color(0xFFFFFFFF)
}

object TruckieColorScheme {
    fun light(): ColorScheme = lightColorScheme(
        primary = TruckiePalette.Navy,
        onPrimary = TruckiePalette.OnPrimary,
        primaryContainer = TruckiePalette.Navy,
        onPrimaryContainer = TruckiePalette.OnPrimary,
        secondary = TruckiePalette.Amber,
        onSecondary = TruckiePalette.Navy,
        background = TruckiePalette.Sky,
        onBackground = TruckiePalette.Navy,
        surface = TruckiePalette.Surface,
        onSurface = TruckiePalette.Navy,
        surfaceVariant = TruckiePalette.Sky,
        onSurfaceVariant = TruckiePalette.Navy,
    )
}

/**
 * Catalog of Compose-hosted screen Activities and obsolete XML layouts removed
 * in the migration. NavHost-only (ATNA-74): [MainActivity] is the sole host.
 */
object ComposeScreenCatalog {
    val activitySimpleNames: List<String> = listOf(
        "MainActivity",
    )

    val deletedLayoutResourceNames: List<String> = listOf(
        "activity_main",
        "activity_vehicle_list",
        "activity_vehicle_edit",
        "activity_trip_stops",
        "activity_add_stop",
        "activity_blocked_route",
        "item_vehicle_row",
        "item_trip_stop_row",
    )

    /** Theme.Truckie is NoActionBar; content uses WindowInsets padding. */
    const val usesActionBar: Boolean = false
    const val usesEdgeToEdgeInsets: Boolean = true
}

/** True when CabView redesign tokens / components are active. */
val LocalCabViewEnabled = staticCompositionLocalOf { false }

/**
 * Resolves whether dark colors should apply for CabView Appearance.
 */
object CabViewThemeResolver {
    fun useDark(
        mode: ThemeAppearanceMode,
        systemDark: Boolean,
    ): Boolean = when (mode) {
        ThemeAppearanceMode.SYSTEM -> systemDark
        ThemeAppearanceMode.LIGHT -> false
        ThemeAppearanceMode.DARK -> true
    }
}

@Composable
fun TruckieTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    cabViewEnabled: Boolean = false,
    appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val colorScheme: ColorScheme
    val typography: Typography
    if (cabViewEnabled) {
        val dark = CabViewThemeResolver.useDark(appearanceMode, darkTheme)
        colorScheme = if (dark) CabViewColorScheme.dark() else CabViewColorScheme.light()
        typography = CabViewTypographyTokens.material()
    } else {
        // Legacy product UI is the light high-contrast scheme until CabView is on.
        colorScheme = TruckieColorScheme.light()
        typography = Typography()
    }
    CompositionLocalProvider(LocalCabViewEnabled provides cabViewEnabled) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
