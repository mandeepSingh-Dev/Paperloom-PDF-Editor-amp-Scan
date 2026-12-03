/**
 * Writes some pages of an open document to a new PDF (`core:pdf`, session 8A; Split and Extract).
 *
 * Each output is a fresh `PDDocument` whose pages are shallow copies of the source pages
 * ([PageTreeRebuilder.copyOf]): content streams and resources are shared, not duplicated, so a
 * 300-page split stays fast and the outputs small. The source must stay open until every output
 * is saved. Same known limits as the page organizer's rebuild: form widgets are dropped from the
 * copies (their fields live in the source's form), bookmarks are not carried over.
 *
 * Blocking; call on IO inside `pdfCatching`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.pages.PageTreeRebuilder
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File

/** Page-subset output. */
internal object PageSubsetWriter {

    /**
     * Saves pages [indices] (0-based, in this order) of [source] to [output].
     *
     * @param scratchDir the run's temp folder, for PdfBox scratch files.
     * @return the number of pages written.
     */
    fun write(source: PDDocument, indices: List<Int>, output: File, scratchDir: File): Int {
        PDDocument(PdfMemory.heavy(scratchDir)).use { target ->
            // Keeps title/author etc.; the info dictionary is small and shared, not copied deeply.
            target.documentInformation = source.documentInformation
            indices.forEach { index ->
                val page = source.getPage(index)
                // Inherited MediaBox/Resources/Rotate must sit on the page before it leaves its tree.
                PageTreeRebuilder.materialize(page)
                target.addPage(PageTreeRebuilder.copyOf(page))
            }
            target.save(output)
        }
        return indices.size
    }
}
