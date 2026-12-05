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
 *
 * P11.4: text markup drags preview snapped to the page's text; Hand / Text / Note taps and
 * selection drags come from `SelectionInput.kt`; text boxes, notes, stamps and markup are painted
 * by `ObjectDrawing.kt`, pictures by kit `PhotoView`s placed under the canvas; the selection gets a
 * dashed box with corner handles.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.CoordinateMapper
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.model.geometry.PageViewport
import com.paperloom.pdf.core.model.geometry.ScreenPoint
import com.paperloom.pdf.core.ui.component.PhotoView
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.roundToInt

/**
 * The active tool's look, for the live preview.
 *
 * @property tool the active tool.
 * @property color ink colour with the tool's opacity applied.
 * @property widthPt thickness in points.
 * @property shape the active shape kind.
 * @property markup the text markup the Highlight tool makes, or null for ink (P11.4).
 */
internal data class InkStyle(
    val tool: AnnotateTool,
    val color: Color,
    val widthPt: Float,
    val shape: ShapeKind,
    val markup: MarkupKind? = null
)

/**
 * Draws [annotations] over page [pageIndex] and turns one-finger gestures into events.
 *
 * @param geometry the page's crop box and rotation (page space = its displayed size in points).
 * @param annotations what is already on the page, bottom first.
 * @param selection ids of the selected annotations (P11.4); those on this page get a selection box.
 * @param glyphs this page's character boxes in page points, or null until loaded (text markup).
 * @param style the active tool's look.
 * @param zoomScale reads the page list's current zoom (read during gestures, not composition).
 * @param onEvent receives the finished gesture.
 * @param modifier should match the page image's bounds.
 * @param onObjectDrag told true while a selection drag runs on this page (the page list then
 *   stops one-finger sideways panning) and false when it ends.
 */
@Composable
internal fun AnnotationLayer(
    pageIndex: Int,
    geometry: PageGeometry,
    annotations: List<Annotation>,
    selection: Set<AnnotationId>,
    glyphs: List<PageRect>?,
    style: InkStyle,
    zoomScale: () -> Float,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier,
    onObjectDrag: (Boolean) -> Unit = {}
) {
    var live by remember(pageIndex) { mutableStateOf<LiveGesture?>(null) }
    var edit by remember(pageIndex) { mutableStateOf<LiveEdit?>(null) }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentOnObjectDrag by rememberUpdatedState(onObjectDrag)
    val look = rememberLayerLook()
    // While a selection drag runs, the selected annotations are drawn where the finger has them.
    val shown = edit?.let { preview -> annotations.map { if (it.id in selection) preview.applyTo(it) else it } }
        ?: annotations
    val input = DrawingInput(
        tool = style.tool,
        pageIndex = pageIndex,
        geometry = geometry,
        eraserRadiusPx = look.eraserRadiusPx,
        minStepPx = look.minStepPx,
        textMarkup = style.markup != null,
        reachPx = look.slopPx
    )
    val taps = TapInput(style.tool, pageIndex, geometry, annotations.filter { it.id in selection }, look.slopPx)
    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        PictureOverlay(shown.filterIsInstance<Annotation.Image>(), constraints.maxWidth / geometry.displayedWidth)
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .drawingInput(
                    input = input,
                    zoomScale = zoomScale,
                    onLive = { live = it },
                    onFinished = { currentOnEvent(it) }
                )
                .tapInput(
                    input = taps,
                    zoomScale = zoomScale,
                    onEdit = {
                        edit = it
                        currentOnObjectDrag(it != null)
                    },
                    onEvent = { currentOnEvent(it) }
                )
        ) {
            val pxPerPoint = size.width / geometry.displayedWidth
            // One canvas unit = one page point from here on, so stored values draw as they are.
            scale(pxPerPoint, pivot = Offset.Zero) {
                shown.forEach { drawAnnotation(it, look.painter) }
                live?.let { gesture ->
                    val markup = style.markup
                    if (gesture is LiveGesture.Markup && markup != null) {
                        drawMarkupPreview(gesture, glyphs, markup, style.color.copy(alpha = 1f))
                    } else {
                        drawLiveGesture(gesture, style.color, style.widthPt, style.shape, look.eraserColor)
                    }
                }
                val selected = shown.filter { it.id in selection }
                drawSelection(selected, taps.hasHandles, pxPerPoint * zoomScale(), look.selection)
            }
        }
    }
}

/**
 * Sizes and colours the layer reads from the theme, in pixels where gestures need them.
 *
 * @property eraserRadiusPx eraser radius on screen at 1× zoom.
 * @property minStepPx smallest stored finger step on screen at 1× zoom.
 * @property slopPx touch radius (half the 48 dp target) at 1× zoom; also text markup's reach.
 * @property eraserColor eraser trail and ring.
 * @property painter text measurer and labels for P11.4 objects.
 * @property selection the selection box's look.
 */
private class LayerLook(
    val eraserRadiusPx: Float,
    val minStepPx: Float,
    val slopPx: Float,
    val eraserColor: Color,
    val painter: ObjectPainter,
    val selection: SelectionLook
)

/** Reads [LayerLook] from the theme and density. */
@Composable
private fun rememberLayerLook(): LayerLook {
    val density = LocalDensity.current
    val sizes = PaperloomTheme.sizes
    val colors = PaperloomTheme.colors
    val measurer = rememberTextMeasurer()
    // Stamp labels are printed on the page: from strings.xml, never from the model.
    val labels = PlaceChoice.entries.mapNotNull { choice -> choice.stamp?.let { it to stringResource(choice.label) } }
        .toMap()
    return with(density) {
        LayerLook(
            eraserRadiusPx = sizes.annotateEraserRadius.toPx(),
            minStepPx = PaperloomTheme.spacing.xxs.toPx() / MIN_STEP_DIVISOR,
            slopPx = PaperloomTheme.spacing.minTouchTarget.toPx() / 2f,
            eraserColor = colors.contentMuted,
            painter = remember(measurer, labels) { ObjectPainter(measurer, labels, PaperloomInks.paper) },
            selection = SelectionLook(
                strokePx = sizes.annotateSelectionStroke.toPx(),
                dashPx = sizes.annotateSelectionDash.toPx(),
                handlePx = sizes.annotateHandle.toPx(),
                color = colors.primary,
                handleFill = colors.surface
            )
        )
    }
}

/**
 * Pictures on the page (P11.4), each a kit `PhotoView` at its page rectangle. They sit under the
 * canvas, so ink drawn later still shows on top and touches reach the canvas.
 *
 * @param pxPerPoint layout pixels per page point.
 */
@Composable
private fun PictureOverlay(images: List<Annotation.Image>, pxPerPoint: Float) {
    val density = LocalDensity.current
    images.forEach { image ->
        key(image.id) {
            val rect = image.rect
            PhotoView(
                model = image.uri,
                contentDescription = null,
                modifier = Modifier
                    .offset { IntOffset((rect.left * pxPerPoint).roundToInt(), (rect.top * pxPerPoint).roundToInt()) }
                    .size(
                        width = with(density) { (rect.width * pxPerPoint).toDp() },
                        height = with(density) { (rect.height * pxPerPoint).toDp() }
                    )
            )
        }
    }
}

/**
 * What the gesture handler needs; a data class so it can key `pointerInput` (a change restarts
 * the handler, e.g. after a tool switch).
 *
 * @property eraserRadiusPx eraser radius on screen, in pixels at 1× zoom.
 * @property minStepPx smallest finger step stored, on screen, in pixels at 1× zoom.
 * @property textMarkup the Highlight tool snaps to text (P11.4).
 * @property reachPx how far from text a markup drag may start, on screen, in pixels at 1× zoom.
 */
private data class DrawingInput(
    val tool: AnnotateTool,
    val pageIndex: Int,
    val geometry: PageGeometry,
    val eraserRadiusPx: Float,
    val minStepPx: Float,
    val textMarkup: Boolean = false,
    val reachPx: Float = 0f
)

/**
 * One-finger drawing for [input]'s tool; does nothing for tools that don't draw, so the page list
 * keeps the touches (Hand mode scrolls).
 *
 * @param onLive receives the gesture after every move, and null when it ends or is cancelled.
 * @param onFinished receives the committing event once, on finger up (and, for text markup, the
 *   request to load the page's text when the finger goes down).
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
            val radiusPx = if (input.textMarkup) input.reachPx else input.eraserRadiusPx
            val radiusPt = mapper.touchSlopInPoints(radiusPx / zoom)
            val minStepPt = mapper.touchSlopInPoints(input.minStepPx / zoom)
            val first = toPage(down.position)
            var gesture = LiveGesture.start(input.tool, input.pageIndex, first, radiusPt, input.textMarkup)
            if (gesture != null) {
                down.consume()
                // Start reading the page's text now so the preview snaps before the finger lifts.
                if (gesture is LiveGesture.Markup) {
                    onFinished(AnnotatePlaceEvent.TextLayoutNeeded(input.pageIndex))
                }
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
internal suspend fun AwaitPointerEventScope.trackFinger(id: PointerId, onMove: (Offset) -> Unit): Boolean {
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
