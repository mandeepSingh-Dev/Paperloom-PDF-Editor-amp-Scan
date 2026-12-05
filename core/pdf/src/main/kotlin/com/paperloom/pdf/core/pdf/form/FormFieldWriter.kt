/**
 * Writes form fill's values into a loaded AcroForm (`core:pdf`, P12.3 form fill).
 *
 * Used by `PdfBoxFormRepository.fill`, on IO, before the document is saved:
 * - **Appearances:** PdfBox only builds a field's appearance stream in `setValue` while the form's `/NeedAppearances`
 *   is false (`PDTerminalField.applyChange`), so it is switched off while writing; every app (Chrome, the platform
 *   renderer, Acrobat) then shows the new values as written. When the file asked viewers to draw its fields itself,
 *   or a value couldn't be drawn, it is switched back on, so other apps still draw what PdfBox didn't.
 * - **Values:** text, dates and drop-downs go through `setValue`; tick boxes and radio groups through
 *   `PDButton.setValue` with the "on" value `FormFieldReader` read (or `Off` for "" ), which also updates every
 *   widget's `/AS`. A value PdfBox refuses (a character outside the field font's encoding: v1 writes Latin text
 *   only, BUILD_PLAN §9.6; an option the field doesn't have) is skipped and counted, never fatal.
 * - **Flatten:** draws every field's appearance into its page and removes the form (`PDAcroForm.flatten`); fields
 *   with no appearance yet get one first, one at a time, so one bad field can't stop the rest.
 *
 * Never logs: names and values are the user's content (ADR-007).
 */
package com.paperloom.pdf.core.pdf.form

import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTerminalField
import java.io.IOException

/**
 * What one write did.
 *
 * @property written fields that got their new value.
 * @property skipped values PdfBox refused.
 */
internal data class FormWriteCounts(val written: Int, val skipped: Int)

/** Values → AcroForm. Blocking; call on IO with the document open. */
internal object FormFieldWriter {

    /**
     * Writes [values] (by fully qualified field name) into [form].
     *
     * @return how many were written and skipped.
     */
    fun write(form: PDAcroForm, values: Map<String, String>): FormWriteCounts {
        val viewerDraws = form.getNeedAppearances()
        // Off while writing, so setValue builds the appearance streams (see the file header).
        form.setNeedAppearances(false)
        var written = 0
        for ((id, value) in values) {
            if (writeOne(form.getField(id), value)) written++
        }
        val skipped = values.size - written
        if (viewerDraws || skipped > 0) form.setNeedAppearances(true)
        return FormWriteCounts(written, skipped)
    }

    /**
     * Draws every field into its page and removes the form, so nothing can be edited any more.
     *
     * @throws IOException when a page's content can't be written (mapped by `pdfCatching`).
     */
    fun flatten(form: PDAcroForm) {
        val fields = form.fieldTree.toList()
        if (form.getNeedAppearances()) {
            // The file relied on viewers to draw some fields: build their appearances now, one by one.
            for (field in fields) refreshQuietly(form, field)
            form.setNeedAppearances(false)
        }
        form.flatten(fields, false)
    }

    /** Sets one field; false when it is missing, read-only or PdfBox refuses the value. */
    private fun writeOne(field: PDField?, value: String): Boolean = if (field !is PDTerminalField || field.isReadOnly) {
        false
    } else {
        try {
            if (field is PDButton) field.setValue(value.ifEmpty { COSName.Off.name }) else field.setValue(value)
            true
        } catch (_: IOException) {
            false
        } catch (_: IllegalArgumentException) {
            // Not encodable in the field's font, or not one of the field's options.
            false
        }
    }

    /** Builds one field's appearance; a field that can't be drawn keeps the one it has. */
    private fun refreshQuietly(form: PDAcroForm, field: PDField) {
        try {
            form.refreshAppearances(listOf(field))
        } catch (_: IOException) {
            // Keeps its old appearance (or none); the rest still flatten.
        } catch (_: IllegalArgumentException) {
            // Same: a character its font can't encode.
        }
    }
}
