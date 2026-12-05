/**
 * Path and paint helpers for annotation appearance streams (`core:pdf`, P11.5 annotation writer).
 *
 * Every appearance stream the writer builds is drawn in **page space** (the displayed page in points, top-left
 * origin, y down: P11.1 `PagePoint`), exactly the space Annotate draws in, and the stream's `/Matrix`
 * ([pageToPdfTransform]) turns that into PDF space. So these helpers take page-space values as stored in the
 * `Annotation` and never think about crop boxes or `/Rotate`; the only care needed is that page space is mirrored
 * compared with PDF space (y grows down), which matters for text and pictures only (see `AnnotationText.kt` and
 * `AnnotationAppearances.drawPicture`).
 *
 * Used by `AnnotationAppearances.kt`. All functions block (they write to the stream); call them on IO.
 */
package com.paperloom.pdf.core.pdf.annotation.write

import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import com.tom_roush.harmony.awt.geom.AffineTransform
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import kotlin.math.min

/**
 * The affine map from this page's page space to PDF space, for an appearance stream's `/Matrix`.
 *
 * `PageGeometry.toPdf` is affine for every quarter turn, so three mapped points give the whole matrix: the origin
 * gives the translation, and the unit x / y steps give the two columns. With a form `/BBox` in page space, the BBox
 * mapped by this matrix is exactly the annotation's `/Rect`, so viewers apply no extra scaling (PDF 32000 §12.5.5).
 *
 * @return `[a b c d e f]` as an AffineTransform (m00 = a, m10 = b, m01 = c, m11 = d, m02 = e, m12 = f).
 */
internal fun PageGeometry.pageToPdfTransform(): AffineTransform {
    val origin = toPdf(PagePoint(0f, 0f))
    val unitX = toPdf(PagePoint(1f, 0f))
    val unitY = toPdf(PagePoint(0f, 1f))
    return AffineTransform(
        unitX.x - origin.x,
        unitX.y - origin.y,
        unitY.x - origin.x,
        unitY.y - origin.y,
        origin.x,
        origin.y
    )
}

/**
 * Sets both the stroke and the fill colour.
 *
 * @param argb the colour as `0xAARRGGBB`; its alpha is ignored (opacity goes through [setOpacity]).
 */
internal fun PDPageContentStream.setColor(argb: Int) {
    val red = channel(argb, RED_SHIFT)
    val green = channel(argb, GREEN_SHIFT)
    val blue = channel(argb, 0)
    setStrokingColor(red, green, blue)
    setNonStrokingColor(red, green, blue)
}

/**
 * Sets the stroke and fill opacity for what follows (an `/ExtGState` with `CA` / `ca`, added to the stream's
 * resources by PdfBox). Wrap it in save / restore to limit it.
 *
 * @param opacity 0..1.
 */
internal fun PDPageContentStream.setOpacity(opacity: Float) {
    val state = PDExtendedGraphicsState()
    state.setStrokingAlphaConstant(opacity)
    state.setNonStrokingAlphaConstant(opacity)
    setGraphicsStateParameters(state)
}

/**
 * Sets the line width with round caps and joins, Annotate's pen look.
 *
 * @param widthPt line width in points.
 */
internal fun PDPageContentStream.roundPen(widthPt: Float) {
    setLineWidth(widthPt)
    setLineCapStyle(ROUND)
    setLineJoinStyle(ROUND)
}

/**
 * Strokes a freehand line exactly like Annotate's `drawInk`: points joined by quadratic curves through their
 * midpoints (written as the equivalent cubic curves, which PDF has), round caps and joins; one point is a dot.
 *
 * @param points the stroke in page space; at least one point.
 * @param widthPt line width in points.
 */
internal fun PDPageContentStream.strokeInk(points: List<PagePoint>, widthPt: Float) {
    if (points.size == 1) {
        val dot = points[0]
        val radius = widthPt / 2f
        addEllipse(PageRect(dot.x - radius, dot.y - radius, dot.x + radius, dot.y + radius))
        fill()
        return
    }
    roundPen(widthPt)
    moveTo(points[0].x, points[0].y)
    var current = points[0]
    for (i in 1 until points.size) {
        val previous = points[i - 1]
        val mid = PagePoint((previous.x + points[i].x) / 2f, (previous.y + points[i].y) / 2f)
        quadTo(current, previous, mid)
        current = mid
    }
    lineTo(points.last().x, points.last().y)
    stroke()
}

/**
 * Strokes one straight line.
 *
 * @param from start point.
 * @param to end point.
 */
internal fun PDPageContentStream.strokeLine(from: PagePoint, to: PagePoint) {
    moveTo(from.x, from.y)
    lineTo(to.x, to.y)
    stroke()
}

/**
 * Adds an ellipse filling [rect] to the current path (four cubic curves, the usual circle approximation).
 *
 * @param rect the ellipse's bounding box in page space.
 */
internal fun PDPageContentStream.addEllipse(rect: PageRect) {
    val cx = (rect.left + rect.right) / 2f
    val cy = (rect.top + rect.bottom) / 2f
    val rx = rect.width / 2f
    val ry = rect.height / 2f
    val kx = rx * KAPPA
    val ky = ry * KAPPA
    moveTo(cx + rx, cy)
    curveTo(cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry)
    curveTo(cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy)
    curveTo(cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry)
    curveTo(cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy)
    closePath()
}

/**
 * Adds a rounded rectangle to the current path, like Compose's `drawRoundRect`.
 *
 * Each corner is a quarter circle approximated by one cubic curve whose control points sit [KAPPA] × radius from
 * the curve's ends along the edges, i.e. `radius × (1 − KAPPA)` from the corner.
 *
 * @param rect the rectangle in page space.
 * @param radius corner radius in points; clamped to half the shorter side.
 */
internal fun PDPageContentStream.addRoundRect(rect: PageRect, radius: Float) {
    val r = min(radius, min(rect.width, rect.height) / 2f).coerceAtLeast(0f)
    val k = r * (1f - KAPPA)
    // PageRect is a data class: its components are left, top, right, bottom.
    val (left, top, right, bottom) = rect
    moveTo(left + r, top)
    lineTo(right - r, top)
    curveTo(right - k, top, right, top + k, right, top + r)
    lineTo(right, bottom - r)
    curveTo(right, bottom - k, right - k, bottom, right - r, bottom)
    lineTo(left + r, bottom)
    curveTo(left + k, bottom, left, bottom - k, left, bottom - r)
    lineTo(left, top + r)
    curveTo(left, top + k, left + k, top, left + r, top)
    closePath()
}

/**
 * Appends the cubic curve equal to the quadratic curve from [from] through control [control] to [to]: the cubic
 * control points lie two thirds of the way from each end towards the quadratic control point.
 */
private fun PDPageContentStream.quadTo(from: PagePoint, control: PagePoint, to: PagePoint) {
    curveTo(
        from.x + TWO_THIRDS * (control.x - from.x),
        from.y + TWO_THIRDS * (control.y - from.y),
        to.x + TWO_THIRDS * (control.x - to.x),
        to.y + TWO_THIRDS * (control.y - to.y),
        to.x,
        to.y
    )
}

/** One 8-bit colour channel of [argb] at [shift], as 0..1. */
private fun channel(argb: Int, shift: Int): Float = ((argb shr shift) and CHANNEL_MASK) / CHANNEL_MAX

/** Round line caps and joins (PDF value 1 for both `J` and `j`). */
private const val ROUND = 1

/** Control-point distance of a quarter circle drawn as one cubic curve, as a share of the radius. */
private const val KAPPA = 0.5522848f

private const val TWO_THIRDS = 2f / 3f
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val CHANNEL_MASK = 0xFF
private const val CHANNEL_MAX = 255f
