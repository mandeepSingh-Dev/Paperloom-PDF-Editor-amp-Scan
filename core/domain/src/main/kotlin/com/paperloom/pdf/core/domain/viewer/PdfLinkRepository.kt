/**
 * Reads link annotations for one page in Viewer (core:domain, P15.7).
 */
package com.paperloom.pdf.core.domain.viewer

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfLink

/** Provides PDF links without executing their actions. */
interface PdfLinkRepository {
    /**
     * @return links on [pageIndex] of [document], or a catalogued read or password error.
     * @param password optional password used to open the document.
     */
    suspend fun links(document: PdfDocumentRef, pageIndex: Int, password: String?): AppResult<List<PdfLink>>
}
