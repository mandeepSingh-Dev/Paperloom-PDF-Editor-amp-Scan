/**
 * PRO markers (`core:ui`, component, P4K.3; canvas `Main`, `Tools`, `Files`, `Paywall`).
 *
 * - [ProBadge] `Gradient`: the small amber → coral tag on tool tiles and plan cards.
 * - [ProBadge] `Soft`: the quiet amber tag at the end of a list row (file actions sheet).
 * - [ProUpgradeButton]: the gradient "PRO" pill with a crown in the Home header; opens the paywall.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Small "PRO" tag.
 *
 * @param modifier position.
 * @param style [ProBadgeStyle.Gradient] (default) or [ProBadgeStyle.Soft].
 * @param text the tag text; "PRO" by default (e.g. "BEST VALUE" on the paywall).
 */
@Composable
fun ProBadge(
    modifier: Modifier = Modifier,
    style: ProBadgeStyle = ProBadgeStyle.Gradient,
    text: String = stringResource(R.string.badge_pro)
) {
    val colors = PaperloomTheme.colors
    // Canvas tags use a 6 dp corner: three quarters of the small radius.
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm * Badge.CORNER_FRACTION)
    val background = when (style) {
        ProBadgeStyle.Gradient -> Modifier.background(PaperloomTheme.gradients.pro.horizontal(), shape)
        ProBadgeStyle.Soft -> Modifier.background(colors.proContainer, shape)
    }
    Text(
        text = text,
        style = PaperloomTheme.textStyles.badge,
        color = if (style == ProBadgeStyle.Gradient) colors.onGradient else colors.onProContainer,
        maxLines = 1,
        modifier = modifier
            .then(background)
            .padding(
                horizontal = PaperloomTheme.spacing.xxs + PaperloomTheme.spacing.xxs / 2,
                vertical =
                    PaperloomTheme.spacing.xxs / 2
            )
    )
}

/**
 * Gradient "PRO" pill with a crown (Home header).
 *
 * @param contentDescription what it does for TalkBack, e.g. "Upgrade to Pro".
 * @param onClick opens the paywall; debounced.
 * @param modifier position.
 */
@Composable
fun ProUpgradeButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .height(PaperloomTheme.sizes.chipHeight)
            .clip(PaperloomTheme.radii.pill)
            .background(PaperloomTheme.gradients.pro.horizontal())
            .debouncedClickable(
                role = Role.Button,
                onClickLabel = contentDescription,
                interactionSource = interaction,
                indication = ripple(color = colors.onGradient),
                onClick = onClick
            )
            .padding(horizontal = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs + spacing.xxs / 2)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_crown),
            contentDescription = contentDescription,
            tint = colors.onGradient,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm - spacing.xxs)
        )
        Text(
            text = stringResource(R.string.badge_pro),
            style = PaperloomTheme.typography.labelMedium,
            color = colors.onGradient,
            maxLines = 1
        )
    }
}

/** Badge proportions. */
private object Badge {
    const val CORNER_FRACTION = 0.75f
}

@PreviewLightDark
@Composable
private fun ProBadgePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProBadge()
                ProBadge(style = ProBadgeStyle.Soft)
                ProUpgradeButton(contentDescription = "Upgrade to Pro", onClick = {})
            }
        }
    }
}
