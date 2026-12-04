/**
 * Drag-to-reorder for a `LazyVerticalGrid` (`feature:tools-pages`, P8.2 Page organizer).
 *
 * The grid version of Merge's `ListReorder`: a long press lifts a tile (it follows the finger in
 * both directions via `translationX/Y`); when the tile's centre passes over another tile,
 * [GridReorderState] reports `onMove(from, to)` (the ViewModel moves it in its display list) and
 * corrects the offset by the distance the tile jumped, so it stays under the finger. Near the top
 * or bottom edge the grid scrolls by itself ([GridAutoScroll]) so a page can travel through a long
 * file. Pure UI mechanics: the order lives in the ViewModel, which records one move per drag.
 * TalkBack users get "Move earlier / later" actions on each tile instead.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

/**
 * Callbacks of a grid drag, all in display positions.
 *
 * @property onStart a tile was lifted (its key).
 * @property onMove the lifted tile should move from one position to another.
 * @property onEnd the finger lifted (true) or the gesture was cancelled (false).
 */
internal class GridReorderCallbacks(
    val onStart: (Long) -> Unit,
    val onMove: (Int, Int) -> Unit,
    val onEnd: (Boolean) -> Unit
)

/**
 * Which tile is lifted and how far it has moved.
 *
 * @param gridState the grid's state, for the tiles' current positions.
 * @param callbacks latest callbacks.
 */
@Stable
internal class GridReorderState(
    private val gridState: LazyGridState,
    private val callbacks: State<GridReorderCallbacks>
) {

    /** Key of the tile under the finger, or null. */
    var draggingKey: Long? by mutableStateOf(null)
        private set

    /** The lifted tile's offset from its laid-out position, in px. */
    var offset: Offset by mutableStateOf(Offset.Zero)
        private set

    /** The long press lifted [key]. */
    fun start(key: Long) {
        draggingKey = key
        offset = Offset.Zero
        callbacks.value.onStart(key)
    }

    /** The finger moved by [delta] px. */
    fun drag(delta: Offset) {
        val key = draggingKey ?: return
        offset += delta
        val tiles = gridState.layoutInfo.visibleItemsInfo
        val current = tiles.firstOrNull { it.key == key } ?: return
        val centre = current.topLeft() + offset + Offset(current.size.width / 2f, current.size.height / 2f)
        // The tile whose bounds hold the lifted tile's centre takes its place.
        val target = tiles.firstOrNull { tile -> tile.key != key && tile.contains(centre) } ?: return
        callbacks.value.onMove(current.index, target.index)
        // The tile is laid out at the target's place on the next frame; keep it under the finger.
        offset -= target.topLeft() - current.topLeft()
    }

    /**
     * Auto-scroll speed for this frame, in px (negative = up): only while the lifted tile's centre
     * is within the top or bottom [EDGE_FRACTION] of the grid, faster the closer it gets.
     */
    fun autoScrollSpeed(): Float {
        val key = draggingKey ?: return 0f
        val info = gridState.layoutInfo
        val current = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        val height = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
        if (height <= 0f) return 0f
        val centreY = current.offset.y + offset.y + current.size.height / 2f - info.viewportStartOffset
        val edge = height * EDGE_FRACTION
        val maxSpeed = height * MAX_SPEED_FRACTION
        return when {
            centreY < edge -> -maxSpeed * (1f - centreY.coerceAtLeast(0f) / edge)
            centreY > height - edge -> maxSpeed * (1f - (height - centreY).coerceAtLeast(0f) / edge)
            else -> 0f
        }
    }

    /**
     * The grid scrolled by [consumed] px under the lifted tile: its laid-out place moved the other
     * way, so the offset grows by the same amount to keep it under the finger; then it may swap.
     */
    fun scrolled(consumed: Float) {
        if (draggingKey == null || consumed == 0f) return
        drag(Offset(0f, consumed))
    }

    /** The finger lifted ([commit]) or the gesture was cancelled. */
    fun end(commit: Boolean) {
        if (draggingKey == null) return
        draggingKey = null
        offset = Offset.Zero
        callbacks.value.onEnd(commit)
    }

    private fun LazyGridItemInfo.topLeft(): Offset = Offset(offset.x.toFloat(), offset.y.toFloat())

    private fun LazyGridItemInfo.contains(point: Offset): Boolean =
        point.x >= offset.x && point.x < offset.x + size.width &&
            point.y >= offset.y && point.y < offset.y + size.height

    private companion object {
        /** Share of the grid height at each edge that starts auto-scrolling. */
        const val EDGE_FRACTION = 0.15f

        /** Fastest auto-scroll per frame, as a share of the grid height (density-independent). */
        const val MAX_SPEED_FRACTION = 0.02f
    }
}

/** Remembers a [GridReorderState] for [gridState]; [callbacks] may change between compositions. */
@Composable
internal fun rememberGridReorderState(gridState: LazyGridState, callbacks: GridReorderCallbacks): GridReorderState {
    val latest = rememberUpdatedState(callbacks)
    return remember(gridState) { GridReorderState(gridState, latest) }
}

/** Scrolls the grid every frame while a lifted tile sits near its top or bottom edge. */
@Composable
internal fun GridAutoScroll(state: GridReorderState, gridState: LazyGridState) {
    val dragging = state.draggingKey != null
    LaunchedEffect(dragging) {
        while (dragging) {
            withFrameNanos { }
            val speed = state.autoScrollSpeed()
            if (speed != 0f) state.scrolled(gridState.scrollBy(speed))
        }
    }
}

/** Makes this tile liftable with a long press; [key] is its grid key. */
internal fun Modifier.gridReorderHandle(state: GridReorderState, key: Long): Modifier = pointerInput(state, key) {
    detectDragGesturesAfterLongPress(
        onDragStart = { state.start(key) },
        onDragEnd = { state.end(commit = true) },
        onDragCancel = { state.end(commit = false) },
        onDrag = { change, amount ->
            change.consume()
            state.drag(amount)
        }
    )
}

/**
 * Applies the drag offset to the tile with [key] and draws it above the others while lifted.
 *
 * @param liftedScale scale of the lifted tile (canvas 1.06; 1 with reduced motion).
 * @param liftedTilt its tilt in degrees (canvas −4; 0 with reduced motion).
 */
internal fun Modifier.gridReorderItem(
    state: GridReorderState,
    key: Long,
    liftedScale: Float,
    liftedTilt: Float
): Modifier {
    val dragging = state.draggingKey == key
    return zIndex(if (dragging) 1f else 0f).graphicsLayer {
        translationX = if (dragging) state.offset.x else 0f
        translationY = if (dragging) state.offset.y else 0f
        val scale = if (dragging) liftedScale else 1f
        scaleX = scale
        scaleY = scale
        rotationZ = if (dragging) liftedTilt else 0f
    }
}
