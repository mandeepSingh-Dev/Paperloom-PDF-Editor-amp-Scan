/**
 * Contract for reading PDF structure (`core:domain`, P4.1, ADR-004).
 *
 * Implemented by `PdfBoxRepository` in `core:pdf` (PdfBox-Android, IO dispatcher); tests use
 * `FakePdfRepository` from `core:testing`. Operations are added per tool in later phases (merge,
 * split, encrypt, ...); P4.1 needs only [inspect].
 */
package com.paperloom.pdf.core.domain.pdf

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** PDF engine operations. Every function is main-safe and never throws (except cancellation). */
interface PdfRepository {

    /**
     * Opens [document], reads its summary and closes it again.
     *
     * @param document the file to open.
     * @param password user (or owner) password; null or empty to try without one.
     * @return the summary, or one of these errors:
     *   E01 `FileNotFound`, E02 `PermissionLost`, E04 `ReadFailed`, E10 `NotAPdf`,
     *   E20 `Corrupt` (damaged, empty file, or unreadable structure),
     *   E21 `PasswordRequired` (encrypted and no password given), E22 `WrongPassword`,
     *   E27 `EmptyDocument` (valid PDF without pages), E40 `OutOfMemory`.
     */
    suspend fun inspect(document: PdfDocumentRef, password: String? = null): AppResult<PdfDocumentInfo>
}
