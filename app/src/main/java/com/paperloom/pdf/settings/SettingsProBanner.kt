/**
 * Settings membership card (:app). Displays the canvas membership entry.
 */
package com.paperloom.pdf.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

private const val GLASS_ALPHA = 0.18f

/**
 * Displays the canvas membership entry.
 *
 * @param enabled whether the details can be opened.
 * @param onClick opens information about Pro.
 * @param modifier applied to the membership card.
 * @param isPro whether the current account owns Pro.
 */
@Composable
internal fun SettingsProBanner(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPro: Boolean = false
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    val gradients = PaperloomTheme.gradients
    val interaction = remember { MutableInteractionSource() }
    AnimatedMeshGradient(
        modifier = modifier.fillMaxWidth().pressScale(interaction)
            .clip(RoundedCornerShape(PaperloomTheme.radii.xl))
            .debouncedClickable(
                enabled = enabled,
                interactionSource = interaction,
                role = Role.Button,
                onClick = onClick
            ),
        colors = listOf(colors.heroBase, gradients.indigo.start, gradients.pro.start, gradients.accent.end)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = PaperloomTheme.sizes.illustration).padding(spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(spacing.minTouchTarget)
                    .background(
                        colors.onGradient.copy(alpha = GLASS_ALPHA),
                        RoundedCornerShape(PaperloomTheme.radii.lg)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(UiR.drawable.ic_crown), contentDescription = null, tint = colors.onGradient)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (isPro) R.string.paywall_already_pro else R.string.settings_pro),
                    color = colors.onGradient,
                    style = PaperloomTheme.typography.titleMedium
                )
                Text(
                    stringResource(if (isPro) R.string.paywall_membership else R.string.paywall_view_plans),
                    color = colors.onGradient,
                    style = PaperloomTheme.typography.bodyMedium
                )
            }
        }
    }
}
