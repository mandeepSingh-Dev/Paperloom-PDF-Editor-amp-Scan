/**
 * The file a tool is working on (`core:ui`, component, P4K.4; canvas `Compress`).
 *
 * White rounded card with the page thumbnail, name, details and either a prominent value (the
 * current size) or a "Change" action. Used in `ToolScaffold` (P7.4) above the options.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Selected-file card.
 *
 * @param name file name (user data, never logged).
 * @param details secondary line, e.g. "24 pages".
 * @param modifier position; fills the width.
 * @param thumbnail Coil model of the cached first-page thumbnail, or null for the placeholder.
 * @param value prominent trailing text such as "24.6 MB"; hidden when null.
 * @param changeLabel text of a trailing action ("Change"); shown with [onChange] instead of [value].
 * @param onChange picks another file; debounced by the button.
 */
@Composable
fun SelectedFileCard(
    name: String,
    details: String,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    value: String? = null,
    changeLabel: String? = null,
    onChange: (() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = sizes.selectedFileCardHeight)
            .background(colors.surface, shape)
            .border(sizes.border, colors.outlineSubtle, shape)
            .padding(horizontal = spacing.sm + spacing.xxs / 2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        PdfThumbnail(
            model = thumbnail,
            tintKey = name,
            showPdfTag = false,
            modifier = Modifier.size(sizes.rowThumbnailWidth, sizes.rowThumbnailHeight)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs / 2)) {
            Text(
                text = name,
                style = PaperloomTheme.typography.labelLarge,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = details, style = PaperloomTheme.typography.bodySmall, color = colors.contentMuted, maxLines = 1)
        }
        when {
            changeLabel != null && onChange != null -> AppTextButton(text = changeLabel, onClick = onChange)

            value != null -> Text(
                text = value,
                style = PaperloomTheme.textStyles.value,
                color = colors.content,
                maxLines = 1
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SelectedFileCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                SelectedFileCard(name = "Project_Proposal_v3.pdf", details = "24 pages", value = "24.6 MB")
                SelectedFileCard(
                    name = "Bank_Statement_Oct.pdf",
                    details = "8 pages",
                    changeLabel = "Change",
                    onChange = {}
                )
            }
        }
    }
}
