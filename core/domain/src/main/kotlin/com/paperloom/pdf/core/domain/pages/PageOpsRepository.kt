/**
 * Contract for writing a [PagePlan] to a new PDF (`core:domain`, P4.6).
 *
 * Implemented by `PdfBoxPageOpsRepository` in `core:pdf`. The original file is never modified:
 * the result goes to [output], normally inside the calling tool's temp job (P4.3); "Save as"
 * (P7.7) then copies it to its final place with `FileRepository.saveCopy`.
 */
package com.paperloom.pdf.core.domain.pages

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pages.PageOpsResult
import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File

/** Applies page plans. Main-safe; never throws (except cancellation). */
interface PageOpsRepository {

    /**
     * Builds the planned document in one pass and saves it to [output].
     *
     * Encrypted originals keep a password: the output is protected again with the password the
     * user typed (AES-256) and the same permissions.
     *
     * @param document the document the plan was made for.
     * @param password its password, if it has one.
     * @param plan the plan from `PagePlanner`.
     * @param output where to write; overwritten if it exists.
     * @return the result, or: E01/E02/E04 file errors, E10/E20 unreadable, E21/E22 password,
     *   E25 `UnsupportedRestricted` (the file forbids page assembly), E41 `ToolFailed` (the file
     *   changed since planning), E03 `StorageFull`, E40 `OutOfMemory`; for imported documents
     *   the same file/PDF errors.
     */
    suspend fun write(
        document: PdfDocumentRef,
        password: String?,
        plan: PagePlan,
        output: File
    ): AppResult<PageOpsResult>
}
