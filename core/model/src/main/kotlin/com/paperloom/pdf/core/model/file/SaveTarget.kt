/**
 * Where a finished output file should be saved (`core:model`, P4.4).
 *
 * Tools write their output into a temp job folder first (P4.3); the "Save as" step (P7.7) then
 * hands the file and one of these targets to `FileRepository.saveCopy`.
 */
package com.paperloom.pdf.core.model.file

import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** A save destination. */
sealed interface SaveTarget {

    /**
     * The public Downloads folder, in a `Paperloom` sub-folder.
     *
     * @property displayName file name to use; `.pdf` is added if missing. Must not contain path
     *   separators (E06 `NameInvalid`).
     */
    data class Downloads(val displayName: String) : SaveTarget {
        /** Hides the name (ADR-007). */
        override fun toString(): String = "Downloads(<redacted>)"
    }

    /**
     * A document the user created with the system "Save to…" picker (`ACTION_CREATE_DOCUMENT`),
     * or an existing document to overwrite ("Replace original").
     *
     * @property ref the writable `content://` document.
     */
    data class Document(val ref: PdfDocumentRef) : SaveTarget
}
