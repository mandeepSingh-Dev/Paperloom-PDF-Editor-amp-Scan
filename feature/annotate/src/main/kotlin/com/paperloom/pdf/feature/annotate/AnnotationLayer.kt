/**
 * The drawing canvas over one page (`feature:annotate`, P11.3 drawing layer).
 *
 * Sits on top of the page image inside the zoomed page list. Because the list is zoomed with a
 * `graphicsLayer` (see `PageListZoomState`), touches reach this layer in the page's own unscaled
 * layout pixels at any zoom and scroll: the P11.1 `PageViewport` here is simply origin 0,0 at
 * `width / displayedWidth` pixels per point, and `CoordinateMapper` turns a touch into a page
 * point. Zoom only matters for sizes that should feel the same on screen (the eraser and the
 * smallest stored step), so those divide by the current zoom.
 *
 * Gestures: one finger draws with the active tool (preview while down, one event on finger up).
 * A second finger cancels the drawing — the page list's pinch handler takes over and pans / zooms —
 * so two fingers never leave a stray line.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.CoordinateMapper
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageViewport
import com.paperloom.pdf.core.model.geometry.ScreenPoint
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The active tool's look, for the live preview.
 *
 * @property tool the active tool.
 * @property color ink colour with the tool's opacity applied.
 * @property widthPt thickness in points.
 * @property shape the active shape kind.
 */
internal data class InkStyle(val tool: AnnotateTool, val color: Color, val widthPt: Float, val shape: ShapeKind)

/**
 * Draws [annotations] over page [pageIndex] and turns one-finger gestures into events.
 *
 * @param geometry the page's crop box and rotation (page space = its displayed size in points).
 * @param annotations what is already on the page, bottom first.
 * @param style the active tool's look.
 * @param zoomScale reads the page list's current zoom (read during gestures, not composition).
 * @param onEvent receives the finished gesture.
 * @param modifier should match the page image's bounds.
 */
@Composable
internal fun AnnotationLayer(
    pageIndex: Int,
    geometry: PageGeometry,
    annotations: List<Annotation>,
    style: InkStyle,
    zoomScale: () -> Float,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var live by remember(pageIndex) { mutableStateOf<LiveGesture?>(null) }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val eraserRadiusPx = with(LocalDensity.current) { PaperloomTheme.sizes.annotateEraserRadius.toPx() }
    val minStepPx = with(LocalDensity.current) { PaperloomTheme.spacing.xxs.toPx() } / MIN_STEP_DIVISOR
    val eraserColor = PaperloomTheme.colors.contentMuted
    val input = DrawingInput(
        tool = style.tool,
        pageIndex = pageIndex,
        geometry = geometry,
        eraserRadiusPx = eraserRadiusPx,
        minStepPx = minStepPx
    )
    Canvas(
        modifier = modifier
            .clipToBounds()
            .drawingInput(
                input = input,
                zoomScale = zoomScale,
                onLive = { live = it },
                onFinished = { currentOnEvent(it) }
            )
    ) {
        // One canvas unit = one page point from here on, so stored values draw as they are.
        scale(size.width / geometry.displayedWidth, pivot = Offset.Zero) {
            annotations.forEach { drawAnnotation(it) }
            live?.let { drawLiveGesture(it, style.color, style.widthPt, style.shape, eraserColor) }
        }
    }
}

/**
 * What the gesture handler needs; a data class so it can key `pointerInput` (a change restarts
 * the handler, e.g. after a tool switch).
 *
 * @property eraserRadiusPx eraser radius on screen, in pixels at 1× zoom.
 * @property minStepPx smallest finger step stored, on screen, in pixels at 1× zoom.
 */
private data class DrawingInput(
    val tool: AnnotateTool,
    val pageIndex: Int,
    val geometry: PageGeometry,
    val eraserRadiusPx: Float,
    val minStepPx: Float
)

/**
 * One-finger drawing for [input]'s tool; does nothing for tools that don't draw, so the page list
 * keeps the touches (Hand mode scrolls).
 *
 * @param onLive receives the gesture after every move, and null when it ends or is cancelled.
 * @param onFinished receives the committing event once, on finger up.
 */
private fun Modifier.drawingInput(
    input: DrawingInput,
    zoomScale: () -> Float,
    onLive: (LiveGesture?) -> Unit,
    onFinished: (AnnotateEvent) -> Unit
): Modifier = if (!input.tool.draws) {
    this
} else {
    pointerInput(input) {
        awaitEachGesture {
            // Unconsumed only: a touch the pinch handler already took never starts a line.
            val down = awaitFirstDown()
            // Local layout pixels (see file header): origin 0,0, width / displayed width per point.
            val mapper = CoordinateMapper(
                input.geometry,
                PageViewport(0f, 0f, size.width / input.geometry.displayedWidth)
            )
            val zoom = zoomScale()
            val toPage = { position: Offset ->
                mapper.screenToPage(ScreenPoint(position.x, position.y)).clampedTo(input.geometry)
            }
            val radiusPt = mapper.touchSlopInPoints(input.eraserRadiusPx / zoom)
            val minStepPt = mapper.touchSlopInPoints(input.minStepPx / zoom)
            var gesture = LiveGesture.start(input.tool, input.pageIndex, toPage(down.position), radiusPt)
            if (gesture != null) {
                down.consume()
                onLive(gesture)
                val completed = trackFinger(down.id) { position ->
                    gesture = gesture?.movedTo(toPage(position), minStepPt)
                    onLive(gesture)
                }
                onLive(null)
                gesture?.takeIf { completed }?.let { onFinished(it.toEvent()) }
            }
        }
    }
}

/**
 * Follows finger [id] until it lifts (true) or a second finger joins / the pinch handler takes the
 * touch (false). Moves are consumed so nothing behind the page reacts to drawing.
 *
 * @param onMove receives each new position in local layout pixels.
 * @return true when the gesture completed and should be committed.
 */
private suspend fun AwaitPointerEventScope.trackFinger(id: PointerId, onMove: (Offset) -> Unit): Boolean {
    var completed: Boolean? = null
    while (completed == null) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == id }
        completed = when {
            change == null || change.isConsumed || event.changes.count { it.pressed } > 1 -> false
            !change.pressed -> true
            else -> {
                onMove(change.position)
                null
            }
        }
        change?.consume()
    }
    return completed == true
}

/** The smallest stored step is a quarter of the 4 dp spacing unit: 1 dp on screen. */
private const val MIN_STEP_DIVISOR = 4f
