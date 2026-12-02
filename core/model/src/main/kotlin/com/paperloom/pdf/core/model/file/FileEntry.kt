/**
 * One PDF as the file layer lists it (`core:model`, P4.4, ADR-002).
 *
 * Returned by `FileRepository` (`core:domain`, implemented in `core:data`) for the Files screen
 * (P5.1), pickers (P7.3) and "Save as" results. Pure Kotlin: the URI is a string inside
 * [PdfDocumentRef].
 */
package com.paperloom.pdf.core.model.file

import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/**
 * A listed PDF.
 *
 * @property ref how to open it; pass this between screens, never bytes (CLAUDE.md).
 * @property displayName name shown to the user, including the `.pdf` extension. User data: never
 *   logged ([toString] hides it, ADR-007).
 * @property sizeBytes size in bytes, or [UNKNOWN] when the provider doesn't report it.
 * @property lastModifiedMillis last change (epoch milliseconds), or [UNKNOWN].
 * @property folder the containing folder relative to shared storage, e.g. `Download/` or
 *   `Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents/`, when known. Used for the
 *   Downloads / WhatsApp filter chips (P5.1). Null for files the system picker handed us.
 */
data class FileEntry(
    val ref: PdfDocumentRef,
    val displayName: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val folder: String?
) {
    /** Hides the name and folder so an entry in a log line reveals nothing (ADR-007). */
    override fun toString(): String = "FileEntry(<redacted>, size=$sizeBytes)"

    /** Shared values. */
    companion object {
        /** Marker for a size or date the provider didn't report. */
        const val UNKNOWN: Long = -1L
    }
}
