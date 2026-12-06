/**
 * OCR preflight contract (core:domain, P15.1). The configure screen receives only page counts.
 */
package com.paperloom.pdf.core.domain.ocr

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/**
 * Text availability across the selected document.
 *
 * @property pageCount total number of pages.
 * @property imageOnlyCount pages without an existing text layer.
 */
data class OcrInspection(val pageCount: Int, val imageOnlyCount: Int)

/** Inspects existing PDF text without recognizing or retaining any document content. */
interface OcrInspectionRepository {
    /** @return page counts for [ref], or the catalogue error encountered opening or inspecting it. */
    suspend fun inspect(ref: PdfDocumentRef): AppResult<OcrInspection>
}
