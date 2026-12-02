/**
 * Tool tile for the Tools hub and Home's "Popular tools" (`core:ui`, component, P3.4, ADR-009 §3).
 *
 * A card with the tool's icon on its category gradient, the tool name and an optional badge
 * ("PRO", "New"). Press-scaled and debounced, so a double tap never opens a tool twice.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * Tool tile.
 *
 * @param title tool name ("Merge PDF").
 * @param icon tool icon, drawn white on the category gradient.
 * @param category picks the gradient (`PaperloomTheme.gradients.forCategory`).
 * @param onClick opens the tool; at most once per debounce window.
 * @param modifier size and position (grids give it a width).
 * @param badge optional pill text in the top-right corner, e.g. "PRO".
 * @param enabled false dims the tile and ignores taps.
 */
@Composable
fun ToolTile(
    title: String,
    icon: Painter,
    category: ToolCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    enabled: Boolean = true
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interaction)
            .alpha(if (enabled) 1f else ComponentDefaults.DISABLED_ALPHA)
            .clip(shape)
            .background(colors.surface, shape)
            .border(sizes.border, colors.outline, shape)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                onClick = onClick
            )
            .padding(spacing.md)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(sizes.toolIconContainer)
                    .background(
                        PaperloomTheme.gradients.forCategory(category).linear(),
                        RoundedCornerShape(PaperloomTheme.radii.md)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    modifier = Modifier.size(sizes.icon),
                    tint = colors.onGradient
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (badge != null) PillBadge(text = badge)
        }
        Spacer(modifier = Modifier.height(spacing.sm))
        Text(
            text = title,
            style = PaperloomTheme.typography.titleSmall,
            color = colors.content,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun ToolTilePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PaperloomTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                ToolTile(
                    title = "Merge PDF",
                    icon = painterResource(R.drawable.ic_description),
                    category = ToolCategory.Organize,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                ToolTile(
                    title = "Protect",
                    icon = painterResource(R.drawable.ic_description),
                    category = ToolCategory.SecurityOptimize,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    badge = "PRO"
                )
            }
        }
    }
}
