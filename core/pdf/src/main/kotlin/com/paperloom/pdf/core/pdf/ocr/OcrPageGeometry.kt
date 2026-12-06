/**
 * OCR page mapping (core:pdf, P15.1). Maps raster pixels to upright crop-box coordinates.
 */
package com.paperloom.pdf.core.pdf.ocr

import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle

private const val FULL_TURN = 360
private const val QUARTER_TURN = 90
private const val THREE_QUARTER_TURN = 270
private const val MAX_BITMAP_EDGE = 2_400f
private const val MAX_SCALE = 3f

/**
 * Raster geometry of the upright PDF page.
 *
 * @property box original crop box.
 * @property rotation normalized clockwise page rotation.
 * @property width displayed width in points.
 * @property height displayed height in points.
 */
internal data class OcrPageGeometry(val box: PDRectangle, val rotation: Int, val width: Float, val height: Float) {
    /** Raster scaling bounded by the display edge to keep only one manageable bitmap in memory. */
    val renderScale: Float get() = (MAX_BITMAP_EDGE / maxOf(width, height)).coerceAtMost(MAX_SCALE)
}

/** @return normalized visible coordinates for [page], including nonzero crop origins. */
internal fun ocrPageGeometry(page: PDPage): OcrPageGeometry {
    val box = page.cropBox
    val rotation = (page.rotation % FULL_TURN + FULL_TURN) % FULL_TURN
    val sideways = rotation == QUARTER_TURN || rotation == THREE_QUARTER_TURN
    val width = if (sideways) box.height else box.width
    val height = if (sideways) box.width else box.height
    return OcrPageGeometry(box, rotation, width, height)
}
