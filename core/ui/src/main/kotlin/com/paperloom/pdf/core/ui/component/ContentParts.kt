/**
 * Small building blocks shared by the content components (`core:ui`, P3.4): the PRO-style pill
 * badge (`ToolTile`, `OptionCard`), the PDF thumbnail with placeholder (`FileRow`, `FileCard`)
 * and the round illustration used by `EmptyView` and `ErrorView`. Internal: screens use the
 * full components.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Small pill with accent gradient, e.g. "PRO" or "New".
 *
 * @param text badge text, short.
 * @param modifier position.
 */
@Composable
internal fun PillBadge(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(PaperloomTheme.radii.xl)
    Text(
        text = text,
        modifier = modifier
            .background(PaperloomTheme.gradients.accent.horizontal(), shape)
            .padding(horizontal = PaperloomTheme.spacing.xs, vertical = PaperloomTheme.spacing.xxs),
        color = PaperloomTheme.colors.onGradient,
        style = PaperloomTheme.typography.labelSmall,
        maxLines = 1
    )
}

/**
 * Page thumbnail with a document-icon placeholder. The icon is drawn first and the image on top,
 * so the placeholder shows while Coil loads, when there's no thumbnail yet, or if loading fails.
 *
 * @param model what Coil loads: the content URI of a cached page thumbnail (never bytes or
 *   bitmaps, CLAUDE.md), or null for the placeholder only.
 * @param modifier size of the thumbnail.
 */
@Composable
internal fun FileThumbnail(model: Any?, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceVariant, shape)
            .border(PaperloomTheme.sizes.border, colors.outline, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_description),
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.icon),
            tint = colors.primary
        )
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

/**
 * Large icon on a round backdrop for empty and error states.
 *
 * @param icon the illustration icon.
 * @param tint icon colour.
 * @param modifier position.
 * @param backdrop circle colour behind the icon.
 */
@Composable
internal fun StateIllustration(
    icon: Painter,
    tint: Color,
    modifier: Modifier = Modifier,
    backdrop: Color = PaperloomTheme.colors.surfaceVariant
) {
    Box(
        modifier = modifier
            .size(PaperloomTheme.sizes.illustration)
            .background(backdrop, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.iconXl),
            tint = tint
        )
    }
}
