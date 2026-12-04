/**
 * Drag-to-reorder for a `LazyVerticalGrid` (`core:ui`, component, Phase 10).
 *
 * The kit copy of the Page organizer's grid drag (`feature:tools-pages` `GridReorder`, P8.2), so
 * the create tools (Images to PDF's picture grid, Scan review's Reorder sheet) can use it without
 * depending on another feature (ADR-005). A long press lifts a tile (it follows the finger via
 * `translationX/Y`); when the tile's centre passes over another reorderable tile,
 * [ReorderableGridState] reports `onMove(from, to)` (the ViewModel moves it in its list) and
 * corrects the offset by the distance the tile jumped, so it stays under the finger. Near the top
 * or bottom edge the grid scrolls by itself ([ReorderableGridAutoScroll]).
 *
 * Only items whose grid key is a `Long` take part: other items in the same grid (an "Add" tile, a
 * settings card) are never targets, so a drag can't swap a picture with them. Pure UI mechanics;
 * the order lives in the caller's state. TalkBack users need "Move earlier / later" actions on
 * each tile instead (the callers add them).
 */
package com.paperloom.pdf.core.ui.component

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
 * Callbacks of a grid drag. Positions are indexes **among the grid's items** (as `LazyGridItemInfo`
 * reports them), so keep reorderable items first, before any extra items.
 *
 * @property onMove the lifted tile should move from one position to another.
 * @property onStart a tile with this key was lifted.
 * @property onEnd the finger lifted (true) or the gesture was cancelled (false).
 */
class ReorderableGridCallbacks(
    val onMove: (from: Int, to: Int) -> Unit,
    val onStart: (key: Long) -> Unit = {},
    val onEnd: (committed: Boolean) -> Unit = {}
)

/**
 * Which tile is lifted and how far it has moved.
 *
 * @param gridState the grid's state, for the tiles' current positions.
 * @param callbacks latest callbacks.
 */
@Stable
class ReorderableGridState internal constructor(
    private val gridState: LazyGridState,
    private val callbacks: State<ReorderableGridCallbacks>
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
        // The reorderable tile whose bounds hold the lifted tile's centre takes its place.
        val target = tiles.firstOrNull { tile ->
            tile.key is Long && tile.key != key && tile.contains(centre)
        } ?: return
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

/**
 * Remembers a [ReorderableGridState] for [gridState]; [callbacks] may change between compositions.
 *
 * @return the state to pass to [reorderableGridHandle], [reorderableGridItem] and
 *   [ReorderableGridAutoScroll].
 */
@Composable
fun rememberReorderableGridState(gridState: LazyGridState, callbacks: ReorderableGridCallbacks): ReorderableGridState {
    val latest = rememberUpdatedState(callbacks)
    return remember(gridState) { ReorderableGridState(gridState, latest) }
}

/**
 * Scrolls the grid every frame while a lifted tile sits near its top or bottom edge. Put it next to
 * the grid (it draws nothing).
 *
 * @param state the drag state.
 * @param gridState the grid to scroll.
 */
@Composable
fun ReorderableGridAutoScroll(state: ReorderableGridState, gridState: LazyGridState) {
    val dragging = state.draggingKey != null
    LaunchedEffect(dragging) {
        while (dragging) {
            withFrameNanos { }
            val speed = state.autoScrollSpeed()
            if (speed != 0f) state.scrolled(gridState.scrollBy(speed))
        }
    }
}

/**
 * Makes this tile liftable with a long press.
 *
 * @param state the drag state.
 * @param key the tile's grid key (a `Long`).
 */
fun Modifier.reorderableGridHandle(state: ReorderableGridState, key: Long): Modifier = pointerInput(state, key) {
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
 * @param state the drag state.
 * @param key the tile's grid key.
 * @param liftedScale scale of the lifted tile (1 with reduced motion).
 * @param liftedTilt its tilt in degrees (0 with reduced motion).
 */
fun Modifier.reorderableGridItem(
    state: ReorderableGridState,
    key: Long,
    liftedScale: Float = ReorderableGridDefaults.LIFTED_SCALE,
    liftedTilt: Float = ReorderableGridDefaults.LIFTED_TILT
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

/** Lift look of a dragged tile (the organizer's canvas values). */
object ReorderableGridDefaults {
    /** Scale of a lifted tile (canvas `Organize`: 1.06). */
    const val LIFTED_SCALE = 1.06f

    /** Tilt of a lifted tile in degrees (canvas `Organize`: −4). */
    const val LIFTED_TILT = -4f
}
