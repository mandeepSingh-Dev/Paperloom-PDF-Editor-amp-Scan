/**
 * Pure reducers of the form fill screen (`feature:sign`, P12.3 form fill).
 *
 * `FormFillViewModel` applies every [FormEditEvent] with [reduce]: no I/O, no Android, so each edit is one
 * `setState`. Values follow `FormField`'s per-kind rules (core:model): a tick box holds its "on" value or "", a
 * radio group the chosen widget's "on" value, a drop-down the chosen export value, text and dates their text
 * (cut to the field's maximum length). Dates are written in the field's Acrobat format with Latin digits
 * (`FormDateFormat`, BUILD_PLAN §9.6).
 */
package com.paperloom.pdf.feature.sign.form

import com.paperloom.pdf.core.model.form.FormDateFormat
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.form.FormFieldKind
import java.util.concurrent.TimeUnit

/**
 * The state after one edit event.
 *
 * @param event the event.
 * @return the new state.
 */
internal fun FormFillUiState.reduce(event: FormEditEvent): FormFillUiState = when (event) {
    is FormEditEvent.FieldTapped -> tapField(event.id, event.onValue)
    is FormEditEvent.TextChanged -> editFocused(event.text)
    is FormEditEvent.CheckedChanged -> focused?.let { field ->
        withValue(field, if (event.checked) onValueOf(field) else "")
    } ?: this
    FormEditEvent.Previous -> step(-1)
    FormEditEvent.Next -> step(1)
    FormEditEvent.OpenChoices -> copy(overlay = FormOverlay.Choices)
    is FormEditEvent.ChoiceSelected -> editFocused(event.value).copy(overlay = FormOverlay.None)
    FormEditEvent.OpenDatePicker -> copy(overlay = FormOverlay.DatePicker)
    is FormEditEvent.DateSelected -> pickDate(event.utcMillis)
    FormEditEvent.OverlayDismissed -> copy(overlay = FormOverlay.None)
    FormEditEvent.ClearRequested -> copy(overlay = FormOverlay.ClearConfirm)
    FormEditEvent.ClearConfirmed -> copy(values = fields.associate { it.id to "" }, overlay = FormOverlay.None)
}

/**
 * Focuses the first empty required field and scrolls to it (the required-field check on Done).
 *
 * @return the new state; unchanged when nothing required is empty.
 */
internal fun FormFillUiState.focusFirstMissing(): FormFillUiState =
    missingRequired.firstOrNull()?.let { copy(focusedId = it.id, scrollRequest = scrollRequest + 1) } ?: this

/**
 * The state after a save: the saved values become the file's values, so nothing is unsaved any more.
 *
 * @return the new state.
 */
internal fun FormFillUiState.markSaved(): FormFillUiState =
    copy(fields = fields.map { it.copy(value = valueOf(it)) }, values = emptyMap())

/** A tap on a field's box (see [FormEditEvent.FieldTapped]). */
private fun FormFillUiState.tapField(id: String, onValue: String?): FormFillUiState {
    val field = fields.firstOrNull { it.id == id } ?: return this
    val focusedState = copy(focusedId = id, overlay = FormOverlay.None)
    return when (field.kind) {
        FormFieldKind.CheckBox -> {
            val ticked = valueOf(field).isNotEmpty()
            focusedState.withValue(field, if (ticked) "" else onValue ?: onValueOf(field))
        }
        FormFieldKind.Radio -> focusedState.withValue(field, onValue.orEmpty())
        FormFieldKind.Dropdown -> focusedState.copy(overlay = FormOverlay.Choices)
        FormFieldKind.Text, FormFieldKind.Date -> focusedState
    }
}

/** Sets the focused field's value (text cut to its maximum length). */
private fun FormFillUiState.editFocused(value: String): FormFillUiState = focused?.let { field ->
    withValue(field, if (field.maxLength > 0) value.take(field.maxLength) else value)
} ?: this

/** Writes the picked day into the focused date field in its format. */
private fun FormFillUiState.pickDate(utcMillis: Long): FormFillUiState {
    val field = focused ?: return copy(overlay = FormOverlay.None)
    // The picker returns 00:00 UTC of the day, so whole days since the epoch are exact.
    val epochDay = TimeUnit.MILLISECONDS.toDays(utcMillis)
    return editFocused(FormDateFormat.format(epochDay, dateFormatOf(field))).copy(overlay = FormOverlay.None)
}

/** Moves the focus [delta] fields along the form order (wrapping), and scrolls to it. */
private fun FormFillUiState.step(delta: Int): FormFillUiState {
    if (fields.isEmpty()) return this
    val current = focusedIndex
    val next = when {
        current >= 0 -> (current + delta).mod(fields.size)
        delta > 0 -> 0
        else -> fields.lastIndex
    }
    return copy(focusedId = fields[next].id, scrollRequest = scrollRequest + 1, overlay = FormOverlay.None)
}

/** Stores [value] for [field]. */
private fun FormFillUiState.withValue(field: FormField, value: String): FormFillUiState =
    copy(values = values + (field.id to value))

/** A tick box's "on" value (its first widget's). */
private fun onValueOf(field: FormField): String = field.widgets.firstNotNullOfOrNull { it.onValue }.orEmpty()
