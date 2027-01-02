package com.truckie1.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.truckie1.app.R
import com.truckie1.app.packs.PackUpdateScheduleStore
import com.truckie1.app.settings.ThemeAppearanceMode
import com.truckie1.app.settings.ThemeAppearanceStore
import com.truckie1.app.trips.AddressPackImportSnapshot
import com.truckie1.flags.LocalFeatureFlags

fun addressPacksItem(
    snapshot: AddressPackImportSnapshot?,
    flags: LocalFeatureFlags?,
    onRetry: () -> Unit,
    installedStates: Set<String>,
    onDownload: ((String) -> Unit)?,
): SettingsItem = settingsPage(
    SettingsPage.ADDRESS_PACKS,
    snapshot?.let {
        SettingsItem.Block { AddressPackImportIndicator(snapshot = it, onRetry = onRetry, featureFlags = flags) }
    },
    onDownload?.let {
        SettingsItem.Block { AddressPackSettingsSection(installedStates = installedStates, onDownload = it) }
    },
    summary = snapshot?.progressLabel(),
)

@Composable
fun packUpdatesItem(
    store: PackUpdateScheduleStore?,
    onChanged: () -> Unit,
): SettingsItem? {
    if (store == null) return null
    return settingsPage(
        SettingsPage.PACK_UPDATES,
        SettingsItem.Block { PackUpdateScheduleSettingsSection(store = store, onScheduleChanged = onChanged) },
        summary = stringResource(PackUpdateScheduleSettingsCatalog.labelFor(store.frequency())),
    )
}

fun appearanceItem(
    store: ThemeAppearanceStore?,
    onChanged: ((ThemeAppearanceMode) -> Unit)?,
): SettingsItem? {
    if (store == null) return null
    return SettingsItem.Block {
        var selected by remember { mutableStateOf(store.mode()) }
        SettingsSection(
            title = stringResource(R.string.settings_appearance_label),
            modifier = Modifier.testTag("settings_appearance_section"),
        ) {
            SettingsChoiceGroup(
                options = ThemeAppearanceMode.entries,
                selected = selected,
                label = { stringResource(appearanceLabel(it)) },
                tag = { "settings_appearance_${it.name.lowercase()}" },
                onSelect = { mode ->
                    selected = mode
                    store.setMode(mode)
                    onChanged?.invoke(mode)
                },
            )
        }
    }
}

@StringRes
private fun appearanceLabel(mode: ThemeAppearanceMode): Int = when (mode) {
    ThemeAppearanceMode.SYSTEM -> R.string.settings_appearance_system
    ThemeAppearanceMode.LIGHT -> R.string.settings_appearance_light
    ThemeAppearanceMode.DARK -> R.string.settings_appearance_dark
}

fun demoModeItem(
    flags: LocalFeatureFlags?,
    onChanged: ((Boolean) -> Unit)?,
): SettingsItem? {
    if (flags == null) return null
    return SettingsItem.Block {
        var enabled by remember { mutableStateOf(DemoModeCatalog.isEnabled(flags)) }
        SettingsGroup(modifier = Modifier.testTag("settings_demo_mode_row")) {
            SettingsSwitchRow(
                label = stringResource(R.string.settings_demo_mode_label),
                checked = enabled,
                tag = DemoModeCatalog.SETTINGS_TEST_TAG,
                onChange = { checked ->
                    enabled = checked
                    // ATNA-75: require controller callback — no catalog-only fork.
                    requireNotNull(onChanged) {
                        "Demo mode switch requires onDemoModeChanged (DemoModeController)"
                    }(checked)
                },
            )
        }
    }
}

fun appVersionItem(version: String?): SettingsItem? = version?.let {
    SettingsItem.Row {
        SettingsValueRow(
            label = stringResource(R.string.settings_app_version_label),
            value = it,
            tag = "settings_app_version",
        )
    }
}

fun licensesItem(
    visible: Boolean,
    onOpen: (() -> Unit)?,
): SettingsItem? = if (visible) {
    linkItem(R.string.settings_licenses_label, LicensesCatalog.SETTINGS_ENTRY_TAG) {
        requireNotNull(onOpen) { "Licenses entry requires onOpenLicenses" }()
    }
} else {
    null
}

fun legalObligationsItem(
    visible: Boolean,
    onOpen: (() -> Unit)?,
): SettingsItem? = if (visible) {
    linkItem(R.string.settings_legal_obligations_label, PackDownloadTermsNoticeCatalog.SETTINGS_ENTRY_TAG) {
        requireNotNull(onOpen) { "Legal obligations entry requires onOpenLegalObligations" }()
    }
} else {
    null
}

/** A row that opens a destination outside the Settings tree. */
fun linkItem(
    @StringRes labelRes: Int,
    tag: String,
    onOpen: () -> Unit,
): SettingsItem = SettingsItem.Row { SettingsNavRow(label = stringResource(labelRes), tag = tag, onClick = onOpen) }

/**
 * The one required disclaimer: the short low-bridge line in CabView, otherwise
 * the Play safety disclaimer when `ff_settings_disclaimer` is on.
 */
fun settingsDisclaimer(
    cabView: Boolean,
    showFull: Boolean,
): (@Composable () -> Unit)? = when {
    cabView -> {
        @Composable {
            SettingsNote(
                text = LegalBridgeNoticeCatalog.SETTINGS_LINE,
                modifier = Modifier.testTag(LegalBridgeNoticeCatalog.SETTINGS_LINE_TEST_TAG),
            )
        }
    }

    showFull -> {
        @Composable {
            SettingsNote(
                text = stringResource(R.string.settings_disclaimer_body),
                modifier = Modifier.testTag(SettingsDisclaimerCatalog.TEST_TAG),
            )
        }
    }

    else -> null
}
