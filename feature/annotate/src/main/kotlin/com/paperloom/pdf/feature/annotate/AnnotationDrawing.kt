/**
 * How annotations are painted on a page (`feature:annotate`, P11.3).
 *
 * `DrawScope` helpers used by the page layer (`AnnotationLayer`). The layer scales its canvas so
 * one unit is one page point, so every function here takes page-space values (P11.1 `PagePoint`,
 * P11.2 `Annotation`) as they are stored, and a 3 pt pen is 3 pt at any zoom. The look matches
 * what the writer (P11.5) must put in the appearance streams: round caps and joins, highlighter
 * as see-through ink, arrow heads as two short lines at ±[ArrowHead.ANGLE_DEGREES].
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Paints one stored annotation. Ink and shapes are drawn here; text markup, text boxes, notes and
 * stamps (P11.4) by `drawObject` with [objects]; pictures are composables over the canvas
 * (`AnnotationLayer`) and are skipped.
 *
 * @param objects text measurer and labels for the P11.4 kinds.
 */
internal fun DrawScope.drawAnnotation(annotation: Annotation, objects: ObjectPainter) {
    when (annotation) {
        is Annotation.Ink -> annotation.strokes.forEach { stroke ->
            drawInk(stroke, Color(annotation.colorArgb).copy(alpha = annotation.opacity), annotation.widthPt)
        }

        is Annotation.Shape -> {
            val color = Color(annotation.colorArgb)
            drawShape(annotation.kind, annotation.start, annotation.end, color, annotation.widthPt)
        }

        else -> drawObject(annotation, objects)
    }
}

/**
 * Paints a freehand line through [points] with round caps and joins. Points are joined by
 * quadratic curves through their midpoints, which smooths the corners a finger's sampled path
 * would otherwise show at high zoom; a single point (a tap) is a dot.
 *
 * @param color ink colour, alpha included (the highlighter's opacity).
 * @param widthPt line width in points.
 */
internal fun DrawScope.drawInk(points: List<PagePoint>, color: Color, widthPt: Float) {
    if (points.size == 1) {
        drawCircle(color = color, radius = widthPt / 2f, center = points[0].toOffset())
        return
    }
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val previous = points[i - 1]
            val current = points[i]
            quadraticTo(previous.x, previous.y, (previous.x + current.x) / 2f, (previous.y + current.y) / 2f)
        }
        lineTo(points.last().x, points.last().y)
    }
    drawPath(path, color, style = Stroke(width = widthPt, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Paints a shape from [start] to [end] (opposite corners for rectangles and ellipses, ends for
 * lines and arrows; the arrow head is at [end]).
 *
 * @param color outline colour.
 * @param widthPt outline width in points.
 */
internal fun DrawScope.drawShape(kind: ShapeKind, start: PagePoint, end: PagePoint, color: Color, widthPt: Float) {
    val stroke = Stroke(width = widthPt, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val topLeft = Offset(min(start.x, end.x), min(start.y, end.y))
    val size = Size(max(start.x, end.x) - topLeft.x, max(start.y, end.y) - topLeft.y)
    when (kind) {
        ShapeKind.Rectangle -> drawRect(color, topLeft, size, style = stroke)
        ShapeKind.Ellipse -> drawOval(color, topLeft, size, style = stroke)
        ShapeKind.Line -> drawLine(color, start.toOffset(), end.toOffset(), widthPt, StrokeCap.Round)
        ShapeKind.Arrow -> {
            drawLine(color, start.toOffset(), end.toOffset(), widthPt, StrokeCap.Round)
            drawArrowHead(start, end, color, widthPt)
        }
    }
}

/**
 * Paints the gesture under the finger the way it will look once committed; the eraser shows its
 * trail and a ring at the finger.
 *
 * @param color the active colour, alpha included.
 * @param widthPt the active thickness in points.
 * @param shape the active shape kind.
 * @param eraserColor colour of the eraser's trail and ring (a theme colour from the caller).
 */
internal fun DrawScope.drawLiveGesture(
    gesture: LiveGesture,
    color: Color,
    widthPt: Float,
    shape: ShapeKind,
    eraserColor: Color
) {
    when (gesture) {
        is LiveGesture.Stroke -> drawInk(gesture.points, color, widthPt)
        is LiveGesture.Drag -> drawShape(shape, gesture.start, gesture.end, color, widthPt)
        // Snapped to the page's text by drawMarkupPreview (it needs the character boxes).
        is LiveGesture.Markup -> Unit
        is LiveGesture.Erase -> {
            drawInk(gesture.points, eraserColor.copy(alpha = PaperloomInks.ERASER_TRAIL_OPACITY), gesture.radiusPt * 2f)
            drawCircle(
                color = eraserColor,
                radius = gesture.radiusPt,
                center = gesture.points.last().toOffset(),
                style = Stroke(width = gesture.radiusPt / ERASER_RING_DIVISOR)
            )
        }
    }
}

/**
 * Two short lines at the arrow's tip, each [ArrowHead.ANGLE_DEGREES] off the shaft, scaled with
 * the line width so thick arrows keep a visible head.
 */
private fun DrawScope.drawArrowHead(start: PagePoint, end: PagePoint, color: Color, widthPt: Float) {
    val angle = atan2(end.y - start.y, end.x - start.x)
    val length = max(widthPt * ArrowHead.LENGTH_PER_WIDTH, ArrowHead.MIN_LENGTH_PT)
    val spread = Math.toRadians(ArrowHead.ANGLE_DEGREES).toFloat()
    val tip = end.toOffset()
    for (side in listOf(-spread, spread)) {
        val wing = Offset(
            tip.x - length * cos(angle + side),
            tip.y - length * sin(angle + side)
        )
        drawLine(color, tip, wing, widthPt, StrokeCap.Round)
    }
}

/** This page point as a canvas offset (the canvas is already scaled to points). */
private fun PagePoint.toOffset(): Offset = Offset(x, y)

/** The eraser ring's line is its radius divided by this. */
private const val ERASER_RING_DIVISOR = 6f

/** Arrow-head proportions, shared with the P11.5 writer's appearance stream. */
internal object ArrowHead {
    /** Each wing is this far off the shaft. */
    const val ANGLE_DEGREES = 28.0

    /** Wing length per point of line width… */
    const val LENGTH_PER_WIDTH = 4f

    /** …but never shorter than this, in points. */
    const val MIN_LENGTH_PT = 8f
}
