/**
 * CropBox mapping and vector-preserving page resize for the P16.4 PDF tools.
 */
package com.paperloom.pdf.core.pdf.tools.sizing

import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ResizeContent
import com.paperloom.pdf.core.model.tool.ResizeSpec
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle

/**
 * Sets [page]'s CropBox from upright [crop] fractions, accounting for rotation and box origin.
 */
internal fun applyPageCrop(page: PDPage, crop: CropRect) {
    if (crop.isFull) return
    val geometry = page.toGeometry()
    val bounds = geometry.toPdf(
        PageRect(
            left = crop.left * geometry.displayedWidth,
            top = crop.top * geometry.displayedHeight,
            right = crop.right * geometry.displayedWidth,
            bottom = crop.bottom * geometry.displayedHeight
        )
    )
    page.cropBox = PDRectangle(bounds.left, bounds.bottom, bounds.width, bounds.height)
}

/** Resizes [page] in [document] to [spec], retaining the old crop as a content clip. */
internal fun resizePage(document: PDDocument, page: PDPage, spec: ResizeSpec) {
    val geometry = page.toGeometry()
    val box = geometry.cropBox
    val sideways = geometry.rotation.isSideways
    val pointsPerMm = POINTS_PER_MM / page.userUnit
    val width = (if (sideways) spec.heightMm else spec.widthMm) * pointsPerMm
    val height = (if (sideways) spec.widthMm else spec.heightMm) * pointsPerMm
    val margin = spec.marginMm * pointsPerMm
    val xFit = (width - 2f * margin) / box.width
    val yFit = (height - 2f * margin) / box.height
    val fit = minOf(xFit, yFit)
    val (sx, sy) = when (spec.content) {
        ResizeContent.Fit -> fit to fit
        ResizeContent.Stretch -> xFit to yFit
        ResizeContent.Keep -> 1f to 1f
    }
    val transform = PageResizeTransform(
        sx = sx,
        sy = sy,
        dx = (width - box.width * sx) / 2f - box.left * sx,
        dy = (height - box.height * sy) / 2f - box.bottom * sy
    )
    if (page.hasContents()) {
        val interior = PDRectangle(margin, margin, width - 2f * margin, height - 2f * margin)
        val visible = PDRectangle(box.left, box.bottom, box.width, box.height)
        transformContent(document, page, interior, visible, transform)
    }
    page.annotations.forEach { transformAnnotation(it, transform) }
    val target = PDRectangle(width, height)
    page.mediaBox = target
    page.cropBox = target
    page.cosObject.removeItem(COSName.BLEED_BOX)
    page.cosObject.removeItem(COSName.TRIM_BOX)
    page.cosObject.removeItem(COSName.ART_BOX)
}

/** Wraps existing streams in a transform and clips first to the new margins, then to the old crop. */
private fun transformContent(
    document: PDDocument,
    page: PDPage,
    interior: PDRectangle,
    visible: PDRectangle,
    transform: PageResizeTransform
) {
    PDPageContentStream(document, page, PDPageContentStream.AppendMode.PREPEND, true).use { prefix ->
        prefix.saveGraphicsState()
        prefix.addRect(interior.lowerLeftX, interior.lowerLeftY, interior.width, interior.height)
        prefix.clip()
        prefix.transform(transform.matrix())
        prefix.addRect(visible.lowerLeftX, visible.lowerLeftY, visible.width, visible.height)
        prefix.clip()
    }
    PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true).use { suffix ->
        suffix.restoreGraphicsState()
    }
}

/** Converts millimetres to PDF points before accounting for the page's UserUnit. */
private const val POINTS_PER_MM = 72f / 25.4f
