package com.truckie1.app.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared measurements for every Settings control. See docs/settings-layout.md. */
object SettingsDimens {
    val rowMinHeight: Dp = 64.dp
    val rowPaddingHorizontal: Dp = CabViewSpacing.md
    val rowPaddingVertical: Dp = CabViewSpacing.gutter
    val rowGap: Dp = CabViewSpacing.md
    val valueGap: Dp = 2.dp
    val groupGap: Dp = CabViewSpacing.lg
    val pageEnd: Dp = CabViewSpacing.xl
    val iconTile: Dp = 40.dp
    val buttonMinWidth: Dp = 112.dp
    val border: Dp = 1.dp
}

/** Settings colours derived from the active theme. */
data class SettingsColors(
    val card: Color,
    val line: Color,
    val outline: Color,
    val track: Color,
    val error: Color,
    val errorTrack: Color,
) {
    companion object {
        private val DarkOutline = Color(0xFFA9B4C6)
        private val DarkError = Color(0xFFFFB4AB)
        private val DarkErrorTrack = Color(0xFF5C1A1A)

        fun of(scheme: ColorScheme): SettingsColors = when (scheme.background) {
            CabViewPalette.Navy ->
                SettingsColors(
                    card = scheme.surface,
                    line = CabViewPalette.DarkOutline,
                    outline = DarkOutline,
                    track = CabViewPalette.Navy,
                    error = DarkError,
                    errorTrack = DarkErrorTrack,
                )

            CabViewPalette.Surface ->
                SettingsColors(
                    card = scheme.surface,
                    line = CabViewPalette.SurfaceContainerHigh,
                    outline = CabViewPalette.Outline,
                    track = CabViewPalette.SurfaceContainer,
                    error = scheme.error,
                    errorTrack = scheme.errorContainer,
                )

            else ->
                SettingsColors(
                    card = scheme.surface,
                    line = TruckiePalette.Sky,
                    outline = CabViewPalette.Outline,
                    track = TruckiePalette.Sky,
                    error = scheme.error,
                    errorTrack = scheme.errorContainer,
                )
        }
    }
}

/** Applies the shared Settings type scale in both the phone and CabView looks. */
@Composable
fun SettingsTheme(content: @Composable () -> Unit) {
    val field = AddressFieldStyle(shape = CabViewShapes.control, colors = settingsFieldColors())
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = remember { CabViewTypographyTokens.material() },
    ) {
        CompositionLocalProvider(LocalAddressFieldStyle provides field, content = content)
    }
}

@Composable
internal fun settingsColors(): SettingsColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { SettingsColors.of(scheme) }
}

@Composable
fun settingsFieldColors(): TextFieldColors {
    val colors = settingsColors()
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.card,
        unfocusedContainerColor = colors.card,
        unfocusedBorderColor = colors.outline,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
    )
}

/** Overrides the look of [StopFirstAddressField] inside a themed area. */
data class AddressFieldStyle(
    val shape: Shape,
    val colors: TextFieldColors,
)

val LocalAddressFieldStyle = staticCompositionLocalOf<AddressFieldStyle?> { null }
