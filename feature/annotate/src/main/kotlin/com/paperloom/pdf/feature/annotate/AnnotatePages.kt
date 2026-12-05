/**
 * Annotate's page list and its gestures (`feature:annotate`, P11.3).
 *
 * - Pages are kit `PdfPageImage`s in a `LazyColumn`, laid out from their rendered sizes, each with
 *   an `AnnotationLayer` on top. Only composed (visible) pages render. While zoomed in, each page
 *   also loads a sharper bitmap, like the viewer.
 * - **Two fingers always pan and zoom** ([twoFingerZoom], kit `PageListZoomState`), in every tool:
 *   it watches touches in the *Initial* pass, before the page layers, and consumes them once a
 *   second finger is down, which cancels any line being drawn.
 * - One finger draws with Pen / Highlighter / Shapes / Eraser: list scrolling is switched off so the
 *   page layer gets the touch. With Hand, one finger scrolls the list and pans sideways while
 *   zoomed, and a double tap zooms to 2.5× or back to fit width (instant with "Remove animations").
 * - P11.4: Text and Note also let one finger scroll (their taps don't need the touch until the
 *   finger lifts). While a selection is dragged with Hand, one-finger sideways panning pauses so
 *   the page doesn't slide under the object.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import com.paperloom.pdf.core.ui.component.PageListZoomState
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Scrollable, zoomable list of every page with its drawing layer.
 *
 * @param state the open document, annotations and active tool.
 * @param listState scroll position.
 * @param zoom zoom state (kit `PageListZoomState`).
 * @param onEvent receives finished gestures.
 * @param contentPadding room above the first and below the last page.
 * @param modifier applied to the gesture box around the list.
 */
@Composable
internal fun AnnotatePageList(
    state: AnnotateUiState,
    listState: LazyListState,
    zoom: PageListZoomState,
    onEvent: (AnnotateEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val motion = PaperloomTheme.motion
    val scope = rememberCoroutineScope()
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    // True while a selection is dragged on some page (set by that page's layer).
    var objectDrag by remember { mutableStateOf(false) }
    val handMode = state.tool == AnnotateTool.Hand
    val scrollBy: (Float) -> Unit = { delta -> listState.dispatchRawDelta(delta) }
    val doubleTapZoom = if (handMode) {
        Modifier.pointerInput(zoom) {
            detectTapGestures(
                onDoubleTap = { position ->
                    scope.launch {
                        zoom.animateTo(zoom.doubleTapTarget(), position, viewport, motion.standard(), scrollBy)
                    }
                }
            )
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { viewport = it }
            .twoFingerZoom(zoom, handMode, { viewport }, scrollBy, isObjectDrag = { objectDrag })
            .then(doubleTapZoom)
    ) {
        PageColumn(
            state = state,
            listState = listState,
            zoom = zoom,
            widthPx = viewport.width,
            userScroll = state.tool.taps,
            onEvent = onEvent,
            contentPadding = contentPadding,
            onObjectDrag = { objectDrag = it }
        )
    }
}

/**
 * The scaled `LazyColumn` of pages.
 *
 * @param widthPx render width of the page images; 0 before the list is measured.
 * @param userScroll true when one finger may scroll the list (Hand, Text, Note); drawing tools need
 *   the touch.
 * @param onObjectDrag told whether a selection drag is running (see the file header).
 */
@Composable
private fun PageColumn(
    state: AnnotateUiState,
    listState: LazyListState,
    zoom: PageListZoomState,
    widthPx: Int,
    userScroll: Boolean,
    onEvent: (AnnotateEvent) -> Unit,
    contentPadding: PaddingValues,
    onObjectDrag: (Boolean) -> Unit
) {
    val spacing = PaperloomTheme.spacing
    // Recompose pages only when crossing the threshold, not on every pinch frame.
    val zoomedIn by remember(zoom) { derivedStateOf { zoom.isZoomedIn } }
    val detailWidthPx = (widthPx * DETAIL_FACTOR).coerceAtMost(MAX_DETAIL_WIDTH_PX)
    val style = state.inkStyle()
    LazyColumn(
        state = listState,
        userScrollEnabled = userScroll,
        modifier = Modifier
            .fillMaxSize()
            // Read in the layer block so pinch frames redraw without recomposing.
            .graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offsetX
            },
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        items(count = state.pageCount, key = { it }) { index ->
            val page = state.pages[index]
            Box(modifier = Modifier.padding(horizontal = spacing.md)) {
                PdfPageImage(
                    model = if (widthPx > 0) state.pageImage(index, widthPx) else null,
                    aspectRatio = page.size.aspectRatio,
                    contentDescription = stringResource(R.string.annotate_cd_page, index + 1, state.pageCount),
                    detailModel = if (zoomedIn && widthPx > 0) state.pageImage(index, detailWidthPx) else null
                )
                AnnotationLayer(
                    pageIndex = index,
                    geometry = page.geometry,
                    annotations = state.annotationsOn(index),
                    selection = state.editor.selection,
                    glyphs = state.textLayouts[index],
                    style = style,
                    zoomScale = { zoom.scale },
                    onEvent = onEvent,
                    modifier = Modifier.matchParentSize(),
                    onObjectDrag = onObjectDrag
                )
            }
        }
    }
}

/**
 * Two-finger pinch zoom and pan in every tool, plus one-finger sideways pan while zoomed in Hand
 * mode, handled in the Initial pass before the list and the page layers see the touches.
 *
 * @param handMode true with the Hand tool (one finger pans sideways when zoomed).
 * @param viewport current size of the list.
 * @param onScroll applies a scroll correction (and the two-finger vertical pan) to the list.
 * @param isObjectDrag true while a selection is being dragged (no one-finger pan then, P11.4).
 */
private fun Modifier.twoFingerZoom(
    zoom: PageListZoomState,
    handMode: Boolean,
    viewport: () -> IntSize,
    onScroll: (Float) -> Unit,
    isObjectDrag: () -> Boolean = { false }
): Modifier = pointerInput(zoom, handMode) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val fingers = event.changes.count { it.pressed }
            val oneFingerPan = handMode && !isObjectDrag()
            if (fingers >= 2) {
                val zoomChange = event.calculateZoom()
                val pan = event.calculatePan()
                if (zoomChange != 1f || pan != Offset.Zero) {
                    onScroll(zoom.transform(event.calculateCentroid(useCurrent = true), pan, zoomChange, viewport()))
                }
                // Stops the list scrolling, the tap detector firing and the page layer drawing.
                event.changes.forEach { it.consume() }
            } else if (fingers == 1 && oneFingerPan && zoom.isZoomedIn) {
                zoom.panBy(event.calculatePan().x, viewport().width)
            }
        } while (event.changes.any { it.pressed })
    }
}

/** The active tool's look for the page layers' live preview. */
private fun AnnotateUiState.inkStyle(): InkStyle = InkStyle(
    tool = tool,
    color = Color(colorArgb).copy(alpha = opacity),
    widthPt = widthPt,
    shape = shape.kind,
    markup = if (isTextMarkup) markup.kind else null
)

/** Sharper bitmaps while zoomed in are this many times the list width… */
private const val DETAIL_FACTOR = 2

/** …but never wider than this (an A4 page at 2400 px wide is about 23 MB). */
private const val MAX_DETAIL_WIDTH_PX = 2400
