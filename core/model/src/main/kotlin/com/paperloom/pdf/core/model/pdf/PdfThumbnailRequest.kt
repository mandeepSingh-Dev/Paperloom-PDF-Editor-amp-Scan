/**
 * Image-loader model for a PDF's first-page thumbnail (`core:model`, P5.1).
 *
 * Features can't depend on `core:pdf` (ADR-005), so they hand this value to `PdfThumbnail` /
 * `FileRow` as the image model. The app registers a Coil fetcher for this type
 * (`PdfThumbnailFetcher` in `:app`) that renders the page with `PageRenderer`, using its memory and
 * disk thumbnail caches.
 */
package com.paperloom.pdf.core.model.pdf

/**
 * Request for page 1 of [document] rendered [widthPx] wide.
 *
 * @property document the PDF.
 * @property widthPx thumbnail width in pixels; the height follows the page's aspect ratio. One
 *   fixed width is shared by rows and grid cards so both hit the same cache entry.
 */
data class PdfThumbnailRequest(val document: PdfDocumentRef, val widthPx: Int = DEFAULT_WIDTH_PX) {

    /** Hides the document URI (ADR-007). */
    override fun toString(): String = "PdfThumbnailRequest(<redacted>, $widthPx px)"

    /** Defaults. */
    companion object {
        /** 240 px covers a grid card on an xxhdpi phone; rows (40 dp) downscale it. */
        const val DEFAULT_WIDTH_PX = 240
    }
}
