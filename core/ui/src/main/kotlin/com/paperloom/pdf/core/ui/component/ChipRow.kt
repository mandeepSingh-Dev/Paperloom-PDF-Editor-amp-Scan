/**
 * Horizontally scrolling single-choice chips (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Filters ("All · Recent · Favourites"), quick presets ("A4 · Letter · Fit"). Each chip is
 * press-scaled and debounced; selection colours crossfade with the motion tokens.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * A row of chips where exactly one is selected.
 *
 * @param labels chip texts, in order.
 * @param selectedIndex index into [labels] of the selected chip; -1 for none.
 * @param onSelect called with the tapped chip's index (also when it's already selected).
 * @param modifier position; the row scrolls horizontally when the chips don't fit.
 * @param enabled false dims every chip and ignores taps.
 */
@Composable
fun ChipRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            SelectChip(
                label = label,
                selected = index == selectedIndex,
                enabled = enabled,
                onClick = { onSelect(index) }
            )
        }
    }
}

/**
 * One chip. Canvas look (P4K.3, `Files`, `Tools`): solid ink with light text when selected
 * (`inverseSurface`, so it flips to light-on-dark in dark mode), white with a hairline otherwise.
 */
@Composable
private fun SelectChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val motion = PaperloomTheme.motion
    val shape = PaperloomTheme.radii.pill
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (selected) colors.inverseSurface else colors.surface,
        animationSpec = motion.standard(),
        label = "chipContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onInverseSurface else colors.content,
        animationSpec = motion.standard(),
        label = "chipContent"
    )
    val border = if (selected) colors.inverseSurface else colors.outline
    val alpha = if (enabled) 1f else ComponentDefaults.DISABLED_ALPHA

    // minimumInteractiveComponentSize keeps the touch target at 48 dp while the chip itself
    // stays visually compact (Compose extends the hit area of smaller clickables).
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .clip(shape)
            .background(container.copy(alpha = container.alpha * alpha), shape)
            .border(PaperloomTheme.sizes.border, border.copy(alpha = alpha), shape)
            .debouncedClickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = ripple(color = content),
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .height(PaperloomTheme.sizes.chipHeight)
            .padding(horizontal = PaperloomTheme.spacing.md),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = content.copy(alpha = alpha),
            style = PaperloomTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@PreviewLightDark
@Composable
private fun ChipRowPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            ChipRow(
                labels = listOf("All", "Recent", "Favourites", "Shared"),
                selectedIndex = 1,
                onSelect = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}
