/**
 * One picture in an ordered picture grid (`core:ui`, component, Phase 10; canvas `ImagesToPdf`).
 *
 * A rounded tile showing the picture with its edits ([PhotoView]), a gradient order badge in the
 * top-left corner ("1", "2"…) and, optionally, a round ✕ in the top-right corner. Tap opens the
 * picture's editor (crop / rotate); the caller adds long-press drag with
 * [reorderableGridHandle]. Used by Images to PDF's grid and Scan review's Reorder sheet, so it
 * lives in the kit (ADR-009). Stateless; presses scale (`pressScale`), taps are debounced.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ScanFilter
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Numbered picture tile.
 *
 * @param model the picture's URI string, or null for the placeholder.
 * @param number 1-based position, shown on the badge.
 * @param contentDescription TalkBack text for the whole tile ("Image 3 of 5").
 * @param onClick opens the editor; debounced.
 * @param modifier width and position (grids give the width; the height is fixed).
 * @param rotation the picture's clockwise quarter turns.
 * @param crop the kept part, or null.
 * @param filter colour treatment.
 * @param badgeGradient the badge's fill (the tool group's gradient); brand when null.
 * @param onRemove shows the ✕ and calls this; null hides it.
 * @param removeLabel TalkBack label of the ✕ ("Remove image").
 * @param accessibilityActions extra TalkBack actions (label → action), e.g. "Move earlier".
 */
@Composable
fun NumberedImageTile(
    model: Any?,
    number: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rotation: Int = 0,
    crop: CropRect? = null,
    filter: ScanFilter = ScanFilter.Original,
    badgeGradient: GradientPair? = null,
    onRemove: (() -> Unit)? = null,
    removeLabel: String? = null,
    accessibilityActions: List<Pair<String, () -> Unit>> = emptyList()
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(sizes.imageTileHeight)
            .pressScale(interaction)
            .shadow(PaperloomTheme.elevation.card, shape)
            .clip(shape)
            .background(colors.surfaceVariant)
            .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                customActions = accessibilityActions.map { (label, action) ->
                    CustomAccessibilityAction(label) {
                        action()
                        true
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        PhotoView(
            model = model,
            contentDescription = null,
            rotation = rotation,
            crop = crop,
            filter = filter,
            maxPixels = PhotoViewDefaults.THUMBNAIL_PIXELS,
            modifier = Modifier.padding(spacing.sm)
        )
        OrderBadge(
            number = number,
            gradient = badgeGradient ?: PaperloomTheme.gradients.brand,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(spacing.xs)
        )
        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(spacing.minTouchTarget)
                    .debouncedClickable(role = Role.Button, onClickLabel = removeLabel, onClick = onRemove)
                    .semantics { removeLabel?.let { this.contentDescription = it } },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(sizes.imageTileRemove)
                        .clip(CircleShape)
                        .background(colors.scrim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        tint = colors.onGradient,
                        modifier = Modifier.size(sizes.iconSm * 2 / 3)
                    )
                }
            }
        }
    }
}

/** Gradient circle with a white ring and the position number (canvas: 24 dp, 2 dp white border). */
@Composable
private fun OrderBadge(number: Int, gradient: GradientPair, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    Box(
        modifier = modifier
            .size(PaperloomTheme.sizes.imageTileBadge)
            .clip(CircleShape)
            .background(gradient.linear())
            .border(PaperloomTheme.sizes.borderSelected, colors.onGradient, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(text = number.toString(), style = PaperloomTheme.typography.labelSmall, color = colors.onGradient)
    }
}

@PreviewLightDark
@Composable
private fun NumberedImageTilePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Box(modifier = Modifier.padding(PaperloomTheme.spacing.md).size(PaperloomTheme.sizes.imageTileHeight)) {
                NumberedImageTile(
                    model = null,
                    number = 2,
                    contentDescription = "Image 2 of 5",
                    onClick = {},
                    onRemove = {},
                    removeLabel = "Remove image"
                )
            }
        }
    }
}
