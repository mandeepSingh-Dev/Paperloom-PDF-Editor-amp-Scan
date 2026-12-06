/**
 * The viewer's page list and its gestures (`feature:viewer`, P6.1).
 *
 * - Pages are kit `PdfPageImage`s in a `LazyColumn`, laid out from their real sizes before they
 *   render. Only composed (visible) pages render; [PrefetchImages] warms the two pages before and
 *   after, so "visible ± 2" are ready and nothing else is touched.
 * - Pinch zoom and pan: [pinchToZoom] watches the touches in the *Initial* pass. Two fingers →
 *   it zooms (`ViewerZoomState`) and consumes the events so the list doesn't scroll as well. One
 *   finger while zoomed in → it only shifts the list sideways and leaves the vertical part to the
 *   list's own scrolling (which keeps fling).
 * - Tap toggles the bars; double tap zooms to 2.5× at the tapped point, or back to fit width.
 * - The page in the middle of the screen is reported as the current page.
 * - While zoomed in, each page also loads a sharper bitmap (twice the width, capped) drawn over
 *   the normal one.
 * - Reader settings can swap in a horizontal list or add single-page snapping (P15.3).
 * - While searching (P6.5), each page's matches are drawn over it (`SearchHighlights`).
 */
package com.paperloom.pdf.feature.viewer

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
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import com.paperloom.pdf.core.model.settings.ReaderLayout
import com.paperloom.pdf.core.model.settings.ReaderTheme
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.component.PrefetchImages
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.viewer.speech.SpeechHighlight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Scrollable, zoomable list of all pages.
 *
 * @param state the open document (pages, current page).
 * @param listState scroll position; created by the caller with the remembered start page.
 * @param zoom zoom state; created by the caller with the remembered zoom.
 * @param onEvent receives page changes, settled zoom and taps.
 * @param contentPadding room for the bars above and below the pages.
 * @param modifier applied to the gesture box around the list.
 */
@Composable
internal fun ViewerPageList(
    state: ViewerUiState,
    listState: LazyListState,
    zoom: ViewerZoomState,
    onEvent: (ViewerEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val horizontal = state.reader.layout != ReaderLayout.VERTICAL
    val motion = PaperloomTheme.motion
    val scope = rememberCoroutineScope()
    val currentOnEvent by rememberUpdatedState(onEvent)
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    // Recompose pages only when crossing the threshold, not on every pinch frame.
    val zoomedIn by remember(zoom) { derivedStateOf { zoom.isZoomedIn } }
    val pagePositions = remember { SelectionPagePositions() }
    val currentSelection by rememberUpdatedState(state.selection)
    val canSelectText by rememberUpdatedState(state.search == null)
    val widthPx = viewport.width
    val detailWidthPx = (widthPx * PageList.DETAIL_FACTOR).coerceAtMost(PageList.MAX_DETAIL_WIDTH_PX)

    ReportCurrentPage(listState) { currentOnEvent(ViewerEvent.PageChanged(it)) }
    PrefetchNeighbours(state, listState, widthPx)

    val scrollBy: (Float) -> Unit = { delta -> listState.dispatchRawDelta(delta) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewport = it }
            .onGloballyPositioned { pagePositions.viewport = it }
            .pinchToZoom(zoom, { viewport }, scrollBy, horizontal, { currentSelection == null }) {
                currentOnEvent(ViewerEvent.ZoomChanged(zoom.scale))
            }
            .pointerInput(zoom) {
                detectTapGestures(
                    onTap = { position ->
                        val hit = pagePositions.selectionAt(position)
                        if (hit != null) currentOnEvent(ViewerMoreEvent.PageTapped(hit.pageIndex, hit.x, hit.y))
                        else currentOnEvent(ViewerEvent.ToggleBars)
                    },
                    onLongPress = { position ->
                        if (canSelectText) pagePositions.selectionAt(position)?.let { currentOnEvent(it) }
                    },
                    onDoubleTap = { position ->
                        if (currentSelection != null) currentOnEvent(TextSelectionEvent.Clear)
                        else scope.launch {
                            zoom.animateTo(
                                zoom.doubleTapTarget(),
                                position.inScrollAxis(horizontal),
                                viewport.inScrollAxis(horizontal),
                                motion.standard(),
                                scrollBy
                            )
                            currentOnEvent(ViewerEvent.ZoomChanged(zoom.scale))
                        }
                    }
                )
            }
    ) {
        val page: @Composable (Int) -> Unit = { index ->
            ViewerPageItem(
                state = state,
                index = index,
                widthPx = widthPx,
                detailWidthPx = if (zoomedIn) detailWidthPx else 0,
                pagePositions = pagePositions,
                onEvent = onEvent
            )
        }
        if (horizontal) {
            ViewerHorizontalPages(state, listState, zoom, page)
        } else {
            PageColumn(state, listState, zoom, contentPadding, page)
        }
    }
}

/** The existing continuous vertical page strip. */
@Composable
private fun PageColumn(
    state: ViewerUiState,
    listState: LazyListState,
    zoom: ViewerZoomState,
    contentPadding: PaddingValues,
    page: @Composable (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().graphicsLayer {
            scaleX = zoom.scale
            scaleY = zoom.scale
            translationX = zoom.offsetX
        },
        contentPadding = contentPadding,
        userScrollEnabled = state.selection == null,
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        items(count = state.pageCount, key = { it }) { index ->
            Box(modifier = Modifier.padding(horizontal = spacing.md)) { page(index) }
        }
    }
}

@Composable
private fun ViewerPageItem(
    state: ViewerUiState,
    index: Int,
    widthPx: Int,
    detailWidthPx: Int,
    pagePositions: SelectionPagePositions,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectTextLabel = stringResource(R.string.viewer_selection_start)
    val detailModel = if (detailWidthPx > 0) state.pageImage(index, detailWidthPx) else null
    val treatment = state.reader.theme.takeUnless { it == ReaderTheme.DEFAULT }?.colors()
    Box(modifier = modifier.rotatePageView(state.viewTurns)) {
        DisposableEffect(index) {
            onDispose { pagePositions.pages.remove(index) }
        }
        PdfPageImage(
            model = if (widthPx > 0) state.pageImage(index, widthPx) else null,
            aspectRatio = state.pages[index].aspectRatio,
            contentDescription = stringResource(R.string.viewer_cd_page, index + 1, state.pageCount),
            modifier = Modifier
                .onGloballyPositioned { pagePositions.pages[index] = it }
                .semantics {
                    if (state.search == null) onLongClick(label = selectTextLabel) {
                        onEvent(TextSelectionEvent.StartAtBeginning(index))
                        true
                    }
                },
            detailModel = detailModel,
            colorFilter = treatment?.filter,
            paperColor = treatment?.paper
        )
        state.readAloud?.takeIf { it.pageIndex == index && it.bounds.isNotEmpty() }?.let {
            SpeechHighlight(it.bounds, modifier = Modifier.matchParentSize())
        }
        state.selection?.takeIf { it.pageIndex == index }?.let { selection ->
            ViewerSelectionOverlay(selection, onEvent, modifier = Modifier.matchParentSize())
        }
        state.search?.let { search ->
            SearchHighlights(search = search, pageIndex = index, modifier = Modifier.matchParentSize())
        }
    }
}

/**
 * Pinch zoom (two fingers) and sideways pan while zoomed (one finger), handled in the Initial pass
 * before the list sees the events. See the file header for why vertical movement is left alone.
 *
 * @param viewport current size of the list.
 * @param onScroll applies a scroll correction to the list.
 * @param horizontal transposes pan and zoom math when pages scroll sideways.
 * @param onSettled called once when a pinch ends.
 */
private fun Modifier.pinchToZoom(
    zoom: ViewerZoomState,
    viewport: () -> IntSize,
    onScroll: (Float) -> Unit,
    horizontal: Boolean,
    enabled: () -> Boolean,
    onSettled: () -> Unit
): Modifier = pointerInput(zoom, horizontal) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinched = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val fingers = event.changes.count { it.pressed }
            if (!enabled()) continue
            if (fingers >= 2) {
                val zoomChange = event.calculateZoom()
                val pan = event.calculatePan()
                if (zoomChange != 1f || pan != Offset.Zero) {
                    onScroll(
                        zoom.transform(
                            event.calculateCentroid(useCurrent = true).inScrollAxis(horizontal),
                            pan.inScrollAxis(horizontal),
                            zoomChange,
                            viewport().inScrollAxis(horizontal)
                        )
                    )
                }
                // Stop the list from scrolling and the tap detector from firing.
                event.changes.forEach { it.consume() }
                pinched = true
            } else if (fingers == 1 && zoom.isZoomedIn) {
                zoom.panBy(event.calculatePan().inScrollAxis(horizontal).x, viewport().inScrollAxis(horizontal).width)
            }
        } while (event.changes.any { it.pressed })
        if (pinched) onSettled()
    }
}

// ViewerZoomState expects its scroll axis to be Y; swapping axes reuses the same anchor math.
private fun Offset.inScrollAxis(horizontal: Boolean): Offset = if (horizontal) Offset(y, x) else this

private fun IntSize.inScrollAxis(horizontal: Boolean): IntSize = if (horizontal) IntSize(height, width) else this

/** Reports the page under the middle of the list whenever it changes. */
@Composable
private fun ReportCurrentPage(listState: LazyListState, onPage: (Int) -> Unit) {
    val currentOnPage by rememberUpdatedState(onPage)
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.centreItemIndex() ?: listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { currentOnPage(it) }
    }
}

/**
 * Index of the item covering the middle of the viewport, or null when the middle falls in the gap
 * between two pages. The list is scaled around its centre, so this holds at any zoom.
 */
private fun LazyListLayoutInfo.centreItemIndex(): Int? {
    val centre = (viewportStartOffset + viewportEndOffset) / 2
    return visibleItemsInfo.firstOrNull { centre >= it.offset && centre < it.offset + it.size }?.index
}

/** Loads the [PageList.PREFETCH_PAGES] pages before and after the visible ones into the image caches. */
@Composable
private fun PrefetchNeighbours(state: ViewerUiState, listState: LazyListState, widthPx: Int) {
    val neighbours by remember(listState, state.pageCount) {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (visible.isEmpty()) {
                emptyList()
            } else {
                val first = (visible.min() - PageList.PREFETCH_PAGES).coerceAtLeast(0)
                val last = (visible.max() + PageList.PREFETCH_PAGES).coerceAtMost(state.pageCount - 1)
                (first..last).filterNot { it in visible }
            }
        }
    }
    if (widthPx > 0) PrefetchImages(models = neighbours.map { state.pageImage(it, widthPx) })
}

/** Rendering limits of the page list (in an object: Detekt wants PascalCase top-level constants). */
private object PageList {
    /** Pages rendered ahead and behind the visible ones. */
    const val PREFETCH_PAGES = 2

    /** Sharper bitmaps while zoomed in are this many times the list width… */
    const val DETAIL_FACTOR = 2

    /** …but never wider than this (an A4 page at 2400 px wide is about 23 MB). */
    const val MAX_DETAIL_WIDTH_PX = 2400
}

/** Uses live layout coordinates so presses map correctly through scroll, padding and zoom. */
private class SelectionPagePositions {
    var viewport: LayoutCoordinates? = null
    val pages = mutableMapOf<Int, LayoutCoordinates>()

    fun selectionAt(position: Offset): TextSelectionEvent.Start? {
        val source = viewport?.takeIf { it.isAttached } ?: return null
        return pages.entries.firstNotNullOfOrNull { (index, coordinates) ->
            if (!coordinates.isAttached) return@firstNotNullOfOrNull null
            val local = coordinates.localPositionOf(source, position)
            val width = coordinates.size.width
            val height = coordinates.size.height
            val validSize = width > 0 && height > 0
            if (validSize && local.x in 0f..width.toFloat() && local.y in 0f..height.toFloat()) {
                TextSelectionEvent.Start(index, local.x / width, local.y / height)
            } else {
                null
            }
        }
    }
}
