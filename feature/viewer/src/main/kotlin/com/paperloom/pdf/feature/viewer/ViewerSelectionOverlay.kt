/**
 * Selection paint, handle gestures and magnifier for a PDF page (feature:viewer, P15.2).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.magnifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Draws [selection] on top of a rendered page and relays handle/toolbar actions through [onEvent].
 * @param modifier must match the visible PDF page bounds.
 */
@Composable
internal fun ViewerSelectionOverlay(
    selection: ViewerTextSelection,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = PaperloomTheme.colors.accent
    val spacing = PaperloomTheme.spacing
    val selectionActions = listOf(
        endpointAction(R.string.viewer_selection_start_previous, first = true, forward = false, onEvent = onEvent),
        endpointAction(R.string.viewer_selection_start_next, first = true, forward = true, onEvent = onEvent),
        endpointAction(R.string.viewer_selection_end_previous, first = false, forward = false, onEvent = onEvent),
        endpointAction(R.string.viewer_selection_end_next, first = false, forward = true, onEvent = onEvent)
    )
    val currentSelection by rememberUpdatedState(selection)
    val currentEvent by rememberUpdatedState(onEvent)
    var lens by remember { mutableStateOf(Offset.Unspecified) }
    var dragging by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .magnifier(sourceCenter = { lens })
                .selectionHandleGestures(
                    pageIndex = selection.pageIndex,
                    selection = { currentSelection },
                    onMove = { currentEvent(it) },
                    onLens = { position ->
                        lens = position
                        dragging = position != Offset.Unspecified
                    },
                    hitRadius = spacing.minTouchTarget / 2,
                    dotRadius = spacing.xxs
                )
                .semantics {
                    customActions = selectionActions
                }
        ) {
            selection.lines.forEach { rect ->
                drawRect(
                    accent.copy(alpha = SelectionPaint.FILL_ALPHA),
                    topLeft = Offset(rect.left * size.width, rect.top * size.height),
                    size = Size((rect.right - rect.left) * size.width, (rect.bottom - rect.top) * size.height)
                )
            }
            drawHandle(selection.first, true, accent, spacing.xxs.toPx())
            drawHandle(selection.last, false, accent, spacing.xxs.toPx())
        }
        if (!dragging) ViewerSelectionToolbar(selection, onEvent, modifier = Modifier.matchParentSize())
    }
}

/** Handles take the initial pointer pass so the list and tap recognizer leave the drag alone. */
private fun Modifier.selectionHandleGestures(
    pageIndex: Int,
    selection: () -> ViewerTextSelection,
    onMove: (TextSelectionEvent.Move) -> Unit,
    onLens: (Offset) -> Unit,
    hitRadius: Dp,
    dotRadius: Dp
): Modifier = pointerInput(pageIndex, hitRadius, dotRadius) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val bounds = Size(size.width.toFloat(), size.height.toFloat())
        val base = selection()
        val first = base.first.handle(true, bounds, dotRadius.toPx())
        val last = base.last.handle(false, bounds, dotRadius.toPx())
        val fromFirst = (down.position - first).getDistance()
        val fromLast = (down.position - last).getDistance()
        if (minOf(fromFirst, fromLast) > hitRadius.toPx()) return@awaitEachGesture

        down.consume()
        val leading = fromFirst < fromLast
        val glyph = if (leading) base.first else base.last
        // Preserve where the handle was grabbed, including the gap between the dot and the glyph.
        val anchor = Offset(
            (if (leading) glyph.left else glyph.right) * bounds.width,
            (glyph.top + glyph.bottom) * bounds.height / 2f
        )
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
                val point = anchor + (change.position - down.position)
                onLens(point)
                onMove(TextSelectionEvent.Move(leading, point.x / bounds.width, point.y / bounds.height))
            }
        } finally {
            onLens(Offset.Unspecified)
        }
    }
}

@Composable
private fun endpointAction(
    labelId: Int,
    first: Boolean,
    forward: Boolean,
    onEvent: (ViewerEvent) -> Unit
): CustomAccessibilityAction = CustomAccessibilityAction(stringResource(labelId)) {
    onEvent(TextSelectionEvent.Step(first, forward))
    true
}

private fun NormalizedRect.handle(first: Boolean, page: Size, radius: Float): Offset =
    Offset(if (first) left * page.width else right * page.width, bottom * page.height + radius)

private fun DrawScope.drawHandle(rect: NormalizedRect, first: Boolean, color: Color, radius: Float) {
    val dot = rect.handle(first, size, radius)
    drawLine(color, Offset(dot.x, rect.top * size.height), dot, strokeWidth = radius / 2f)
    drawCircle(color, radius, dot)
}

private object SelectionPaint {
    const val FILL_ALPHA = 0.25f
}
