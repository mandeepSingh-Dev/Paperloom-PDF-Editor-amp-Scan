/**
 * One-finger taps and selection drags on a page (`feature:annotate`, P11.4 select, move, resize).
 *
 * Used by `AnnotationLayer` for the tools that tap ([AnnotateTool.taps]: Hand, Text, Note). It
 * never takes a touch it doesn't need, so one finger still scrolls the page list:
 * - **Hand, finger down on the selection** (inside its box, or on a corner handle of a single
 *   resizable selection): the touch is taken and the drag previews a move ([LiveEdit.Move], kept on
 *   the page) or a resize ([LiveEdit.Resize]; pictures keep their shape). Finger up sends one
 *   event, so the whole drag is one undo step (P11.2).
 * - **Anywhere else:** a tap (finger up before the long-press timeout, without the list having
 *   scrolled) sends `PageTapped`; with Hand, a long press sends `PageLongPressed` (multi-select).
 *
 * Positions arrive in the page's unscaled layout pixels at any zoom (see `AnnotationLayer`), so
 * the P11.1 mapper with origin 0,0 gives page points.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.geometry.CoordinateMapper
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.model.geometry.PageViewport
import com.paperloom.pdf.core.model.geometry.ScreenPoint
import kotlin.math.hypot

/**
 * What the tap handler needs; a data class so it can key `pointerInput` (a new selection or tool
 * restarts the handler).
 *
 * @property selected the selected annotations on this page.
 * @property slopPx touch radius on screen, in pixels at 1× zoom (half the 48 dp target).
 */
internal data class TapInput(
    val tool: AnnotateTool,
    val pageIndex: Int,
    val geometry: PageGeometry,
    val selected: List<Annotation>,
    val slopPx: Float
) {
    /** Corner handles show for one selected annotation that can be resized. */
    val hasHandles: Boolean get() = selected.singleOrNull()?.isResizable == true
}

/** True for kinds a corner drag resizes (markup sits on text; a note icon has a fixed size). */
internal val Annotation.isResizable: Boolean
    get() = this !is Annotation.TextMarkup && this !is Annotation.StickyNote

/**
 * Taps, long presses and selection drags for [input]'s tool; nothing for other tools.
 *
 * @param zoomScale reads the page list's current zoom.
 * @param onEdit receives the drag preview after every move, and null when it ends.
 * @param onEvent receives taps, long presses and finished drags.
 */
internal fun Modifier.tapInput(
    input: TapInput,
    zoomScale: () -> Float,
    onEdit: (LiveEdit?) -> Unit,
    onEvent: (AnnotateEvent) -> Unit
): Modifier = if (!input.tool.taps) {
    this
} else {
    pointerInput(input) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val pxPerPoint = size.width / input.geometry.displayedWidth
            val mapper = CoordinateMapper(input.geometry, PageViewport(0f, 0f, pxPerPoint))
            val toPage = { position: Offset ->
                mapper.screenToPage(ScreenPoint(position.x, position.y)).clampedTo(input.geometry)
            }
            val start = toPage(down.position)
            val slopPt = mapper.touchSlopInPoints(input.slopPx / zoomScale())
            val grab = if (input.tool == AnnotateTool.Hand) input.grabAt(start, slopPt) else null
            if (grab != null) {
                down.consume()
                var edit: LiveEdit? = null
                val completed = trackFinger(down.id) { position ->
                    edit = grab.editFor(start, toPage(position), input)
                    onEdit(edit)
                }
                onEdit(null)
                edit?.takeIf { completed }?.let { onEvent(it.toEvent()) }
            } else {
                awaitTap(down, viewConfiguration.longPressTimeoutMillis)?.let { long ->
                    onEvent(input.tapEvent(start, slopPt, long))
                }
            }
        }
    }
}

/** Where a drag grabbed the selection. */
private sealed interface Grab {
    /** Inside the selection: moves it. */
    data class Move(val bounds: PageRect) : Grab

    /** On a corner handle: resizes the single selection. */
    data class Resize(val bounds: PageRect, val corner: Corner, val keepAspect: Boolean) : Grab
}

/**
 * What a finger down at [point] grabs: a corner handle (checked first, so a handle wins over the
 * box it sits on), the inside of the selection box, or nothing.
 */
private fun TapInput.grabAt(point: PagePoint, slopPt: Float): Grab? {
    val bounds = selected.unionBounds() ?: return null
    val corner = if (hasHandles) {
        Corner.entries.firstOrNull { corner ->
            val handle = bounds.pointAt(corner)
            hypot(point.x - handle.x, point.y - handle.y) <= slopPt
        }
    } else {
        null
    }
    val inside = point.x in (bounds.left - slopPt)..(bounds.right + slopPt) &&
        point.y in (bounds.top - slopPt)..(bounds.bottom + slopPt)
    return when {
        corner != null -> Grab.Resize(bounds, corner, keepAspect = selected.single() is Annotation.Image)
        inside -> Grab.Move(bounds)
        else -> null
    }
}

/** The preview for a finger that went down at [start] and is now at [finger]. */
private fun Grab.editFor(start: PagePoint, finger: PagePoint, input: TapInput): LiveEdit = when (this) {
    is Grab.Move -> {
        val (dx, dy) = clampedMove(bounds, finger.x - start.x, finger.y - start.y, input.geometry)
        LiveEdit.Move(dx, dy)
    }
    is Grab.Resize -> LiveEdit.Resize(bounds.resizedFrom(corner, finger, keepAspect))
}

/** The event for a tap ([long] false) or long press at [point]; Text and Note treat both as a tap. */
private fun TapInput.tapEvent(point: PagePoint, slopPt: Float, long: Boolean): AnnotateEvent =
    if (long && tool == AnnotateTool.Hand) {
        AnnotateSelectEvent.PageLongPressed(pageIndex, point, slopPt)
    } else {
        AnnotatePlaceEvent.PageTapped(pageIndex, point, slopPt)
    }

/**
 * Waits for [down] to end as a tap or a long press, without taking the touch from the list (a
 * tap's lift isn't consumed either, so the list's double-tap zoom keeps working).
 *
 * @return false for a tap, true for a long press (the rest of that touch is then taken, so
 *   lifting doesn't scroll), or null when the list scrolled, a second finger joined, or the finger
 *   left the page.
 */
private suspend fun AwaitPointerEventScope.awaitTap(down: PointerInputChange, longPressMillis: Long): Boolean? {
    var cancelled = false
    val up = withTimeoutOrNull(longPressMillis) {
        waitForUpOrCancellation().also { if (it == null) cancelled = true }
    }
    return when {
        // Not consumed: the page list's double-tap zoom (Hand) still needs to see this lift.
        up != null -> false
        cancelled -> null
        else -> {
            // Long press: keep this touch so lifting or wiggling does nothing else.
            do {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed && it.id == down.id })
            true
        }
    }
}
