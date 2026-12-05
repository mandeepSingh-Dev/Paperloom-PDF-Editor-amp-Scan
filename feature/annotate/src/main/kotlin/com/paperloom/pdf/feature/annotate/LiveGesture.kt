/**
 * The drawing gesture under the finger (`feature:annotate`, P11.3).
 *
 * Held in the page layer's composition while a finger is down (it changes every frame, so it never
 * goes through the ViewModel) and drawn as a preview; on finger up [toEvent] turns it into the one
 * event that becomes an undo step. All points are in page space (P11.1 `PagePoint`: the displayed
 * page in points, y down), clamped to the page so ink never lands off the paper. Pure values.
 * P11.4 added [LiveGesture.Markup] (a text markup drag, previewed snapped to the text lines).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PagePoint
import kotlin.math.hypot

/** A gesture in progress on one page. */
sealed interface LiveGesture {
    /** The page it is on. */
    val pageIndex: Int

    /**
     * A pen or highlighter stroke.
     *
     * @property points the path so far, in page points; never empty.
     */
    data class Stroke(override val pageIndex: Int, val points: List<PagePoint>) : LiveGesture

    /**
     * A shape being dragged.
     *
     * @property start where the finger went down.
     * @property end where it is now.
     */
    data class Drag(override val pageIndex: Int, val start: PagePoint, val end: PagePoint) : LiveGesture

    /**
     * An eraser being dragged.
     *
     * @property points the finger's path so far; never empty.
     * @property radiusPt the eraser's radius in page points at the current zoom.
     */
    data class Erase(override val pageIndex: Int, val points: List<PagePoint>, val radiusPt: Float) : LiveGesture

    /**
     * A highlight / underline / strikethrough drag (P11.4).
     *
     * @property start where the finger went down.
     * @property end where it is now.
     * @property reachPt how far from text the drag may start, in page points at the current zoom.
     */
    data class Markup(
        override val pageIndex: Int,
        val start: PagePoint,
        val end: PagePoint,
        val reachPt: Float
    ) : LiveGesture

    /** Companion: starting a gesture. */
    companion object {
        /**
         * The gesture [tool] starts with a finger down at [point].
         *
         * @param radiusPt the eraser radius, or for text markup its reach, in page points (ignored by
         *   other tools).
         * @param textMarkup true when the Highlight tool snaps to text (P11.4) instead of drawing ink.
         * @return the new gesture, or null for tools that don't draw (Hand, Text, Note).
         */
        fun start(
            tool: AnnotateTool,
            pageIndex: Int,
            point: PagePoint,
            radiusPt: Float,
            textMarkup: Boolean = false
        ): LiveGesture? =
            when (tool) {
                AnnotateTool.Highlighter ->
                    if (textMarkup) Markup(pageIndex, point, point, radiusPt) else Stroke(pageIndex, listOf(point))
                AnnotateTool.Pen -> Stroke(pageIndex, listOf(point))
                AnnotateTool.Shapes -> Drag(pageIndex, point, point)
                AnnotateTool.Eraser -> Erase(pageIndex, listOf(point), radiusPt)
                else -> null
            }
    }
}

/**
 * This gesture with the finger moved to [point].
 *
 * Paths skip points closer than [minStepPt] to the last one: a finger reports up to 240 moves a
 * second, and most of them are sub-pixel jitter that only makes the stored `/InkList` bigger.
 *
 * @param minStepPt the smallest step worth keeping, in page points.
 */
fun LiveGesture.movedTo(point: PagePoint, minStepPt: Float): LiveGesture = when (this) {
    is LiveGesture.Stroke -> if (points.last().distanceTo(point) < minStepPt) this else copy(points = points + point)
    is LiveGesture.Drag -> copy(end = point)
    is LiveGesture.Erase -> if (points.last().distanceTo(point) < minStepPt) this else copy(points = points + point)
    is LiveGesture.Markup -> copy(end = point)
}

/** The event that commits this gesture as one undo step. */
fun LiveGesture.toEvent(): AnnotateEvent = when (this) {
    is LiveGesture.Stroke -> AnnotateEvent.StrokeFinished(pageIndex, points)
    is LiveGesture.Drag -> AnnotateEvent.ShapeFinished(pageIndex, start, end)
    is LiveGesture.Erase -> AnnotateEvent.EraseFinished(pageIndex, points, radiusPt)
    is LiveGesture.Markup -> AnnotatePlaceEvent.MarkupFinished(pageIndex, start, end, reachPt)
}

/**
 * This point moved onto the displayed page (edges included), so a stroke that slides off the
 * paper runs along its edge instead of being stored outside the crop box.
 */
fun PagePoint.clampedTo(geometry: PageGeometry): PagePoint =
    PagePoint(x.coerceIn(0f, geometry.displayedWidth), y.coerceIn(0f, geometry.displayedHeight))

/** Straight-line distance to [other], in points. */
private fun PagePoint.distanceTo(other: PagePoint): Float = hypot(other.x - x, other.y - y)
