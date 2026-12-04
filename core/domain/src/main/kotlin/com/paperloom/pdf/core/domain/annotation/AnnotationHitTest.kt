/**
 * Which annotation is under a finger (`core:domain`, P11.2 selection model).
 *
 * Used by selection (tap to select, P11.4) and the eraser (P11.3). Works in page space: the UI
 * converts the touch with `CoordinateMapper.screenToPage` and the touch radius with
 * `CoordinateMapper.touchSlopInPoints`, so a hit feels the same at every zoom. Lines (ink, line and
 * arrow shapes) are hit only near the line itself, so tapping the empty middle of a big scribble
 * selects what is underneath; everything else is hit anywhere inside its bounds.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationDocument
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.PagePoint
import kotlin.math.hypot

/**
 * The top-most annotation on [pageIndex] under [point], or null.
 *
 * @param pageIndex zero-based page that was touched.
 * @param point the touch in page points.
 * @param slopPt touch radius in page points (half the 48 dp target, converted at the current zoom).
 * @return the annotation drawn last among those hit (what the user sees on top).
 */
fun AnnotationDocument.hitTest(pageIndex: Int, point: PagePoint, slopPt: Float): Annotation? =
    annotations.lastOrNull { it.pageIndex == pageIndex && it.isHitBy(point, slopPt) }

/**
 * Every annotation on [pageIndex] under [point], bottom first (the eraser removes all of them).
 *
 * @param pageIndex zero-based page.
 * @param point the touch in page points.
 * @param slopPt touch radius in page points.
 * @param filter only annotations it accepts are tested (e.g. the eraser tests only ink).
 * @return the annotations hit, in drawing order.
 */
fun AnnotationDocument.allHits(
    pageIndex: Int,
    point: PagePoint,
    slopPt: Float,
    filter: (Annotation) -> Boolean = { true }
): List<Annotation> = annotations.filter { it.pageIndex == pageIndex && filter(it) && it.isHitBy(point, slopPt) }

/**
 * True when [point] is within [slopPt] of what this annotation draws.
 *
 * @param point the touch in page points.
 * @param slopPt touch radius in page points.
 */
fun Annotation.isHitBy(point: PagePoint, slopPt: Float): Boolean = when (this) {
    is Annotation.Ink -> strokes.any { it.isNear(point, slopPt + widthPt / 2f) }
    is Annotation.Shape ->
        if (kind == ShapeKind.Line || kind == ShapeKind.Arrow) {
            listOf(start, end).isNear(point, slopPt + widthPt / 2f)
        } else {
            insideBounds(point, slopPt)
        }
    else -> insideBounds(point, slopPt)
}

/** Inside [Annotation.bounds] grown by [slop] on every side. */
private fun Annotation.insideBounds(point: PagePoint, slop: Float): Boolean {
    val box = bounds
    return point.x in (box.left - slop)..(box.right + slop) && point.y in (box.top - slop)..(box.bottom + slop)
}

/**
 * True when [point] is within [radius] of this polyline: of any segment, or of the only point when
 * the stroke is a single dot.
 */
private fun List<PagePoint>.isNear(point: PagePoint, radius: Float): Boolean {
    if (size == 1) return hypot(point.x - this[0].x, point.y - this[0].y) <= radius
    return zipWithNext().any { (a, b) -> distanceToSegment(point, a, b) <= radius }
}

/**
 * Shortest distance from [p] to the segment [a]–[b].
 *
 * Projects [p] onto the infinite line through a and b, clamps the projection parameter `t` to 0..1
 * so the nearest point stays on the segment, and measures to that point. A zero-length segment
 * (two equal points, common at the start of a stroke) falls back to the distance to [a].
 */
private fun distanceToSegment(p: PagePoint, a: PagePoint, b: PagePoint): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lengthSquared = dx * dx + dy * dy
    val t = if (lengthSquared == 0f) 0f else (((p.x - a.x) * dx + (p.y - a.y) * dy) / lengthSquared).coerceIn(0f, 1f)
    return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
}
