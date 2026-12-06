/**
 * What the PDF engine reports about a document after opening it (`core:model`, P4.1).
 *
 * Returned by `PdfRepository.inspect`. Tools use it to decide whether they can run (e.g. E25 when
 * editing is not allowed, E23 for XFA) before doing any heavy work.
 */
package com.paperloom.pdf.core.model.pdf

/**
 * Summary of an opened PDF.
 *
 * @property pageCount number of pages; always at least 1 (0-page files are reported as errors).
 * @property isEncrypted true if the file has any encryption, including "owner password only"
 *   files that open without a password but restrict editing.
 * @property needsPassword true if a user password had to be supplied to open it. Computed as
 *   "encrypted and opened with a non-empty password", so it is also true when the caller passed a
 *   password the file didn't strictly need.
 * @property permissions what the document allows with the access level it was opened with.
 * @property hasXfa true if the form carries XFA data (unsupported for editing, E23).
 * @property version header/catalog PDF version when known.
 * @property firstPageSize first displayed page dimensions, when known.
 * @property hasForm true when the document has interactive form fields.
 * @property isSigned true if the file contains digital signature fields (editing breaks them, E24).
 */
data class PdfDocumentInfo(
    val pageCount: Int,
    val isEncrypted: Boolean,
    val needsPassword: Boolean,
    val permissions: PdfPermissions,
    val hasXfa: Boolean,
    val isSigned: Boolean,
    val version: Float? = null,
    val firstPageSize: PageSize? = null,
    val hasForm: Boolean = false
)

/**
 * Permission flags of a PDF (ISO 32000 §7.6.4.2), as granted to the access level used to open it.
 * Opening with the owner password grants everything.
 *
 * @property canPrint printing allowed.
 * @property canModify changing page content allowed (tools that rewrite pages; E25 otherwise).
 * @property canExtractContent copying text and images allowed.
 * @property canAssemble inserting, deleting and rotating pages allowed.
 * @property canFillForms filling form fields allowed.
 * @property canModifyAnnotations adding or changing annotations allowed.
 */
data class PdfPermissions(
    val canPrint: Boolean,
    val canModify: Boolean,
    val canExtractContent: Boolean,
    val canAssemble: Boolean,
    val canFillForms: Boolean,
    val canModifyAnnotations: Boolean
) {
    /** Shared instances. */
    companion object {
        /** Every permission granted: unencrypted files, or files opened with the owner password. */
        val All = PdfPermissions(
            canPrint = true,
            canModify = true,
            canExtractContent = true,
            canAssemble = true,
            canFillForms = true,
            canModifyAnnotations = true
        )
    }
}
