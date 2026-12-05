/**
 * The bar above the keyboard (`feature:sign`, P12.3 form fill, canvas `FormFill` bottom bar).
 *
 * A white bar with a hairline on top that rides above the keyboard (`imePadding`) and the navigation bar:
 * - the focused field's editor: its label (with "*" after a required field's) and
 *   - text / date: an outlined text box that takes the focus (the keyboard opens and stays open while moving with
 *     previous / next; the keyboard's Next goes to the next field), cut to the field's length; dates add a calendar
 *     button and show the expected format under the box;
 *   - tick box: a kit `AppSwitch`;
 *   - radio group: a hint to tap an option on the page;
 *   - drop-down: a kit `ActionListRow` with the chosen option that opens the options sheet;
 * - the canvas row: ↑ / ↓ (kit `AppIconButton`, outlined), "Field 3 of 6 · 2 required left" and the gradient Done
 *   (kit `PrimaryButton`).
 *
 * Stateless: it renders [FormFillUiState] and sends events.
 */
package com.paperloom.pdf.feature.sign.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.form.FormFieldKind
import com.paperloom.pdf.core.ui.component.ActionListRow
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.sign.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * The bar: the focused field's editor, then previous / next, the status and Done.
 *
 * @param state values, focus and counts.
 * @param onEvent edits, navigation and Done.
 * @param modifier position (the bottom of the screen).
 */
@Composable
internal fun FormFieldBar(state: FormFillUiState, onEvent: (FormFillEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val focused = state.focused
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .imePadding()
    ) {
        HorizontalDivider(color = colors.divider)
        Column(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            if (focused != null) FieldEditor(field = focused, state = state, onEvent = onEvent)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_form_previous),
                    contentDescription = stringResource(R.string.form_previous),
                    onClick = { onEvent(FormEditEvent.Previous) },
                    style = IconButtonStyle.Outlined
                )
                AppIconButton(
                    icon = painterResource(R.drawable.ic_form_next),
                    contentDescription = stringResource(R.string.form_next),
                    onClick = { onEvent(FormEditEvent.Next) },
                    style = IconButtonStyle.Outlined
                )
                Text(
                    text = statusText(state),
                    style = PaperloomTheme.typography.labelLarge,
                    color = colors.contentMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = stringResource(R.string.form_done),
                    onClick = { onEvent(FormSaveEvent.DoneTapped) }
                )
            }
        }
    }
}

/** The focused field's label and its editor (see the file header). */
@Composable
private fun FieldEditor(field: FormField, state: FormFillUiState, onEvent: (FormFillEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val value = state.valueOf(field)
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)) {
        Text(
            text = if (field.required) stringResource(R.string.form_label_required, field.label) else field.label,
            style = PaperloomTheme.typography.bodySmall,
            color = colors.contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        when (field.kind) {
            FormFieldKind.Text, FormFieldKind.Date ->
                FieldTextInput(field = field, value = value, state = state, onEvent = onEvent)
            FormFieldKind.CheckBox -> AppSwitch(
                checked = value.isNotEmpty(),
                onCheckedChange = { onEvent(FormEditEvent.CheckedChanged(it)) },
                label = stringResource(R.string.form_checkbox_label)
            )
            FormFieldKind.Radio -> Text(
                text = stringResource(R.string.form_radio_hint),
                style = PaperloomTheme.typography.bodyMedium,
                color = colors.content
            )
            FormFieldKind.Dropdown -> ActionListRow(
                label = field.choices.firstOrNull { it.value == value }?.label ?: stringResource(R.string.form_choose),
                icon = painterResource(UiR.drawable.ic_tool_form),
                onClick = { onEvent(FormEditEvent.OpenChoices) }
            )
        }
    }
}

/**
 * The text box for a text or date field. It takes the focus whenever another field is focused, so the keyboard
 * follows previous / next.
 */
@Composable
private fun FieldTextInput(field: FormField, value: String, state: FormFillUiState, onEvent: (FormFillEvent) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(field.id) { focusRequester.requestFocus() }
    val isDate = field.kind == FormFieldKind.Date
    OutlinedTextField(
        value = value,
        onValueChange = { onEvent(FormEditEvent.TextChanged(it)) },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        singleLine = !field.multiline,
        maxLines = if (field.multiline) MULTILINE_ROWS else 1,
        trailingIcon = if (isDate) {
            {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_form_calendar),
                    contentDescription = stringResource(R.string.form_date_pick),
                    onClick = { onEvent(FormEditEvent.OpenDatePicker) }
                )
            }
        } else {
            null
        },
        supportingText = if (isDate) {
            { Text(stringResource(R.string.form_date_format, state.dateFormatOf(field))) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = if (field.multiline) ImeAction.Default else ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onEvent(FormEditEvent.Next) }),
        shape = RoundedCornerShape(PaperloomTheme.radii.md),
        colors = fieldColors()
    )
}

/** "Field 3 of 6 · 2 required left" (canvas), or the field count before one is focused. */
@Composable
private fun statusText(state: FormFillUiState): String {
    val total = state.fields.size
    val position = if (state.focusedIndex >= 0) {
        stringResource(R.string.form_status_position, state.focusedIndex + 1, total)
    } else {
        pluralStringResource(R.plurals.form_status_count, total, total)
    }
    val missing = state.missingRequired.size
    return when {
        state.requiredCount == 0 -> position
        missing > 0 -> stringResource(
            R.string.form_status_joined,
            position,
            pluralStringResource(R.plurals.form_status_required, missing, missing)
        )
        else -> stringResource(
            R.string.form_status_joined,
            position,
            stringResource(R.string.form_status_required_done)
        )
    }
}

/** Outlined text-box colours from the theme tokens (the kit's own helper is internal to `core:ui`). */
@Composable
private fun fieldColors(): TextFieldColors {
    val colors = PaperloomTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.content,
        unfocusedTextColor = colors.content,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outline,
        cursorColor = colors.primary,
        focusedSupportingTextColor = colors.contentMuted,
        unfocusedSupportingTextColor = colors.contentMuted,
        focusedTrailingIconColor = colors.content,
        unfocusedTrailingIconColor = colors.content
    )
}

/** Visible rows of a multi-line field's text box before it scrolls. */
private const val MULTILINE_ROWS = 4
