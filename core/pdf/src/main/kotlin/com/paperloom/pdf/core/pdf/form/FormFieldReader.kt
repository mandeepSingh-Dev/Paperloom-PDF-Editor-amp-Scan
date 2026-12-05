/**
 * Reads a PDF's AcroForm into `core:model` [FormField]s (`core:pdf`, P12.3 form fill).
 *
 * Used by `PdfBoxFormRepository.readFields` on a loaded document, on IO. For every terminal field of the field tree:
 * - **Kind:** tick box, radio group, single-choice drop-down / list, or text; a text field is a **date** when its
 *   format or keystroke JavaScript calls `AFDate_FormatEx("…")` (Acrobat's date fields; the format is kept) or its
 *   name says "date" / "dob" (most government forms have no scripts). Push buttons, signature fields, file pickers,
 *   multi-select lists and read-only fields are left out.
 * - **Widgets:** each visible widget's `/Rect` on its page, mapped with that page's crop box and `/Rotate`
 *   (`PDPage.toGeometry`, the same geometry Annotate uses) to fractions of the displayed page. A widget's page is
 *   found through the pages' `/Annots` (many files have no `/P` on their widgets), else its `/P`.
 * - **Tick box / radio "on" values:** per widget, the field's `/Opt` export value at the widget's index when the
 *   field has `/Opt`, else the widget's non-`Off` appearance state name. These are exactly the values PdfBox's
 *   `PDButton.setValue` accepts (see `getOnValues` / `updateByOption`), so `FormFieldWriter` can write them back.
 *   The current value is the "on" value of the widget whose `/AS` isn't `Off`.
 *
 * Never logs: field names, labels and values are the user's content (ADR-007).
 */
package com.paperloom.pdf.core.pdf.form

import com.paperloom.pdf.core.model.form.FormChoice
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.form.FormFieldKind
import com.paperloom.pdf.core.model.form.FormWidget
import com.paperloom.pdf.core.model.geometry.PdfRect
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionJavaScript
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDChoice
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTerminalField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField

/** AcroForm → form fill fields. Blocking; call on IO with the document open. */
internal object FormFieldReader {

    /** Acrobat's date format / keystroke scripts; group 1 is the format ("mm/dd/yyyy"). */
    private val DATE_SCRIPT = Regex("""AFDate_(?:Format|Keystroke)Ex\(\s*["']([^"']+)["']""")

    /** A field name that means a date: "date…", "…_date", "dob" (not "update"). */
    private val DATE_NAME = Regex("(^|[^a-z])(date|dob)", RegexOption.IGNORE_CASE)

    /**
     * The fillable fields of [form], in field-tree order.
     *
     * @param pdf the loaded document (for its pages).
     * @param form its AcroForm.
     * @throws java.io.IOException when a page's annotations can't be read (mapped by `pdfCatching`).
     */
    fun read(pdf: PDDocument, form: PDAcroForm): List<FormField> {
        val pages = PageLookup(pdf)
        return form.fieldTree.filterIsInstance<PDTerminalField>().mapNotNull { toField(it, pages) }
    }

    /** One field, or null when it isn't fillable or shows on no page. */
    private fun toField(field: PDTerminalField, pages: PageLookup): FormField? {
        val kind = if (field.isReadOnly) null else kindOf(field)
        val widgets = if (kind == null) emptyList() else widgetsOf(field, pages)
        if (kind == null || widgets.isEmpty()) return null
        val text = field as? PDTextField
        return FormField(
            id = field.fullyQualifiedName,
            label = labelOf(field),
            kind = kind,
            widgets = widgets,
            value = valueOf(field),
            required = field.isRequired,
            multiline = text?.isMultiline == true,
            maxLength = text?.maxLen?.coerceAtLeast(0) ?: 0,
            choices = (field as? PDChoice)?.let(::choicesOf).orEmpty(),
            dateFormat = if (kind == FormFieldKind.Date) dateScriptFormat(field) else null
        )
    }

    /** The field's kind, or null for kinds form fill doesn't edit. */
    private fun kindOf(field: PDTerminalField): FormFieldKind? = when (field) {
        is PDCheckBox -> FormFieldKind.CheckBox
        is PDRadioButton -> FormFieldKind.Radio
        is PDChoice -> if (field.isMultiSelect) null else FormFieldKind.Dropdown
        is PDTextField -> when {
            field.isFileSelect -> null
            isDate(field) -> FormFieldKind.Date
            else -> FormFieldKind.Text
        }
        else -> null
    }

    /** True when a text field holds a date (a date script, or a date-like name). */
    private fun isDate(field: PDTextField): Boolean = dateScriptFormat(field) != null ||
        DATE_NAME.containsMatchIn(field.partialName.orEmpty()) ||
        DATE_NAME.containsMatchIn(field.alternateFieldName.orEmpty())

    /** The format of the field's `AFDate_FormatEx` / `AFDate_KeystrokeEx` script, or null. */
    private fun dateScriptFormat(field: PDTerminalField): String? {
        val actions = field.actions ?: return null
        return listOfNotNull(actions.f, actions.k)
            .filterIsInstance<PDActionJavaScript>()
            .firstNotNullOfOrNull { DATE_SCRIPT.find(it.action.orEmpty())?.groupValues?.get(1) }
    }

    /** The tooltip (`/TU`), else the field's own name, else its full name. */
    private fun labelOf(field: PDTerminalField): String =
        field.alternateFieldName?.trim()?.takeIf { it.isNotEmpty() }
            ?: field.partialName?.trim()?.takeIf { it.isNotEmpty() }
            ?: field.fullyQualifiedName

    /** The visible widgets with their page, box and (tick box / radio) "on" value. */
    private fun widgetsOf(field: PDTerminalField, pages: PageLookup): List<FormWidget> {
        val button = field as? PDButton
        val exportValues = button?.exportValues.orEmpty()
        return field.widgets.withIndex().mapNotNull { (index, widget) ->
            val onValue = button?.let { exportValues.getOrNull(index) ?: appearanceOnValue(widget) }
            pages.locate(widget)?.let { (pageIndex, bounds) -> FormWidget(pageIndex, bounds, onValue) }
        }
    }

    /** The value as `FormField` describes it for each kind. */
    private fun valueOf(field: PDTerminalField): String = when (field) {
        is PDButton -> selectedOnValue(field)
        is PDChoice -> field.value.firstOrNull().orEmpty()
        else -> field.valueAsString.orEmpty()
    }

    /** The "on" value of the widget that is on (its `/AS` isn't `Off`), or "" when none is. */
    private fun selectedOnValue(field: PDButton): String {
        val widgets = field.widgets
        val index = widgets.indexOfFirst { widget -> widget.appearanceState?.let { it != COSName.Off } == true }
        return if (index < 0) "" else field.exportValues.getOrNull(index) ?: appearanceOnValue(widgets[index])
    }

    /** A drop-down's options: export value + display text. */
    private fun choicesOf(field: PDChoice): List<FormChoice> {
        val labels = field.optionsDisplayValues
        return field.optionsExportValues.mapIndexed { index, value ->
            FormChoice(value, labels.getOrNull(index) ?: value)
        }
    }
}

/**
 * The widget's non-`Off` normal appearance state ("Yes", "1", "Choice2"…), or "" when it has none.
 * Same rule as PdfBox's private `PDButton.getOnValueForWidget`.
 */
internal fun appearanceOnValue(widget: PDAnnotationWidget): String {
    val normal = widget.appearance?.normalAppearance
    val states = if (normal?.isSubDictionary == true) normal.subDictionary.keys else emptySet()
    return states.firstOrNull { it != COSName.Off }?.name.orEmpty()
}

/**
 * Finds each widget's page and maps its box to the displayed page.
 *
 * @param pdf the loaded document.
 */
private class PageLookup(private val pdf: PDDocument) {

    /** Every page's crop box and rotation, in page order. */
    private val geometries = pdf.pages.map { it.toGeometry() }

    /** Page index of every annotation listed in a page's `/Annots`. */
    private val pageOfAnnotation: Map<COSDictionary, Int> = HashMap<COSDictionary, Int>().apply {
        pdf.pages.forEachIndexed { index, page -> page.annotations.forEach { put(it.cosObject, index) } }
    }

    /**
     * The widget's page index and box, or null when it is hidden, has no box or is on no page.
     *
     * @param widget a field's widget.
     */
    fun locate(widget: PDAnnotationWidget): Pair<Int, NormalizedRect>? {
        val rect: PDRectangle? = widget.rectangle
        val index = pageIndexOf(widget)
        return if (rect == null || index == null || !isShown(widget, rect)) {
            null
        } else {
            val geometry = geometries[index]
            val box = PdfRect(rect.lowerLeftX, rect.lowerLeftY, rect.upperRightX, rect.upperRightY)
            index to geometry.toNormalized(geometry.toPage(box))
        }
    }

    /** From the pages' `/Annots`, else from the widget's `/P`; null when neither knows. */
    private fun pageIndexOf(widget: PDAnnotationWidget): Int? =
        pageOfAnnotation[widget.cosObject] ?: widget.page?.let { pdf.pages.indexOf(it) }?.takeIf { it >= 0 }

    /** Not hidden or invisible, and the box has an area. */
    private fun isShown(widget: PDAnnotationWidget, rect: PDRectangle): Boolean =
        !widget.isHidden && !widget.isInvisible && rect.width > 0f && rect.height > 0f
}
