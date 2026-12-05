/**
 * Contract for reading and filling a PDF's form fields (`core:domain`, P12.3 form fill, canvas `FormFill`).
 *
 * The form fill screen (`feature:sign`) reads the fields once when it opens ([FormRepository.readFields]) and keeps
 * the user's values in memory; saving hands only the changed values to [FormRepository.fill], which writes them
 * (with fresh appearance streams, so every viewer shows them) into a copy of the PDF, optionally flattened. The save
 * flow then copies that file over the original or into Downloads. Implemented with PdfBox in `core:pdf`
 * (`PdfBoxFormRepository`), all file work on IO. Pure Kotlin: only values cross this boundary.
 */
package com.paperloom.pdf.core.domain.form

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File

/** Reads and fills AcroForm fields. Main-safe; never throws (except cancellation). */
interface FormRepository {

    /**
     * Reads the fillable fields of [document]: text, date, tick box, radio and drop-down fields that aren't read-only
     * and show on a page. Push buttons, signature fields, file pickers and multi-select lists are left out.
     *
     * @param password the document's password, or null. Never logged or kept.
     * @return the fields in the form's order (empty when the file has no form), or E23 `UnsupportedXfa` (a dynamic XFA
     *   form: the fields exist only as XFA, which Paperloom can't edit), E01 `FileNotFound`, E02 `PermissionLost`,
     *   E10 `NotAPdf`, E20 `Corrupt`, E21 / E22 password errors, E27 `EmptyDocument`, E03 `StorageFull`,
     *   E40 `OutOfMemory`.
     */
    suspend fun readFields(document: PdfDocumentRef, password: String?): AppResult<List<FormField>>

    /**
     * Writes [request]'s values into a copy of its document, saved to [output]. The original is never changed.
     *
     * A value that can't be written (a character the field's font can't show: v1 writes Latin text only, or an
     * option the field no longer has) is left out and counted in [FormFillResult.skipped] instead of failing the
     * save. A static XFA form (fields + an XFA copy) loses its XFA copy, so every app shows the values written here.
     * A protected file is protected again with the password the user typed (AES-256) and the same permissions.
     *
     * @param request what to write and how.
     * @param output where to write; overwritten if it exists.
     * @return the result, or E01, E02, E04 `ReadFailed`, E10, E20, E21 / E22, E25 `UnsupportedRestricted` (the file
     *   forbids filling in forms), E41 `ToolFailed` (the file has no form any more), E03, E40.
     */
    suspend fun fill(request: FormFillRequest, output: File): AppResult<FormFillResult>
}

/**
 * What to write.
 *
 * @property document the PDF the fields were read from. Never logged (ADR-007).
 * @property password its password, or null. Never logged or kept.
 * @property values the new value of each changed field, by `FormField.id`, in the form described in `FormField`
 *   ("" clears a field). Never logged.
 * @property flatten true to draw the fields into the page content (the form can no longer be edited, in any app);
 *   false keeps it fillable (the default).
 */
data class FormFillRequest(
    val document: PdfDocumentRef,
    val password: String?,
    val values: Map<String, String>,
    val flatten: Boolean = false
) {
    /** Counts only: the document, password and values are private (ADR-007). */
    override fun toString(): String =
        "FormFillRequest(${values.size} values, password=${password != null}, flatten=$flatten)"
}

/**
 * What was written.
 *
 * @property output the written file as a `file://` reference.
 * @property written how many fields got their new value.
 * @property skipped how many values couldn't be written (see [FormRepository.fill]).
 */
data class FormFillResult(val output: PdfDocumentRef, val written: Int, val skipped: Int)
