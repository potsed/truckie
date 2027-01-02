package com.truckie1.app.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat

private const val LIGHT_BACKGROUND = 0.5f

/** Matches status bar icons to the Settings top bar and restores them on exit. */
@Suppress("DEPRECATION")
@Composable
fun SettingsStatusBar(
    activity: Activity,
    background: Color,
) {
    DisposableEffect(activity, background) {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val previousLight = controller.isAppearanceLightStatusBars
        val previousColor = window.statusBarColor
        controller.isAppearanceLightStatusBars = background.luminance() > LIGHT_BACKGROUND
        window.statusBarColor = background.toArgb()
        onDispose {
            controller.isAppearanceLightStatusBars = previousLight
            window.statusBarColor = previousColor
        }
    }
}
