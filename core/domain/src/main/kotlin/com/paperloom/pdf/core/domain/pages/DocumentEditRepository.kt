/**
 * Main-safe read operations for PDF Metadata and Bookmarks configuration.
 */
package com.paperloom.pdf.core.domain.pages

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.DocumentDetailsDraft
import com.paperloom.pdf.core.model.tool.OutlineDraftRow

/** Loads editable PDF structures without modifying the source. */
interface DocumentEditRepository {
    /** Reads document-level metadata from [ref], or returns a catalogue error. */
    suspend fun details(ref: PdfDocumentRef): AppResult<DocumentDetailsDraft>

    /** Reads the embedded outline in [ref] or returns a catalogue error. */
    suspend fun bookmarks(ref: PdfDocumentRef): AppResult<List<OutlineDraftRow>>
}
