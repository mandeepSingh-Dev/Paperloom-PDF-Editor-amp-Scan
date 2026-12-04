/**
 * Page geometry of the create tools (`core:pdf`, `tools/create/`, Phase 10).
 *
 * Pure maths, no PdfBox objects, so the rules are easy to read in one place:
 * - **Fit image:** the page takes the picture's shape, its long side the length of A4's long side
 *   (842 pt), so pages print and zoom like normal documents whatever the photo's pixel count.
 *   Margins don't apply (the page *is* the picture).
 * - **A4 / Letter:** portrait, or landscape when the picture is wider than tall; the picture is
 *   scaled to fit inside the margins (never stretched) and centred.
 * Used by `ImagePdfProcessor` (pictures) and `BlankPdfProcessor` (page sizes only).
 */
package com.paperloom.pdf.core.pdf.tools.create

import com.paperloom.pdf.core.model.tool.PageMargin
import com.paperloom.pdf.core.model.tool.PdfPageSize
import kotlin.math.max
import kotlin.math.min

/** Where a picture goes on its page, in PDF points (origin bottom-left). */
internal data class PicturePlacement(
    val pageWidth: Float,
    val pageHeight: Float,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

/** Page size and picture placement rules. */
internal object PicturePageLayout {

    /** ISO A4 in points. */
    const val A4_WIDTH = 595.28f

    /** ISO A4 long side in points. */
    const val A4_HEIGHT = 841.89f

    /** US Letter in points. */
    const val LETTER_WIDTH = 612f

    /** US Letter long side in points. */
    const val LETTER_HEIGHT = 792f

    private const val SMALL_MARGIN = 18f
    private const val LARGE_MARGIN = 36f

    /**
     * Portrait page size (width, height) for [size]; Fit image has no fixed size, so callers that
     * need one (Blank PDF) get A4.
     */
    fun portraitSize(size: PdfPageSize): Pair<Float, Float> = when (size) {
        PdfPageSize.Letter -> LETTER_WIDTH to LETTER_HEIGHT
        PdfPageSize.A4, PdfPageSize.FitImage -> A4_WIDTH to A4_HEIGHT
    }

    /** White border in points. */
    fun marginPoints(margin: PageMargin): Float = when (margin) {
        PageMargin.None -> 0f
        PageMargin.Small -> SMALL_MARGIN
        PageMargin.Large -> LARGE_MARGIN
    }

    /**
     * Places a [pixelWidth] × [pixelHeight] picture.
     *
     * @return the page size and the picture's rectangle on it.
     */
    fun place(pixelWidth: Int, pixelHeight: Int, size: PdfPageSize, margin: PageMargin): PicturePlacement {
        val w = pixelWidth.coerceAtLeast(1).toFloat()
        val h = pixelHeight.coerceAtLeast(1).toFloat()
        if (size == PdfPageSize.FitImage) {
            // Long side = A4's long side; the short side follows the picture's shape.
            val scale = A4_HEIGHT / max(w, h)
            val pageW = w * scale
            val pageH = h * scale
            return PicturePlacement(pageW, pageH, 0f, 0f, pageW, pageH)
        }
        val (shortSide, longSide) = portraitSize(size)
        val landscape = w > h
        val pageW = if (landscape) longSide else shortSide
        val pageH = if (landscape) shortSide else longSide
        val border = marginPoints(margin)
        val boxW = pageW - 2 * border
        val boxH = pageH - 2 * border
        val scale = min(boxW / w, boxH / h)
        val drawW = w * scale
        val drawH = h * scale
        return PicturePlacement(
            pageWidth = pageW,
            pageHeight = pageH,
            x = (pageW - drawW) / 2,
            y = (pageH - drawH) / 2,
            width = drawW,
            height = drawH
        )
    }
}
