/**
 * Contract for finding, opening and saving PDFs in shared storage (`core:domain`, P4.4, ADR-002).
 *
 * Implemented by `ContentFileRepository` in `core:data`, which picks one of two `FileSource`s at
 * call time: MediaStore with All files access (option A) or persisted system-picker grants
 * (option B). Callers never need to know which one is active, except to show the "Allow access"
 * prompt (P13.1), which reads [accessMode]. Pure Kotlin (`java.io.File` only).
 */
package com.paperloom.pdf.core.domain.file

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.file.FileAccessMode
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File

/** File-layer operations. Every function is main-safe and never throws (except cancellation). */
@Suppress("TooManyFunctions") // One cohesive contract; splitting it would scatter the file layer.
interface FileRepository {

    /** The strategy in force right now; cheap, re-checked on every call. */
    fun accessMode(): FileAccessMode

    /**
     * Lists every PDF the active strategy can see, newest first.
     *
     * @return the entries (possibly empty), or E02 `PermissionLost` / E04 `ReadFailed` when the
     *   listing itself fails. Individual unreadable entries are skipped, not reported.
     */
    suspend fun listPdfs(): AppResult<List<FileEntry>>

    /**
     * Reads name, size and date for one document.
     *
     * @return the entry, or E01 `FileNotFound` (moved/deleted) / E02 `PermissionLost` (grant revoked).
     */
    suspend fun describe(ref: PdfDocumentRef): AppResult<FileEntry>

    /**
     * Keeps read (and, when offered, write) access to a document the user picked with the
     * system picker across restarts. Call right after `ACTION_OPEN_DOCUMENT` returns. Never fails.
     *
     * @return true if access was kept; false for `file://` refs and for providers that don't offer
     *   persistable grants (e.g. a one-off `ACTION_VIEW` from another app). On false, copy the file
     *   with [copyToLocal] if it must outlive the current screen.
     */
    suspend fun keepAccess(ref: PdfDocumentRef): Boolean

    /**
     * Keeps access to a whole folder the user picked with `ACTION_OPEN_DOCUMENT_TREE`; its PDFs
     * then appear in [listPdfs] under the scoped strategy.
     *
     * @param treeUri the tree URI returned by the picker.
     * @return success, or E02 `PermissionLost` if the provider refuses.
     */
    suspend fun keepFolderAccess(treeUri: String): AppResult<Unit>

    /** Drops a persisted grant (e.g. "Remove from library"). Never fails. */
    suspend fun releaseAccess(ref: PdfDocumentRef)

    /**
     * Checks that [ref] can still be opened, so a screen can show the right error before doing
     * heavy work.
     *
     * @return success, E01 `FileNotFound` (moved or deleted) or E02 `PermissionLost` (grant
     *   revoked — the UI offers "Choose the file again").
     */
    suspend fun checkAccess(ref: PdfDocumentRef): AppResult<Unit>

    /**
     * Copies [ref] into [job]'s folder and returns a `file://` ref to the copy, for engines that
     * need a seekable local file (incoming `ACTION_SEND` streams, providers that only offer
     * pipes). Returns [ref] unchanged when it already is a local file.
     *
     * @return the local ref, or E01 / E02 / E03 `StorageFull` / E04 `ReadFailed`.
     */
    suspend fun copyToLocal(ref: PdfDocumentRef, job: TempJob): AppResult<PdfDocumentRef>

    /**
     * Copies a finished output (normally inside a temp job) to its final place.
     *
     * @param source the finished file; not deleted (the job owns it).
     * @param target where to save.
     * @return the saved document, or E03 `StorageFull`, E05 `WriteFailed`, E06 `NameInvalid`,
     *   E02 `PermissionLost` (target grant revoked).
     */
    suspend fun saveCopy(source: File, target: SaveTarget): AppResult<PdfDocumentRef>

    /**
     * A URI other apps can read through a share or "Open with" intent: a `FileProvider` URI for
     * app-private `file://` refs, the original URI for `content://` refs.
     *
     * @return the shareable URI string, or E08 `AccessDenied` if the file is outside the
     *   folders the app shares (temp jobs and app outputs).
     */
    suspend fun shareableUri(ref: PdfDocumentRef): AppResult<String>
}
