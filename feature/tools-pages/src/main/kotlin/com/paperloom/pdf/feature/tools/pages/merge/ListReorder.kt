/**
 * Drag-to-reorder for a `LazyColumn` (`feature:tools-pages`, P8.1 Merge list).
 *
 * The project has no reorder library, and Merge only needs a vertical list with a drag handle, so
 * this is a small state holder: dragging a row's handle lifts the row (it follows the finger via
 * `translationY`); when the row's centre passes over a neighbour, [ListReorderState] reports
 * `onMove(from, to)` (the ViewModel reorders its list) and corrects the offset by the distance the
 * row jumped, so it stays under the finger. Pure UI mechanics: the order itself lives in the
 * ViewModel. TalkBack users get "Move up / Move down" actions on each row instead.
 */
package com.paperloom.pdf.feature.tools.pages.merge

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex

/**
 * Which row is being dragged and how far it has moved.
 *
 * @param listState the list's state, for the rows' current positions.
 * @param onMove latest move callback (from, to) in list indices.
 */
@Stable
internal class ListReorderState(
    private val listState: LazyListState,
    private val onMove: State<(Int, Int) -> Unit>
) {

    /** Key of the row under the finger, or null. */
    var draggingKey: Any? by mutableStateOf(null)
        private set

    /** The dragged row's offset from its laid-out position, in px. */
    var offset: Float by mutableFloatStateOf(0f)
        private set

    /** The finger went down on [key]'s handle. */
    fun start(key: Any) {
        draggingKey = key
        offset = 0f
    }

    /** The finger moved by [deltaY] px. */
    fun drag(deltaY: Float) {
        val key = draggingKey ?: return
        offset += deltaY
        val rows = listState.layoutInfo.visibleItemsInfo
        val current = rows.firstOrNull { it.key == key } ?: return
        val centre = current.offset + offset + current.size / 2f
        // A neighbour whose span contains the dragged row's centre swaps with it.
        val target = rows.firstOrNull { row ->
            row.key != key && row.contentType == current.contentType &&
                centre >= row.offset && centre < row.offset + row.size
        } ?: return
        onMove.value(current.index, target.index)
        // The row is laid out at the target's place on the next frame; keep it under the finger.
        offset -= (target.offset - current.offset)
    }

    /** The finger lifted (or the gesture was cancelled). */
    fun end() {
        draggingKey = null
        offset = 0f
    }
}

/** Remembers a [ListReorderState] for [listState]; [onMove] may change between compositions. */
@Composable
internal fun rememberListReorderState(listState: LazyListState, onMove: (Int, Int) -> Unit): ListReorderState {
    val latest = rememberUpdatedState(onMove)
    return remember(listState) { ListReorderState(listState, latest) }
}

/** Makes this element the drag handle of the row with [key]. */
internal fun Modifier.reorderHandle(state: ListReorderState, key: Any): Modifier = pointerInput(state, key) {
    detectDragGestures(
        onDragStart = { state.start(key) },
        onDragEnd = { state.end() },
        onDragCancel = { state.end() },
        onDrag = { change, amount ->
            change.consume()
            state.drag(amount.y)
        }
    )
}

/**
 * Applies the drag offset to the row with [key] and draws it above its neighbours while dragged.
 *
 * @param liftedScale scale of the lifted row (`PaperloomMotion.LIFTED_SCALE`, 1 with reduced motion).
 *   The row draws its own lifted shadow (it knows its shape).
 */
internal fun Modifier.reorderItem(state: ListReorderState, key: Any, liftedScale: Float): Modifier {
    val dragging = state.draggingKey == key
    return zIndex(if (dragging) 1f else 0f).graphicsLayer {
        translationY = if (dragging) state.offset else 0f
        val scale = if (dragging) liftedScale else 1f
        scaleX = scale
        scaleY = scale
    }
}
