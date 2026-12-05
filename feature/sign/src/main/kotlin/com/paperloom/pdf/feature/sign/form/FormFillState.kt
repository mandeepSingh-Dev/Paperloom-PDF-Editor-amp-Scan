/**
 * The form fill screen's state (`feature:sign`, P12.3 form fill, canvas `FormFill`).
 *
 * One immutable [FormFillUiState]: the document's pages (rendered sizes from `ViewerRepository.open`), the fields
 * read by `FormRepository.readFields` (each with the value it had in the file), and the user's edits in
 * [FormFillUiState.values] (only edited fields; the rest keep their file value). Field boxes are fractions of the
 * displayed page, so the layer over each page image needs no geometry. The save sheet reuses Fill & Sign's `SignSaveSheet` (same canvas
 * `SaveOptions`). Every `toString` hides URIs and values (ADR-007).
 */
package com.paperloom.pdf.feature.sign.form

import com.paperloom.pdf.core.model.form.FormDateFormat
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.sign.SignSaveSheet

/** What floats over the form (at most one at a time). */
enum class FormOverlay {
    /** Nothing. */
    None,

    /** The focused drop-down's options sheet. */
    Choices,

    /** The date picker for the focused date field. */
    DatePicker,

    /** "Clear all fields?" */
    ClearConfirm,

    /** "Discard your entries?" (back with unsaved values). */
    DiscardConfirm
}

/**
 * Everything the form fill screen shows.
 *
 * @property document the PDF being filled. Never logged.
 * @property pages each page's rendered size once open (for the image's shape and the field text size).
 * @property isLoading true until the pages and fields are read (or failed).
 * @property error why the form couldn't be opened (E23 for an XFA form), or null.
 * @property fields the fillable fields, in the form's order (previous / next follows it).
 * @property values the user's value of each edited field, by `FormField.id`.
 * @property focusedId the field the bar edits (ringed on the page), or null.
 * @property scrollRequest bumped when the list should scroll the focused field into view (previous / next, the
 *   required-field check), not when the user tapped the field.
 * @property requiredWarned the required-field warning was shown once; Done then saves anyway.
 * @property overlay the sheet or dialog on top, if any.
 * @property saveSheet the open save options sheet, or null.
 * @property isWriting true while the filled PDF is written.
 * @property defaultDateFormat the date format for fields whose file names none (from the device region).
 */
data class FormFillUiState(
    val document: PdfDocumentRef,
    val pages: List<PageSize> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val fields: List<FormField> = emptyList(),
    val values: Map<String, String> = emptyMap(),
    val focusedId: String? = null,
    val scrollRequest: Int = 0,
    val requiredWarned: Boolean = false,
    val overlay: FormOverlay = FormOverlay.None,
    val saveSheet: SignSaveSheet? = null,
    val isWriting: Boolean = false,
    val defaultDateFormat: String = FormDateFormat.DEFAULT
) {
    /** The focused field, or null. */
    val focused: FormField? get() = fields.firstOrNull { it.id == focusedId }

    /** The focused field's position in [fields], or -1. */
    val focusedIndex: Int get() = fields.indexOfFirst { it.id == focusedId }

    /** Required fields that are still empty, in form order. */
    val missingRequired: List<FormField> get() = fields.filter { it.required && valueOf(it).isBlank() }

    /** How many fields the form marks as required. */
    val requiredCount: Int get() = fields.count { it.required }

    /** The new value of every field whose value differs from the file's, by id (what saving writes). */
    val changes: Map<String, String>
        get() = fields.filter { valueOf(it) != it.value }.associate { it.id to valueOf(it) }

    /** True when leaving would lose values. */
    val hasUnsaved: Boolean get() = fields.any { valueOf(it) != it.value }

    /** The field's current value: the user's, else the file's. */
    fun valueOf(field: FormField): String = values[field.id] ?: field.value

    /** The Acrobat date format for [field]: its own, else the region default. */
    fun dateFormatOf(field: FormField): String = field.dateFormat ?: defaultDateFormat

    /** The page image request for page [index] at [widthPx] pixels (kit `PdfPageImage`). */
    fun pageImage(index: Int, widthPx: Int): PdfPageRequest = PdfPageRequest(document, index, widthPx)

    /** Counts only (ADR-007). */
    override fun toString(): String =
        "FormFillUiState(pages=${pages.size}, fields=${fields.size}, edited=${values.size}, error=${error?.code})"
}
