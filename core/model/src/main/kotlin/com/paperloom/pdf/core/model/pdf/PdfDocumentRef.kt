/**
 * Reference to a PDF the app can open (`core:model`, P4.1).
 *
 * Screens, workers and repositories pass this instead of bytes or bitmaps (CLAUDE.md). It holds a
 * URI string so this pure-Kotlin module needs no Android types; `core:pdf` parses it.
 */
package com.paperloom.pdf.core.model.pdf

/**
 * A PDF identified by its URI.
 *
 * @property uri a `content://` URI (SAF / MediaStore) or a `file://` URI (app-private files,
 *   temp copies). Never logged: [toString] hides it (ADR-007).
 */
@JvmInline
value class PdfDocumentRef(val uri: String) {

    /** Hides the URI so a ref that slips into a log line or crash report reveals nothing. */
    override fun toString(): String = "PdfDocumentRef(<redacted>)"
}
