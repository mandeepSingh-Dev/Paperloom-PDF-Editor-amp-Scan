/**
 * Floating PDF selection actions (feature:viewer, P15.2).
 */
package com.paperloom.pdf.feature.viewer

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Places the action bar near [selection] and sends button actions to [onEvent].
 * @param modifier matches the page bounds for anchoring.
 */
@Composable
internal fun ViewerSelectionToolbar(
    selection: ViewerTextSelection,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val line = selection.lines.first()
    val spacing = PaperloomTheme.spacing
    val gap = with(LocalDensity.current) { spacing.xs.roundToPx() }
    val position = remember(gap) { SelectionToolbarPosition(gap) }
    BoxWithConstraints(modifier = modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
        // Anchor to a real layout point so the zoom layer transforms its position with the page.
        Box(
            Modifier
                .absoluteOffset(x = maxWidth * line.left, y = maxHeight * line.top)
                .width(0.dp)
                .height(maxHeight * (line.bottom - line.top))
        ) {
            Popup(popupPositionProvider = position) {
                SelectionActionBar(selection.canHighlight, onEvent)
            }
        }
    }
}

@Composable
private fun SelectionActionBar(
    canHighlight: Boolean,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val colors = PaperloomTheme.colors
    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.inverseSurface)
            .padding(horizontal = PaperloomTheme.spacing.xxs)
    ) {
        SelectionAction(R.string.viewer_selection_copy) { onEvent(TextSelectionEvent.Copy) }
        if (canHighlight) {
            SelectionAction(R.string.viewer_selection_highlight, accent = true) {
                onEvent(TextSelectionEvent.Highlight)
            }
        }
        SelectionAction(R.string.viewer_selection_share) { onEvent(TextSelectionEvent.Share) }
        SelectionAction(R.string.viewer_selection_translate) { onEvent(TextSelectionEvent.Translate) }
    }
}

@Composable
private fun SelectionAction(
    @StringRes label: Int,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
            .padding(horizontal = spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(label),
            color = if (accent) colors.inversePrimary else colors.onInverseSurface,
            style = PaperloomTheme.typography.labelLarge
        )
    }
}

private class SelectionToolbarPosition(private val gap: Int) :
    PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val above = anchorBounds.top - gap - popupContentSize.height
        val y = if (above >= 0) above else anchorBounds.bottom + gap
        return IntOffset(
            anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        )
    }
}

@PreviewLightDark
@Composable
private fun SelectionActionsPreview(modifier: Modifier = Modifier) {
    PaperloomTheme { SelectionActionBar(true, {}, modifier) }
}
