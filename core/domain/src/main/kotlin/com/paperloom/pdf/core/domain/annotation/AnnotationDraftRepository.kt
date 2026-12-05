/**
 * Contract for Annotate's auto-saved draft (`core:domain`, P11.6 save flow).
 *
 * Annotate saves its unsaved annotations every 10 s; after a crash or a killed app the next visit
 * to the same PDF offers to restore them. Implemented in `core:data` (app-private storage, on IO).
 * One draft per document. Pictures placed from the photo picker are copied next to the draft,
 * because the picker's permission does not survive the process.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.annotation.AnnotationDraft
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Stores, reads and removes the auto-saved Annotate draft of a document. */
interface AnnotationDraftRepository {

    /**
     * Replaces [document]'s draft with [draft]. Pictures not yet copied are copied first and the
     * stored draft points at the copies (a picture that can't be read keeps its URI).
     *
     * @return Success, or E03 `StorageFull` / E05 `WriteFailed`.
     */
    suspend fun save(document: PdfDocumentRef, draft: AnnotationDraft): AppResult<Unit>

    /**
     * Reads [document]'s draft. Also deletes drafts of any document older than a week.
     *
     * @return the draft, or null when there is none (or it was damaged), or E04 `ReadFailed`.
     */
    suspend fun load(document: PdfDocumentRef): AppResult<AnnotationDraft?>

    /**
     * Forgets [document]'s draft after a successful save, but keeps the picture copies: the
     * annotations on screen may still point at them.
     *
     * @return Success, or E05 `WriteFailed`.
     */
    suspend fun clear(document: PdfDocumentRef): AppResult<Unit>

    /**
     * Deletes [document]'s draft and its picture copies (leaving Annotate).
     *
     * @return Success, or E05 `WriteFailed`.
     */
    suspend fun delete(document: PdfDocumentRef): AppResult<Unit>
}
