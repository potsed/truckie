package com.truckie1.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** The one Settings button. Pass `Modifier.fillMaxWidth()` for a page-level action. */
@Composable
fun SettingsButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = CabViewSpacing.minTouch).widthIn(min = SettingsDimens.buttonMinWidth),
        shape = CabViewShapes.control,
        border = BorderStroke(SettingsDimens.border, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = CabViewSpacing.md),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

/** Row with an inline action. */
@Composable
fun SettingsActionRow(
    label: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionTag: String = "",
) {
    SettingsRow(label = label, modifier = modifier) {
        SettingsButton(label = action, onClick = onClick, modifier = Modifier.testTag(actionTag))
    }
}

@Composable
fun SettingsProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    failed: Boolean = false,
) {
    val colors = settingsColors()
    LinearProgressIndicator(
        progress = { fraction },
        modifier = modifier.fillMaxWidth().height(CabViewSpacing.xs),
        color = if (failed) colors.error else MaterialTheme.colorScheme.primary,
        trackColor = if (failed) colors.errorTrack else colors.track,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Titled paragraphs for legal text. */
@Composable
fun SettingsDocument(
    title: String?,
    paragraphs: List<String>,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
) {
    SettingsBlock(modifier = modifier) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = titleModifier,
            )
        }
        val link = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
        paragraphs.forEach { paragraph ->
            Text(
                text = SettingsLinks.highlight(paragraph, link),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Marks web addresses inside legal text. */
object SettingsLinks {
    private val url = Regex("""https?://\S+?(?=\.?(\s|$))""")

    fun highlight(
        text: String,
        style: SpanStyle,
    ): AnnotatedString = buildAnnotatedString {
        append(text)
        url.findAll(text).forEach { addStyle(style, it.range.first, it.range.last + 1) }
    }
}
