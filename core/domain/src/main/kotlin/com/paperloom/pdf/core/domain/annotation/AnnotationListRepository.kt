/**
 * Reads existing PDF annotations for the editor list (core:domain, P16.1).
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.annotation.EmbeddedAnnotation
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Read-only access to annotations already embedded in a document. */
interface AnnotationListRepository {
    /**
     * Reads [document] with optional [password], omitting [sessionTag]'s already saved edits.
     * @return entries in page order, or a catalogue PDF read error.
     */
    suspend fun list(
        document: PdfDocumentRef,
        password: String?,
        sessionTag: String
    ): AppResult<List<EmbeddedAnnotation>>
}
