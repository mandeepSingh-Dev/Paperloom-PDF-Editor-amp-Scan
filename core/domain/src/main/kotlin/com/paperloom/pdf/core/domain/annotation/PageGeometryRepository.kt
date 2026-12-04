/**
 * Contract for reading every page's crop box and `/Rotate` (`core:domain`, P11.3 drawing layer).
 *
 * The Annotate screen (`feature:annotate`) needs a [PageGeometry] per page so a finger on screen
 * maps to the right page point (P11.1 `CoordinateMapper`) and the writer (P11.5) can later turn
 * page points into PDF points. The platform `PdfRenderer` behind `ViewerRepository` can't read
 * crop boxes or rotation, so this is a separate PdfBox read in `core:pdf`
 * (`PdfBoxPageGeometryRepository`), run on IO. Pure Kotlin: only values cross this boundary.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Reads page geometry. Every function is main-safe and never throws (except cancellation). */
interface PageGeometryRepository {

    /**
     * Reads the crop box and rotation of every page of [document], in page order.
     *
     * A page with an empty or broken crop box falls back to its media box, and one with no usable
     * box at all to US Letter, so a single odd page never stops the screen from opening.
     *
     * @param document the PDF to read. Never logged (ADR-007).
     * @param password the user password of a protected file, or null. Never logged or kept.
     * @return one geometry per page, or E01 `FileNotFound`, E02 `PermissionLost`, E10 `NotAPdf`,
     *   E20 `Corrupt`, E21 `PasswordRequired`, E22 `WrongPassword`, E27 `EmptyDocument`,
     *   E03 `StorageFull`, E40 `OutOfMemory`.
     */
    suspend fun pageGeometries(document: PdfDocumentRef, password: String? = null): AppResult<List<PageGeometry>>
}
