package com.truckie1.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** CabView primary button — navy fill / white label, 56dp cab action. */
@Composable
fun CabViewPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    amber: Boolean = false,
) {
    val container = if (amber) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val content = if (amber) {
        MaterialTheme.colorScheme.onSecondary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CabViewShapes.control,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.4f),
            disabledContentColor = content,
        ),
        modifier = modifier
            .height(CabViewSpacing.primaryCabAction)
            .fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** CabView secondary — white / navy text / 1px slate border. */
@Composable
fun CabViewSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CabViewShapes.control,
        border = BorderStroke(1.dp, CabViewPalette.Slate),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = CabViewPalette.Navy,
        ),
        modifier = modifier
            .height(CabViewSpacing.minTouch)
            .fillMaxWidth(),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Floating map control — 48dp circle with ambient shadow. */
@Composable
fun CabViewFloatingMapControl(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = modifier
            .size(CabViewSpacing.floatingControl)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(12.dp)
                .size(24.dp),
        )
    }
}

/**
 * Glanceable Vehicle limit pill — height + mass (never says Truck).
 * Amber when [restrictionDetected].
 */
@Composable
fun VehicleProfilePill(
    label: String,
    modifier: Modifier = Modifier,
    restrictionDetected: Boolean = false,
) {
    val bg = if (restrictionDetected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = if (restrictionDetected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = CabViewShapes.pill,
        color = bg,
        modifier = modifier
            .height(CabViewSpacing.chipHeight)
            .testTag("vehicle_profile_pill")
            .semantics { contentDescription = "Vehicle limits $label" },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.LocalShipping,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = fg,
            )
        }
    }
}

/** Dismissible legal bridge notice card (Navigate, once). */
@Composable
fun LegalBridgeNoticeCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CabViewShapes.control,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(LegalBridgeNoticeCatalog.TEST_TAG),
    ) {
        Column(modifier = Modifier.padding(CabViewSpacing.md)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = LegalBridgeNoticeCatalog.BODY,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            CabViewPrimaryButton(
                text = LegalBridgeNoticeCatalog.UNDERSTAND_LABEL,
                onClick = onDismiss,
                modifier = Modifier.testTag(LegalBridgeNoticeCatalog.DISMISS_TEST_TAG),
            )
        }
    }
}

/** Dismissible pack download notice — source, personal use, and source terms. */
@Composable
fun PackDownloadTermsNoticeCard(
    body: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CabViewShapes.control,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(PackDownloadTermsNoticeCatalog.TEST_TAG),
    ) {
        Column(modifier = Modifier.padding(CabViewSpacing.md)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            CabViewPrimaryButton(
                text = PackDownloadTermsNoticeCatalog.UNDERSTAND_LABEL,
                onClick = onDismiss,
                modifier = Modifier.testTag(PackDownloadTermsNoticeCatalog.DISMISS_TEST_TAG),
            )
        }
    }
}
