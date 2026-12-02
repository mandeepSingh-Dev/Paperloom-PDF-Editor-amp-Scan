/**
 * One PDF in a grid (`core:ui`, component, P3.4, ADR-009 §3).
 *
 * Library grid view and Home's "Continue reading". A portrait thumbnail above the name and
 * details, with an optional overflow button. Press-scaled and debounced like every card.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * File grid card.
 *
 * @param name file name as the user sees it (never logged, ADR-007).
 * @param details secondary line formatted by the caller ("12 pages").
 * @param onClick opens the file; debounced.
 * @param modifier size and position (grids give it a width).
 * @param thumbnail Coil model for the cached first-page thumbnail, or null for the placeholder.
 * @param onMoreClick shows a "More options" button calling this when set.
 */
@Composable
fun FileCard(
    name: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    onMoreClick: (() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interaction)
            .clip(shape)
            .background(colors.surface, shape)
            .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                onClick = onClick
            )
            .padding(spacing.xs)
    ) {
        PdfThumbnail(
            model = thumbnail,
            tintKey = name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(Card.THUMBNAIL_ASPECT)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = spacing.xxs, top = spacing.xs, bottom = spacing.xxs),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs)
            ) {
                Text(
                    text = name,
                    style = PaperloomTheme.typography.titleSmall,
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = details,
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.contentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onMoreClick != null) {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_more_vert),
                    contentDescription = stringResource(R.string.cd_more_options),
                    onClick = onMoreClick,
                    tint = colors.contentMuted
                )
            }
        }
    }
}

/** Card proportions. */
private object Card {
    /** Width / height of the thumbnail: portrait, close to A4 (1 : 1.41). */
    const val THUMBNAIL_ASPECT = 0.75f
}

@PreviewLightDark
@Composable
private fun FileCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                FileCard(
                    name = "Invoice-March.pdf",
                    details = "12 pages",
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    onMoreClick = {}
                )
                FileCard(name = "Lease.pdf", details = "4 pages", onClick = {}, modifier = Modifier.weight(1f))
            }
        }
    }
}
