/**
 * Contract for writing Annotate's in-memory annotations into a PDF (`core:domain`, P11.5 annotation writer).
 *
 * The Annotate screen keeps its annotations in memory (`AnnotationEditor`, P11.2) in page space. Saving (the P11.6
 * save flow) hands them to [AnnotationWriterRepository.write], implemented with PdfBox in `core:pdf`
 * (`PdfBoxAnnotationWriterRepository`): every annotation becomes a real PDF annotation **with its own appearance
 * stream**, so Chrome, Adobe and the platform renderer all show it the way Annotate drew it. The original file is
 * never changed: the result goes to an output file (normally in a temp job), and the save flow copies it where the
 * user chose. Pure Kotlin: only values cross this boundary.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File

/** Writes annotations into a copy of a PDF. Main-safe; never throws (except cancellation). */
interface AnnotationWriterRepository {

    /**
     * Writes [request]'s annotations into a copy of its document, saved to [output].
     *
     * Existing annotations of the file are kept. Pictures are embedded (their bytes are read from their URIs now, so
     * the saved file never depends on the photo picker again); a picture that can no longer be read is left out and
     * counted in [AnnotationWriteResult.skippedPictures] instead of failing the whole save. Text that needs more than
     * Helvetica's Latin set is written with an embedded TrueType font subset. A protected file is protected again with
     * the password the user typed (AES-256) and the same permissions.
     *
     * @param request what to write and how.
     * @param output where to write; overwritten if it exists.
     * @return the result, or E01 `FileNotFound`, E02 `PermissionLost`, E04 `ReadFailed`, E10 `NotAPdf`, E20 `Corrupt`,
     *   E21 / E22 password errors, E25 `UnsupportedRestricted` (the file forbids changing annotations), E41
     *   `ToolFailed` (an annotation's page is no longer in the file), E03 `StorageFull`, E40 `OutOfMemory`.
     */
    suspend fun write(request: AnnotationWriteRequest, output: File): AppResult<AnnotationWriteResult>
}

/**
 * What to write.
 *
 * @property document the PDF the annotations were made on. Never logged (ADR-007).
 * @property password its user password, or null. Never logged or kept.
 * @property annotations the annotations in drawing order (bottom first), page space as stored (`AnnotationDocument`).
 * @property stampLabels each stamp's printed label (from `strings.xml` in the UI, so stamps are written in the
 *   user's language); a missing label is written as the kind's English name.
 * @property flatten true to draw the annotations into the page content (they can no longer be edited or removed in
 *   other apps); false to write them as annotations (the default).
 * @property sessionTag the Annotate session's tag (P11.6), or null. Each annotation is named
 *   `paperloom-<tag>-<id>`, and annotations of the file already named `paperloom-<tag>-…` (written by an earlier save
 *   of the same session) are removed first, so saving the same session again replaces them instead of doubling them.
 */
data class AnnotationWriteRequest(
    val document: PdfDocumentRef,
    val password: String?,
    val annotations: List<Annotation>,
    val stampLabels: Map<StampKind, String>,
    val flatten: Boolean = false,
    val sessionTag: String? = null
) {
    /** Counts only: the document reference, password and annotation text are private (ADR-007). */
    override fun toString(): String =
        "AnnotationWriteRequest(${annotations.size} annotations, password=${password != null}, flatten=$flatten)"
}

/**
 * What was written.
 *
 * @property output the written file as a `file://` reference.
 * @property written how many annotations were written (or flattened).
 * @property skippedPictures pictures left out because their URI could no longer be read (the save flow may warn).
 */
data class AnnotationWriteResult(
    val output: PdfDocumentRef,
    val written: Int,
    val skippedPictures: Int
)
