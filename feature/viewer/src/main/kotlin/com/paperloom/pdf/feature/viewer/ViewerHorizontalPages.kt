/**
 * Continuous horizontal and snapping single-page Viewer layouts (feature:viewer, P15.3).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.paperloom.pdf.core.model.settings.ReaderLayout
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Browses full-page slots horizontally, with snapping enabled in Single page mode.
 * @param state document and active reading mode.
 * @param listState scroll position, shared with page jumps and current-page tracking.
 * @param zoom transforms the page strip for zoom and cross-axis pan.
 * @param page renders the page at the supplied index.
 * @param modifier applied to the horizontal viewport.
 */
@Composable
internal fun ViewerHorizontalPages(
    state: ViewerUiState,
    listState: LazyListState,
    zoom: ViewerZoomState,
    page: @Composable (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val fling = if (state.reader.layout == ReaderLayout.SINGLE_PAGE) {
        val provider = remember(listState) { ReaderPageSnap(listState) }
        rememberSnapFlingBehavior(provider)
    } else {
        ScrollableDefaults.flingBehavior()
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val slotWidth = maxWidth
        val availableHeight = maxHeight
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationY = zoom.offsetX
            },
            flingBehavior = fling,
            userScrollEnabled = state.selection == null
        ) {
            items(count = state.pageCount, key = { it }) { index ->
                val aspect = state.pages[index].aspectRatio
                val displayedAspect = if (state.viewTurns % 2 == 0) aspect else 1f / aspect
                val width = minOf(slotWidth - spacing.md * 2, availableHeight * displayedAspect)
                Box(modifier = Modifier.width(slotWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(width.coerceAtLeast(spacing.xxs))) { page(index) }
                }
            }
        }
    }
}

/** Skips inertial travel before snapping, so a short fast swipe advances to the adjacent page. */
private class ReaderPageSnap(listState: LazyListState) :
    SnapLayoutInfoProvider by SnapLayoutInfoProvider(listState, SnapPosition.Start) {
    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float = 0f
}
