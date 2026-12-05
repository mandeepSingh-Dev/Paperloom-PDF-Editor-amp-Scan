/**
 * Values of form fill (`core:model`, P12.3 form fill, canvas `FormFill`).
 *
 * `FormRepository` (core:domain) reads a PDF's AcroForm into a list of [FormField]s and writes
 * edited values back. The form fill screen draws each field's [FormWidget]s over its page images
 * (rectangles are fractions of the displayed page, after rotation and crop box, like search
 * highlights) and edits one value per field. Every value is a plain string, so the screen can keep
 * one `Map<id, value>`:
 * - [FormFieldKind.Text] / [FormFieldKind.Date]: the text;
 * - [FormFieldKind.CheckBox]: the box's "on" value when ticked, "" when not;
 * - [FormFieldKind.Radio]: the "on" value of the chosen option's widget, "" when none;
 * - [FormFieldKind.Dropdown]: the chosen [FormChoice.value] (the export value), "" when none.
 *
 * Pure Kotlin. Field values and labels are the user's (and the form's) content, so every
 * `toString` hides them (ADR-007).
 */
package com.paperloom.pdf.core.model.form

import com.paperloom.pdf.core.model.search.NormalizedRect

/** What kind of input a field takes. */
enum class FormFieldKind {
    /** A text box (one line or several). */
    Text,

    /** A text box that holds a date (a date format action in the file, or a name like "date"). */
    Date,

    /** A tick box. */
    CheckBox,

    /** A group of round options; one can be chosen. */
    Radio,

    /** A drop-down or list of options; one can be chosen. */
    Dropdown
}

/**
 * One option of a drop-down.
 *
 * @property value the export value written to the file.
 * @property label the text shown to the user (often the same as [value]).
 */
data class FormChoice(val value: String, val label: String) {
    /** Hides the option text (ADR-007). */
    override fun toString(): String = "FormChoice(<redacted>)"
}

/**
 * Where a field shows on a page. A field can have several widgets (a radio group has one per
 * option; a name can repeat on every page).
 *
 * @property pageIndex the page, 0-based.
 * @property bounds the widget's box as fractions of the displayed page (0,0 top-left).
 * @property onValue for tick boxes and radio options, the value this widget stands for when it is
 *   on; null for other kinds.
 */
data class FormWidget(val pageIndex: Int, val bounds: NormalizedRect, val onValue: String? = null) {
    /** Hides the option value (ADR-007). */
    override fun toString(): String = "FormWidget(page=$pageIndex)"
}

/**
 * One fillable field of the form.
 *
 * @property id the field's fully qualified name; unique in the file, used to write it back.
 * @property label what to call the field on screen: its tooltip (`/TU`) or, without one, its name.
 * @property kind the input it takes.
 * @property widgets where it shows; never empty.
 * @property value its value in the file when read (see the file header for each kind).
 * @property required the form marks it as required.
 * @property multiline a text box with several lines.
 * @property maxLength the most characters a text box takes, or 0 for no limit.
 * @property choices a drop-down's options, in file order.
 * @property dateFormat a date field's Acrobat format ("mm/dd/yyyy"), or null when the file has
 *   none (the screen then uses the device region's default, see [FormDateFormat]).
 */
data class FormField(
    val id: String,
    val label: String,
    val kind: FormFieldKind,
    val widgets: List<FormWidget>,
    val value: String = "",
    val required: Boolean = false,
    val multiline: Boolean = false,
    val maxLength: Int = 0,
    val choices: List<FormChoice> = emptyList(),
    val dateFormat: String? = null
) {
    /** The page of the first widget (where the field is scrolled to). */
    val firstPage: Int get() = widgets.firstOrNull()?.pageIndex ?: 0

    /** Kind and flags only: names, labels and values are private (ADR-007). */
    override fun toString(): String =
        "FormField($kind, widgets=${widgets.size}, required=$required, filled=${value.isNotEmpty()})"
}
