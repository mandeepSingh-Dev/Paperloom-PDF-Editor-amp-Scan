/**
 * "Make every page A4" for Merge (`core:pdf`, session 8A, P8.1).
 *
 * Scales a page's content to fit A4 and centres it, without rasterising: the page's own content
 * is wrapped in `q <scale> 0 0 <scale> <dx> <dy> cm … Q` and its boxes become A4. The A4 box takes
 * the page's own orientation (a landscape page gets landscape A4), measured on the unrotated box,
 * so the page's `/Rotate` keeps working. Annotation rectangles are moved with the content, so
 * links and comments stay on what they point at.
 *
 * Blocking; call on IO inside `pdfCatching`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.util.Matrix
import kotlin.math.abs
import kotlin.math.min

/** Page scaling to A4. */
internal object A4Fitter {

    /** Pages already this close to A4 (in points) are left alone. */
    private const val TOLERANCE_PT = 1f

    /** Fits every page of [document] to A4. */
    fun fitAll(document: PDDocument) {
        document.pages.forEach { fit(document, it) }
    }

    /** Fits one [page] of [document] to A4. */
    private fun fit(document: PDDocument, page: PDPage) {
        // CropBox is the visible area; content outside it stays hidden after scaling too.
        val box = page.cropBox
        val landscape = box.width > box.height
        val target = if (landscape) PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width) else PDRectangle.A4
        if (abs(box.width - target.width) < TOLERANCE_PT && abs(box.height - target.height) < TOLERANCE_PT &&
            box.lowerLeftX == 0f && box.lowerLeftY == 0f
        ) {
            return
        }
        val scale = min(target.width / box.width, target.height / box.height)
        // Moves the box's lower-left corner to the origin, then centres the scaled box on A4.
        val dx = (target.width - box.width * scale) / 2f - box.lowerLeftX * scale
        val dy = (target.height - box.height * scale) / 2f - box.lowerLeftY * scale

        PDPageContentStream(document, page, PDPageContentStream.AppendMode.PREPEND, true).use { prefix ->
            prefix.saveGraphicsState()
            prefix.transform(Matrix(scale, 0f, 0f, scale, dx, dy))
        }
        PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true).use { suffix ->
            suffix.restoreGraphicsState()
        }
        page.annotations.forEach { annotation ->
            val rect = annotation.rectangle ?: return@forEach
            annotation.rectangle = PDRectangle(
                rect.lowerLeftX * scale + dx,
                rect.lowerLeftY * scale + dy,
                rect.width * scale,
                rect.height * scale
            )
        }
        page.mediaBox = target
        page.cropBox = target
        // Bleed/trim/art boxes would point at the old coordinates; A4 output doesn't need them.
        page.cosObject.removeItem(COSName.BLEED_BOX)
        page.cosObject.removeItem(COSName.TRIM_BOX)
        page.cosObject.removeItem(COSName.ART_BOX)
    }
}
