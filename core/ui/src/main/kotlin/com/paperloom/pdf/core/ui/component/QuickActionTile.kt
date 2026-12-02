/**
 * Home quick action (`core:ui`, component, P4K.3; canvas `Main`).
 *
 * A gradient rounded square with a white icon and a soft glow in the gradient's colour, with a
 * short label underneath. Home shows four in a row (Scan, Images, Merge, Compress).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.QuickAction

/**
 * Gradient quick-action tile.
 *
 * @param label short visible label ("Scan"); also what TalkBack reads.
 * @param icon the action icon, drawn white.
 * @param gradient tile gradient, normally `PaperloomTheme.gradients.forQuickAction(...)`.
 * @param onClick starts the action; debounced.
 * @param modifier position (rows usually give each tile `weight(1f)`).
 */
@Composable
fun QuickActionTile(
    label: String,
    icon: Painter,
    gradient: GradientPair,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Column(
        modifier = modifier
            .pressScale(interaction)
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                // The tile itself shows the press (scale); a full-width ripple would look odd here.
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.quickActionTile)
                .shadow(
                    elevation = PaperloomTheme.elevation.floating,
                    shape = shape,
                    ambientColor = gradient.end,
                    spotColor = gradient.end
                )
                .clip(shape)
                .background(gradient.linear()),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = colors.onGradient,
                modifier = Modifier.size(PaperloomTheme.sizes.icon)
            )
        }
        Text(
            text = label,
            style = PaperloomTheme.typography.labelMedium,
            color = colors.content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun QuickActionTilePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(modifier = Modifier.padding(PaperloomTheme.spacing.md)) {
                QuickAction.entries.forEach { action ->
                    QuickActionTile(
                        label = action.name,
                        icon = painterResource(R.drawable.ic_description),
                        gradient = PaperloomTheme.gradients.forQuickAction(action),
                        onClick = {},
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
