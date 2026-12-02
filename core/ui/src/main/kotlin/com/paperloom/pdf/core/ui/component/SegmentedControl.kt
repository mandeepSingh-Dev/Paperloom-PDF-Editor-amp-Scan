/**
 * Segmented single-choice control (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Two to four equal-width options in a pill ("List · Grid", "Low · Medium · High"). Each segment
 * is a full-height 48 dp debounced touch target; the selected one is a raised pill whose colour
 * animates with the motion tokens.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Segmented control.
 *
 * @param options segment labels, in order (2–4 reads best).
 * @param selectedIndex index of the selected segment.
 * @param onSelect called with the tapped segment's index.
 * @param modifier position; the control fills the width.
 * @param enabled false dims the control and ignores taps.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val outerShape = RoundedCornerShape(PaperloomTheme.radii.md)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(PaperloomTheme.colors.surfaceVariant, outerShape)
            .selectableGroup()
    ) {
        options.forEachIndexed { index, label ->
            Segment(
                label = label,
                selected = index == selectedIndex,
                enabled = enabled,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** One segment; the selected pill is inset by `spacing.xxs` so the track shows around it. */
@Composable
private fun Segment(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val motion = PaperloomTheme.motion
    val pill by animateColorAsState(
        targetValue = if (selected) colors.surface else Color.Transparent,
        animationSpec = motion.standard(),
        label = "segmentPill"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.contentMuted,
        animationSpec = motion.standard(),
        label = "segmentText"
    )
    val alpha = if (enabled) 1f else ComponentDefaults.DISABLED_ALPHA
    Box(
        modifier = modifier
            .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
            .debouncedClickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(PaperloomTheme.spacing.xxs)
                .background(pill, RoundedCornerShape(PaperloomTheme.radii.sm))
        )
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.xs),
            color = textColor.copy(alpha = alpha),
            style = PaperloomTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun SegmentedControlPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            SegmentedControl(
                options = listOf("Low", "Medium", "High"),
                selectedIndex = 1,
                onSelect = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}
