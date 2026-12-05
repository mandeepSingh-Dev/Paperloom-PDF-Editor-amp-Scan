/**
 * What floats over the form (`feature:sign`, P12.3 form fill; canvas `FormFill` + `SaveOptions`).
 *
 * At most one at a time, picked by [FormOverlays]:
 * - the save options sheet "Save filled form" (kit `AppBottomSheet`, two kit `OptionCard`s, the copy's kit
 *   `FileNameField`, a "Flatten form" kit `AppSwitch`, off by default, and the kit `PrimaryButton`), built like Fill &
 *   Sign's `SaveOptionsSheet` with form strings;
 * - the drop-down's options (kit `AppBottomSheet` with a `LazyColumn` of kit `OptionCard`s, "No selection" first);
 * - the Material 3 date picker dialog (its OK sends the picked day; the ViewModel writes it in the field's format);
 * - "Clear all fields?" and "Discard your entries?" (kit `AppDialog`, destructive).
 *
 * Stateless: renders [FormFillUiState] and sends events.
 */
package com.paperloom.pdf.feature.sign.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.FileNameField
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.sign.R
import com.paperloom.pdf.feature.sign.SignSaveMode
import com.paperloom.pdf.feature.sign.SignSaveSheet
import com.paperloom.pdf.core.ui.R as UiR

/**
 * The sheet or dialog on top of the form, if any.
 *
 * @param state what is open.
 * @param onEvent the overlays' events.
 */
@Composable
internal fun FormOverlays(state: FormFillUiState, onEvent: (FormFillEvent) -> Unit) {
    val sheet = state.saveSheet
    val focused = state.focused
    when {
        sheet != null -> FormSaveSheet(sheet = sheet, isWriting = state.isWriting, onEvent = onEvent)
        state.overlay == FormOverlay.Choices && focused != null ->
            ChoicesSheet(field = focused, value = state.valueOf(focused), onEvent = onEvent)
        state.overlay == FormOverlay.DatePicker -> FormDatePicker(onEvent = onEvent)
        state.overlay == FormOverlay.ClearConfirm -> AppDialog(
            title = stringResource(R.string.form_clear_title),
            confirmText = stringResource(R.string.form_clear_confirm),
            onConfirm = { onEvent(FormEditEvent.ClearConfirmed) },
            onDismissRequest = { onEvent(FormEditEvent.OverlayDismissed) },
            body = stringResource(R.string.form_clear_body),
            dismissText = stringResource(UiR.string.action_cancel),
            destructive = true
        )
        state.overlay == FormOverlay.DiscardConfirm -> AppDialog(
            title = stringResource(R.string.form_discard_title),
            confirmText = stringResource(R.string.form_discard_confirm),
            onConfirm = { onEvent(FormSaveEvent.DiscardConfirmed) },
            onDismissRequest = { onEvent(FormEditEvent.OverlayDismissed) },
            body = stringResource(R.string.form_discard_body),
            dismissText = stringResource(R.string.sign_discard_keep),
            destructive = true
        )
    }
}

/** The drop-down's options; "No selection" clears the field. */
@Composable
private fun ChoicesSheet(field: FormField, value: String, onEvent: (FormFillEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    AppBottomSheet(onDismissRequest = { onEvent(FormEditEvent.OverlayDismissed) }, title = field.label) {
        // Bounded by the sheet, so long lists (countries, states) scroll inside it.
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            item {
                OptionCard(
                    title = stringResource(R.string.form_choice_none),
                    description = null,
                    selected = value.isEmpty(),
                    onClick = { onEvent(FormEditEvent.ChoiceSelected("")) }
                )
            }
            items(count = field.choices.size) { index ->
                val choice = field.choices[index]
                OptionCard(
                    title = choice.label,
                    description = null,
                    selected = choice.value == value,
                    onClick = { onEvent(FormEditEvent.ChoiceSelected(choice.value)) }
                )
            }
        }
    }
}

/** The Material 3 date picker; OK with a day sends it, OK without one or Cancel just closes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormDatePicker(onEvent: (FormFillEvent) -> Unit) {
    val pickerState = rememberDatePickerState()
    val dismiss = { onEvent(FormEditEvent.OverlayDismissed) }
    DatePickerDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            AppTextButton(
                text = stringResource(R.string.form_date_ok),
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    onEvent(if (millis != null) FormEditEvent.DateSelected(millis) else FormEditEvent.OverlayDismissed)
                }
            )
        },
        dismissButton = { AppTextButton(text = stringResource(UiR.string.action_cancel), onClick = dismiss) }
    ) {
        DatePicker(state = pickerState)
    }
}

/** "Save filled form" (canvas `SaveOptions`). */
@Composable
private fun FormSaveSheet(sheet: SignSaveSheet, isWriting: Boolean, onEvent: (FormFillEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val confirm = { onEvent(FormSaveEvent.SaveConfirmed) }
    AppBottomSheet(
        onDismissRequest = { onEvent(FormSaveEvent.SheetDismissed) },
        title = stringResource(R.string.form_save_title)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            OptionCard(
                title = stringResource(R.string.sign_save_overwrite),
                description = stringResource(R.string.sign_save_overwrite_body),
                selected = sheet.mode == SignSaveMode.Overwrite,
                onClick = { onEvent(FormSaveEvent.ModeSelected(SignSaveMode.Overwrite)) },
                enabled = !isWriting
            )
            OptionCard(
                title = stringResource(R.string.sign_save_copy),
                description = stringResource(R.string.sign_save_copy_body),
                selected = sheet.mode == SignSaveMode.Copy,
                onClick = { onEvent(FormSaveEvent.ModeSelected(SignSaveMode.Copy)) },
                enabled = !isWriting
            )
            if (sheet.mode == SignSaveMode.Copy) {
                FileNameField(
                    value = sheet.name,
                    onValueChange = { onEvent(FormSaveEvent.NameChanged(it)) },
                    label = stringResource(R.string.sign_save_name),
                    error = sheet.nameError,
                    shakeTrigger = sheet.shakeTrigger,
                    enabled = !isWriting,
                    onDone = confirm
                )
            }
            AppSwitch(
                checked = sheet.flatten,
                onCheckedChange = { onEvent(FormSaveEvent.FlattenChanged(it)) },
                label = stringResource(R.string.form_save_flatten),
                description = stringResource(R.string.form_save_flatten_body),
                enabled = !isWriting
            )
            PrimaryButton(
                text = stringResource(
                    if (sheet.mode == SignSaveMode.Copy) R.string.sign_save_copy_button else R.string.sign_save_button
                ),
                onClick = confirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.xs),
                loading = isWriting
            )
        }
    }
}
