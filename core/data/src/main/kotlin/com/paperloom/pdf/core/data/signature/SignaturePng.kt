/**
 * Paints a signature into a transparent PNG (`core:data`, P12.1 signature pad).
 *
 * Used by [FileSignatureRepository] on the IO dispatcher. The image is cropped to the ink (plus a
 * small margin, so round pen ends aren't cut) and keeps the pad's pixel scale, so it is as sharp
 * as the finger drew it; only very large drawings are scaled down to [MAX_SIDE_PX]. Each segment is
 * a line at the mean pen width of its two points with round caps, the same look the pad shows.
 */
package com.paperloom.pdf.core.data.signature

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import com.paperloom.pdf.core.model.signature.SignatureBounds
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.SignatureStroke
import java.io.File
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Writes signature PNGs. Stateless. */
internal object SignaturePng {

    /** Longest side of a stored signature image, in pixels (keeps memory and file size small). */
    private const val MAX_SIDE_PX = 2048f

    /** Text rasterization size before fitting to the PNG. */
    private const val TYPE_SIZE_PX = 128f

    /** Transparent border around the ink, in pad pixels. */
    private const val MARGIN_PX = 8f

    /** PNG ignores the quality value; 100 states "lossless" for readers of the call. */
    private const val PNG_QUALITY = 100

    /**
     * Paints [drawing] into [target] as a PNG with a transparent background.
     *
     * @throws IllegalStateException if [drawing] is empty (mapped to E05 by the caller).
     * @throws IOException if the file can't be written or the PNG can't be encoded.
     */
    fun write(drawing: SignatureDrawing, target: File) {
        val paint = signaturePaint(drawing)
        val typed = drawing.typed
        val bounds = if (typed != null) {
            val ink = Rect()
            paint.getTextBounds(typed.text, 0, typed.text.length, ink)
            check(!ink.isEmpty) { "empty typed signature" }
            SignatureBounds(ink.left.toFloat(), ink.top.toFloat(), ink.right.toFloat(), ink.bottom.toFloat())
        } else {
            checkNotNull(drawing.bounds()) { "empty signature" }
        }
        val contentWidth = bounds.width + 2f * MARGIN_PX
        val contentHeight = bounds.height + 2f * MARGIN_PX
        val scale = min(1f, MAX_SIDE_PX / max(contentWidth, contentHeight))
        val bitmap = Bitmap.createBitmap(
            ceil(contentWidth * scale).toInt().coerceAtLeast(1),
            ceil(contentHeight * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        try {
            // A new ARGB bitmap is fully transparent; only the ink is painted.
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            canvas.translate(MARGIN_PX - bounds.left, MARGIN_PX - bounds.top)
            if (typed != null) {
                canvas.drawText(typed.text, 0f, 0f, paint)
            } else {
                drawing.strokes.forEach { drawStroke(canvas, it, paint) }
            }
            target.outputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)) {
                    throw IOException("PNG encode failed")
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    /** Sets the ink and the font face for [drawing]. */
    private fun signaturePaint(drawing: SignatureDrawing): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = drawing.colorArgb
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        drawing.typed?.style?.let { style ->
            val weight = if (style.bold) Typeface.BOLD else Typeface.NORMAL
            val slant = if (style.italic) Typeface.ITALIC else Typeface.NORMAL
            typeface = Typeface.create(style.family, weight or slant)
            textSize = TYPE_SIZE_PX
        }
    }

    /** One stroke: a dot for a tap, else segment by segment with each segment's own width. */
    private fun drawStroke(canvas: Canvas, stroke: SignatureStroke, paint: Paint) {
        val points = stroke.points
        if (points.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(points[0].x, points[0].y, points[0].width / 2f, paint)
        } else {
            paint.style = Paint.Style.STROKE
            for (i in 1 until points.size) {
                val from = points[i - 1]
                val to = points[i]
                paint.strokeWidth = (from.width + to.width) / 2f
                canvas.drawLine(from.x, from.y, to.x, to.y, paint)
            }
        }
    }
}
