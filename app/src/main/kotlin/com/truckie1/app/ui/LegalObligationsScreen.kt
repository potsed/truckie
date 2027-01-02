@file:Suppress("MatchingDeclarationName")

package com.truckie1.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** One source block of the legal obligations list. */
data class LegalObligationBlock(
    val title: String?,
    val paragraphs: List<String>,
) {
    companion object {
        /** Splits the list on blank lines. A block whose second line is its source has a title. */
        fun parse(body: String): List<LegalObligationBlock> = body.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }.map { block ->
            val lines = block.lines()
            if (lines.getOrNull(1)?.startsWith("Source:") == true) {
                LegalObligationBlock(lines.first(), lines.drop(1))
            } else {
                LegalObligationBlock(null, lines)
            }
        }
    }
}

/**
 * Full list of the driver's pack download legal obligations.
 *
 * Gherkin: features/pack_download_terms.feature
 */
@Composable
fun LegalObligationsScreen() {
    val blocks = remember { LegalObligationBlock.parse(PackDownloadTermsNoticeCatalog.OBLIGATIONS_BODY) }
    SettingsTheme {
        SettingsGroup(
            items = blocks,
            modifier = Modifier.testTag(PackDownloadTermsNoticeCatalog.OBLIGATIONS_PAGE_TEST_TAG),
        ) { block -> SettingsDocument(block.title, block.paragraphs) }
    }
}
