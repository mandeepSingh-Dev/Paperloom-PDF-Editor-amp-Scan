/**
 * Selectable option card (`core:ui`, component, P3.4, ADR-009 §3).
 *
 * The "configure" step of tools: compression level, page size, output format. Title, optional
 * description, icon and badge, with a radio-style indicator. Use several in a column wrapped in
 * `Modifier.selectableGroup()`. Press-scaled and debounced like every card. An optional value on
 * the right (Phase 9: Compress's "~8.4 MB" per level, canvas `Compress`) can shimmer while it's
 * being worked out.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.shimmer
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Option card.
 *
 * @param title option name ("Recommended").
 * @param description optional detail ("Good quality, smaller file").
 * @param selected whether this option is chosen.
 * @param onClick selects the option; debounced.
 * @param modifier position; fills the width.
 * @param icon optional leading icon in the brand colour.
 * @param badge optional pill next to the title, e.g. "PRO".
 * @param enabled false dims the card and ignores taps.
 * @param value optional short value before the indicator ("~8.4 MB"), brand-coloured when
 *   selected; null shows nothing (Phase 9).
 * @param valueLoading true shows a shimmering placeholder instead of [value] (Phase 9).
 */
@Composable
fun OptionCard(
    title: String,
    description: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    badge: String? = null,
    enabled: Boolean = true,
    value: String? = null,
    valueLoading: Boolean = false
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outline,
        animationSpec = PaperloomTheme.motion.standard(),
        label = "optionBorder"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .alpha(if (enabled) 1f else ComponentDefaults.DISABLED_ALPHA)
            .clip(shape)
            .background(colors.surface, shape)
            .border(if (selected) sizes.borderSelected else sizes.border, borderColor, shape)
            .debouncedClickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .padding(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(sizes.icon),
                tint = colors.primary
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = PaperloomTheme.typography.titleSmall,
                    color = colors.content
                )
                if (badge != null) PillBadge(text = badge)
            }
            if (description != null) {
                Text(text = description, style = PaperloomTheme.typography.bodySmall, color = colors.contentMuted)
            }
        }
        OptionValue(value = value, loading = valueLoading, selected = selected)
        SelectionIndicator(selected = selected)
    }
}

/** The optional value on the right: text, a shimmer while loading, or nothing. */
@Composable
private fun OptionValue(value: String?, loading: Boolean, selected: Boolean) {
    val colors = PaperloomTheme.colors
    when {
        loading -> Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.optionValueWidth, PaperloomTheme.sizes.skeletonLine)
                .clip(RoundedCornerShape(PaperloomTheme.radii.sm))
                .background(colors.surfaceVariant)
                .shimmer()
        )

        value != null -> Text(
            text = value,
            style = PaperloomTheme.typography.titleSmall,
            color = if (selected) colors.primary else colors.contentMuted
        )
    }
}

/** Radio-style circle: filled with a check when selected, outlined otherwise. */
@Composable
private fun SelectionIndicator(selected: Boolean) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val indicator = Modifier.size(sizes.icon)
    if (selected) {
        Box(modifier = indicator.background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(sizes.iconSm),
                tint = colors.onPrimary
            )
        }
    } else {
        Box(modifier = indicator.border(sizes.borderSelected, colors.outline, CircleShape))
    }
}

@PreviewLightDark
@Composable
private fun OptionCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier
                    .padding(PaperloomTheme.spacing.md)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                OptionCard(
                    title = "Recommended",
                    description = "Good quality, smaller file",
                    selected = true,
                    onClick = {}
                )
                OptionCard(
                    title = "Extreme",
                    description = "Smallest file, lower image quality",
                    selected = false,
                    onClick = {},
                    badge = "PRO"
                )
                OptionCard(
                    title = "Balanced",
                    description = "Sharp text, lighter images",
                    selected = false,
                    onClick = {},
                    value = "~8.4 MB"
                )
            }
        }
    }
}
