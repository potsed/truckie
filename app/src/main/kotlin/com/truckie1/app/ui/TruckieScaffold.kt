package com.truckie1.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.truckie1.app.TruckieApp
import com.truckie1.app.settings.ThemeAppearancePreference

/** Edge-to-edge + Material3 theme host used by [MainActivity]. */
fun ComponentActivity.setTruckieContent(content: @Composable () -> Unit) {
    val app = application as? TruckieApp
    val cabView = app?.featureFlags?.let { CabViewCatalog.isEnabled(it) } == true
    // Window/splash theme before Compose: CabView tokens when flag on.
    setTheme(
        if (cabView) {
            com.truckie1.app.R.style.Theme_Truckie_CabView
        } else {
            com.truckie1.app.R.style.Theme_Truckie
        },
    )
    val appearance = app?.themeAppearanceStore?.mode()
        ?: ThemeAppearancePreference.DEFAULT
    val systemDark = resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
    val dark = if (cabView) {
        CabViewThemeResolver.useDark(appearance, systemDark)
    } else {
        false
    }
    val statusColor = if (cabView && dark) {
        CabViewPalette.Navy.toArgb()
    } else if (cabView) {
        CabViewPalette.Navy.toArgb()
    } else {
        TruckiePalette.Navy.toArgb()
    }
    val navColor = if (cabView && dark) {
        CabViewPalette.Navy.toArgb()
    } else if (cabView) {
        CabViewPalette.Surface.toArgb()
    } else {
        TruckiePalette.Sky.toArgb()
    }
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(statusColor),
        navigationBarStyle = if (dark) {
            SystemBarStyle.dark(navColor)
        } else {
            SystemBarStyle.light(navColor, navColor)
        },
    )
    setContent {
        val appearanceState = remember {
            mutableStateOf(app?.themeAppearanceStore?.mode() ?: ThemeAppearancePreference.DEFAULT)
        }
        TruckieTheme(
            darkTheme = isSystemInDarkTheme(),
            cabViewEnabled = cabView,
            appearanceMode = appearanceState.value,
        ) {
            content()
        }
    }
}

@Composable
fun TruckieScreen(
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val columnModifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .safeDrawingPadding()
        .padding(horizontal = 24.dp, vertical = 16.dp)
        .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = columnModifier, content = content)
    }
}

/** Filled navy primary with white label — high contrast (PR #6). */
@Composable
fun TruckiePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalCabViewEnabled.current) {
        CabViewPrimaryButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
        return
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(text = text)
    }
}

@Composable
fun TruckieTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(text = text, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun TruckieTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
fun TruckieBody(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        modifier = modifier,
    )
}
