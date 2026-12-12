package com.truckie1.app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truckie1.app.R

/**
 * CabView design tokens from Stitch project CabView
 * (assets/2f10ebcef37c4d38a209902cd907a9db). Pure values for unit tests.
 */
object CabViewPalette {
    val Navy = Color(0xFF0F1E36)
    val NavyElevated = Color(0xFF162B4D)
    val Amber = Color(0xFFF59E0B)
    val AmberPressed = Color(0xFFD97706)
    val AmberContainer = Color(0xFFFEA619)
    val Slate = Color(0xFF64748B)
    val Divider = Color(0xFFF1F5F9)
    val Surface = Color(0xFFF8F9FF)
    val SurfaceLowest = Color(0xFFFFFFFF)
    val SurfaceContainer = Color(0xFFE5EEFF)
    val SurfaceContainerHigh = Color(0xFFDCE9FF)
    val OnSurface = Color(0xFF0B1C30)
    val OnSurfaceVariant = Color(0xFF44474D)
    val Outline = Color(0xFF75777E)
    val OutlineVariant = Color(0xFFC5C6CE)
    val Error = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnPrimary = Color(0xFFFFFFFF)
    val DarkOutline = Color(0x1FFFFFFF) // rgba(255,255,255,0.12)
    val AmbientShadow = Color(0x290F1E36) // rgba(15,30,54,0.16)
}

object CabViewSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val gutter: Dp = 12.dp
    val margin: Dp = 16.dp
    val minTouch: Dp = 48.dp
    val primaryCabAction: Dp = 56.dp
    val inputHeight: Dp = 52.dp
    val listRowMin: Dp = 56.dp
    val chipHeight: Dp = 48.dp
    val floatingControl: Dp = 48.dp
}

object CabViewShapes {
    val control = RoundedCornerShape(8.dp)
    val card = RoundedCornerShape(16.dp)
    val sheetTop = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val pill = RoundedCornerShape(percent = 50)
}

object CabViewFonts {
    val PlusJakartaSans: FontFamily = FontFamily(
        Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    )
    val Inter: FontFamily = FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )
}

object CabViewColorScheme {
    fun light(): ColorScheme = lightColorScheme(
        primary = CabViewPalette.Navy,
        onPrimary = CabViewPalette.OnPrimary,
        primaryContainer = CabViewPalette.Navy,
        onPrimaryContainer = CabViewPalette.OnPrimary,
        secondary = CabViewPalette.Amber,
        onSecondary = CabViewPalette.Navy,
        secondaryContainer = CabViewPalette.AmberContainer,
        onSecondaryContainer = CabViewPalette.Navy,
        tertiary = CabViewPalette.NavyElevated,
        onTertiary = CabViewPalette.OnPrimary,
        background = CabViewPalette.Surface,
        onBackground = CabViewPalette.OnSurface,
        surface = CabViewPalette.SurfaceLowest,
        onSurface = CabViewPalette.OnSurface,
        surfaceVariant = CabViewPalette.SurfaceContainer,
        onSurfaceVariant = CabViewPalette.OnSurfaceVariant,
        outline = CabViewPalette.Outline,
        outlineVariant = CabViewPalette.OutlineVariant,
        error = CabViewPalette.Error,
        errorContainer = CabViewPalette.ErrorContainer,
        onError = CabViewPalette.OnPrimary,
        surfaceContainerHigh = CabViewPalette.SurfaceContainerHigh,
        surfaceContainer = CabViewPalette.SurfaceContainer,
        surfaceContainerLowest = CabViewPalette.SurfaceLowest,
    )

    fun dark(): ColorScheme = darkColorScheme(
        primary = CabViewPalette.Amber,
        onPrimary = CabViewPalette.Navy,
        primaryContainer = CabViewPalette.NavyElevated,
        onPrimaryContainer = CabViewPalette.OnPrimary,
        secondary = CabViewPalette.Amber,
        onSecondary = CabViewPalette.Navy,
        secondaryContainer = CabViewPalette.AmberContainer,
        onSecondaryContainer = CabViewPalette.Navy,
        tertiary = CabViewPalette.NavyElevated,
        onTertiary = CabViewPalette.OnPrimary,
        background = CabViewPalette.Navy,
        onBackground = CabViewPalette.OnPrimary,
        surface = CabViewPalette.NavyElevated,
        onSurface = CabViewPalette.OnPrimary,
        surfaceVariant = CabViewPalette.NavyElevated,
        onSurfaceVariant = Color(0xFFC5C6CE),
        outline = CabViewPalette.DarkOutline,
        outlineVariant = Color(0x14FFFFFF),
        error = CabViewPalette.Error,
        errorContainer = CabViewPalette.ErrorContainer,
        onError = CabViewPalette.OnPrimary,
        surfaceContainerHigh = CabViewPalette.NavyElevated,
        surfaceContainer = CabViewPalette.NavyElevated,
        surfaceContainerLowest = CabViewPalette.Navy,
    )
}

object CabViewTypographyTokens {
    val displayLgSizeSp: Int = 36
    val displayLgMobileSizeSp: Int = 32
    val headlineLgSizeSp: Int = 28
    val headlineMdSizeSp: Int = 22
    val headlineSmSizeSp: Int = 18
    val bodyLgSizeSp: Int = 17
    val bodyMdSizeSp: Int = 15
    val bodySmSizeSp: Int = 13
    val labelLgSizeSp: Int = 15
    val labelMdSizeSp: Int = 13
    val labelSmSizeSp: Int = 11

    fun material(): Typography {
        val headline = CabViewFonts.PlusJakartaSans
        val body = CabViewFonts.Inter
        return Typography(
            displayLarge = TextStyle(
                fontFamily = headline,
                fontWeight = FontWeight.Bold,
                fontSize = displayLgSizeSp.sp,
                lineHeight = 40.sp,
                letterSpacing = (-0.02).sp,
            ),
            displayMedium = TextStyle(
                fontFamily = headline,
                fontWeight = FontWeight.Bold,
                fontSize = displayLgMobileSizeSp.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.02).sp,
            ),
            headlineLarge = TextStyle(
                fontFamily = headline,
                fontWeight = FontWeight.Bold,
                fontSize = headlineLgSizeSp.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.01).sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = headline,
                fontWeight = FontWeight.SemiBold,
                fontSize = headlineMdSizeSp.sp,
                lineHeight = 28.sp,
            ),
            headlineSmall = TextStyle(
                fontFamily = headline,
                fontWeight = FontWeight.SemiBold,
                fontSize = headlineSmSizeSp.sp,
                lineHeight = 24.sp,
            ),
            titleLarge = TextStyle(
                fontFamily = headline,
                fontWeight = FontWeight.SemiBold,
                fontSize = headlineMdSizeSp.sp,
                lineHeight = 28.sp,
            ),
            titleMedium = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.SemiBold,
                fontSize = labelLgSizeSp.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.01.sp,
            ),
            titleSmall = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.SemiBold,
                fontSize = labelMdSizeSp.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.02.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Medium,
                fontSize = bodyLgSizeSp.sp,
                lineHeight = 24.sp,
            ),
            bodyMedium = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Normal,
                fontSize = bodyMdSizeSp.sp,
                lineHeight = 22.sp,
            ),
            bodySmall = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Normal,
                fontSize = bodySmSizeSp.sp,
                lineHeight = 18.sp,
            ),
            labelLarge = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.SemiBold,
                fontSize = labelLgSizeSp.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.01.sp,
            ),
            labelMedium = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.SemiBold,
                fontSize = labelMdSizeSp.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.02.sp,
            ),
            labelSmall = TextStyle(
                fontFamily = body,
                fontWeight = FontWeight.Bold,
                fontSize = labelSmSizeSp.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.04.sp,
            ),
        )
    }
}

/**
 * Formats the glanceable Vehicle limit pill (height + mass).
 * Example: `4.3m  42.5t`
 */
object VehicleProfilePillFormatter {
    fun format(heightM: Double?, massT: Double?): String? {
        if (heightM == null || massT == null) return null
        if (heightM <= 0.0 || massT <= 0.0) return null
        val h = trimNum(heightM)
        val m = trimNum(massT)
        return "${h}m  ${m}t"
    }

    private fun trimNum(value: Double): String {
        val asInt = value.toInt().toDouble()
        return if (value == asInt) {
            asInt.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", value)
        }
    }
}
