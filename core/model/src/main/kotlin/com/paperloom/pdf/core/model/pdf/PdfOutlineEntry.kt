/**
 * One entry in a PDF outline (core:model, P15.5).
 */
package com.paperloom.pdf.core.model.pdf

/**
 * A document-provided section in display order.
 * @property title text stored in the PDF, or blank if unnamed.
 * @property depth number of ancestors.
 * @property pageIndex zero-based local page destination, or null for headings without a local destination.
 */
data class PdfOutlineEntry(val title: String, val depth: Int, val pageIndex: Int?) {
    /** Omits the document-provided title. */
    override fun toString(): String = "PdfOutlineEntry(<redacted>, depth=$depth, pageIndex=$pageIndex)"
}
