/**
 * The selection bar of the Annotate screen (`feature:annotate`, P11.4, canvas `Annotate`).
 *
 * The canvas' dark pop-up (Style / Copy / Comment / Delete) for the current selection, shown at the
 * top of the page area while something is selected. It floats in a fixed place rather than next
 * to the object, so it keeps its size at every zoom and never covers what is being moved.
 * Buttons: Edit (a single text box or note), Copy, Delete (accent colour, as in the canvas) and
 * Done (selects nothing). "Style" is the colour row (it recolours the selection); "Comment" is not
 * offered: only notes carry a comment (see PROGRESS.md 11D). Stateless.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The selection bar.
 *
 * @param canEdit true when Edit applies (exactly one text box or note is selected).
 * @param onEvent receives the button taps.
 * @param modifier position (the screen puts it at the top centre of the page area).
 */
@Composable
internal fun SelectionBar(canEdit: Boolean, onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    Row(
        modifier = modifier
            .shadow(PaperloomTheme.elevation.floating, shape)
            .background(colors.inverseSurface, shape)
            .padding(horizontal = spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs / 2),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canEdit) {
            BarButton(stringResource(R.string.annotate_selection_edit), colors.onInverseSurface) {
                onEvent(AnnotateSelectEvent.EditSelected)
            }
        }
        BarButton(stringResource(R.string.annotate_selection_copy), colors.onInverseSurface) {
            onEvent(AnnotateSelectEvent.CopySelected)
        }
        BarButton(stringResource(R.string.annotate_selection_delete), colors.accent) {
            onEvent(AnnotateSelectEvent.DeleteSelected)
        }
        BarButton(stringResource(R.string.annotate_selection_done), colors.onInverseSurface) {
            onEvent(AnnotateSelectEvent.ClearSelection)
        }
    }
}

/** One text button of the bar: 48 dp tall, pressed scale, debounced. */
@Composable
private fun BarButton(label: String, color: Color, onClick: () -> Unit) {
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = spacing.minTouchTarget, minHeight = spacing.minTouchTarget)
            .pressScale(interaction)
            .clip(RoundedCornerShape(PaperloomTheme.radii.md))
            .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick)
            .padding(horizontal = spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, style = PaperloomTheme.typography.labelLarge, color = color)
    }
}
