/**
 * Contract for the file reads Annotate's P11.4 objects need (`core:domain`, P11.4 text markup &
 * objects).
 *
 * - [glyphBoxes]: where the characters of one page are, so highlight / underline / strikethrough
 *   snap to text lines (`TextMarkupSnapper`). Read with PdfBox text extraction in `core:pdf`
 *   (`PdfBoxAnnotationContentRepository`, sharing the viewer search's extractor).
 * - [pictureSize]: a picture's shape, so a placed image is not stretched.
 *
 * Both run on IO inside the implementation; only values cross this boundary. Pure Kotlin.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.annotation.PictureSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.NormalizedRect

/** Reads page text positions and picture sizes. Main-safe; never throws (except cancellation). */
interface AnnotationContentRepository {

    /**
     * The box of every visible character on page [pageIndex] of [document], in reading order.
     *
     * Boxes are fractions of the displayed page (crop box turned by `/Rotate`, top-left origin),
     * the same space as `PageGeometry.fromNormalized`. Separators (spaces) have no box and are left
     * out. A scanned page without a text layer gives an empty list, not a failure.
     *
     * @param document the PDF. Never logged (ADR-007).
     * @param password the user password of a protected file, or null. Never logged or kept.
     * @param pageIndex zero-based page.
     * @return the boxes, or E01 `FileNotFound`, E02 `PermissionLost`, E20 `Corrupt`, E21 / E22
     *   password errors, E03 `StorageFull`, E40 `OutOfMemory`.
     */
    suspend fun glyphBoxes(document: PdfDocumentRef, password: String?, pageIndex: Int): AppResult<List<NormalizedRect>>

    /**
     * The size of the picture at [uri] as shown (EXIF rotation applied), reading only its header.
     *
     * @param uri the picture's content URI (from the system photo picker). Never logged.
     * @return the size, or E01 `FileNotFound`, E02 `PermissionLost`, E04 `ReadFailed` (not a picture
     *   Android can read), E40 `OutOfMemory`.
     */
    suspend fun pictureSize(uri: String): AppResult<PictureSize>
}
