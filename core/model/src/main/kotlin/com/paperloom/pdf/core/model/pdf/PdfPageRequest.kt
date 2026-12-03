/**
 * Image-loader model for one full PDF page in the viewer (`core:model`, P6.1).
 *
 * Features can't depend on `core:pdf` (ADR-005), so the viewer hands this value to the kit's
 * `PdfPageImage` (core:ui) as the image model. The app registers a Coil fetcher for this type
 * (`PdfPageFetcher` in `:app`) that renders the page through the shared render session the viewer
 * holds open (`RenderSessionCache` in `core:pdf`). Only this small value crosses layers, never a
 * bitmap (CLAUDE.md).
 */
package com.paperloom.pdf.core.model.pdf

/**
 * Request for page [pageIndex] of [document], rendered [widthPx] wide.
 *
 * @property document the PDF.
 * @property pageIndex zero-based page.
 * @property widthPx bitmap width in pixels; the height follows the page's aspect ratio. The viewer
 *   uses the list width (and twice that while zoomed in), so equal requests hit the same cache entry.
 */
data class PdfPageRequest(val document: PdfDocumentRef, val pageIndex: Int, val widthPx: Int) {

    /** Hides the document URI (ADR-007). */
    override fun toString(): String = "PdfPageRequest(<redacted>, page=$pageIndex, $widthPx px)"
}
