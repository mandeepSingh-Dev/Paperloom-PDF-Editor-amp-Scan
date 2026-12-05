/**
 * How signature strokes are painted (`feature:sign`, P12.1).
 *
 * `DrawScope` helpers for the pad (strokes at their own pixel positions) and the saved tiles (the
 * drawing scaled to fit). The look matches the stored PNG (`core:data` `SignaturePng`): each
 * segment is a line at the mean width of its two points with round caps, a tap is a dot.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.SignaturePoint
import com.paperloom.pdf.core.model.signature.SignatureStroke
import kotlin.math.min

/**
 * Paints [strokes] where they were drawn (pad pixels = this canvas's pixels).
 *
 * @param color the ink.
 */
internal fun DrawScope.drawSignatureStrokes(strokes: List<SignatureStroke>, color: Color) {
    strokes.forEach { drawStrokePoints(it.points, color) }
}

/**
 * Paints one path of points: a dot for a tap, else each segment with its own width.
 *
 * @param color the ink.
 */
internal fun DrawScope.drawStrokePoints(points: List<SignaturePoint>, color: Color) {
    if (points.size == 1) {
        drawCircle(color = color, radius = points[0].width / 2f, center = Offset(points[0].x, points[0].y))
    } else {
        for (i in 1 until points.size) {
            val from = points[i - 1]
            val to = points[i]
            drawLine(
                color = color,
                start = Offset(from.x, from.y),
                end = Offset(to.x, to.y),
                strokeWidth = (from.width + to.width) / 2f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Paints [drawing] scaled to fit this canvas inside [paddingPx], centred, in its own ink. Nothing
 * is painted for an empty drawing.
 */
internal fun DrawScope.drawSignatureFitted(drawing: SignatureDrawing, paddingPx: Float) {
    val bounds = drawing.bounds() ?: return
    // Guard against a single dot (zero-size box) dividing by zero.
    val inkWidth = bounds.width.coerceAtLeast(1f)
    val inkHeight = bounds.height.coerceAtLeast(1f)
    val factor = min((size.width - 2f * paddingPx) / inkWidth, (size.height - 2f * paddingPx) / inkHeight)
        .coerceAtLeast(0f)
    val left = (size.width - inkWidth * factor) / 2f - bounds.left * factor
    val top = (size.height - inkHeight * factor) / 2f - bounds.top * factor
    withTransform({
        translate(left, top)
        scale(factor, factor, pivot = Offset.Zero)
    }) {
        drawSignatureStrokes(drawing.strokes, Color(drawing.colorArgb))
    }
}
