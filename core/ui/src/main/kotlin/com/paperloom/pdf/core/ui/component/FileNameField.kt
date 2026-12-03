/**
 * Text field for a file name with a fixed `.pdf` suffix (`core:ui`, component; P5.3, extracted in
 * P7.7).
 *
 * Shared by [FileNameDialog] (Rename, P5.3) and the tools' "Save as" sheet (P7.7, canvas `SaveAs`).
 * The field holds the name without its extension; the extension shows as a fixed suffix. The whole
 * name starts selected so typing replaces it, like the canvas. Validation happens in the ViewModel
 * (`FileNameValidator`); this component only shows the [error] it gets, and shakes on
 * [shakeTrigger].
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.shake
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * File-name field.
 *
 * @param value the name without extension, owned by the ViewModel.
 * @param onValueChange called with the edited name.
 * @param modifier applied to the field (fills the width).
 * @param label optional label shown in the field's outline ("File name"); null for none.
 * @param extension fixed suffix at the end of the field; ".pdf" by default.
 * @param error catalogue message (e.g. E06 / E07 body) under the field, or null for the hint.
 * @param shakeTrigger change it to shake the field (rejected name).
 * @param enabled false blocks editing (while a save or rename runs).
 * @param requestFocus true moves the focus (and the keyboard) here when first shown.
 * @param onDone the keyboard's Done key; only called while [enabled].
 */
@Composable
fun FileNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    extension: String = stringResource(R.string.file_name_extension_pdf),
    error: UiText? = null,
    shakeTrigger: Int = 0,
    enabled: Boolean = true,
    requestFocus: Boolean = false,
    onDone: () -> Unit = {}
) {
    // The ViewModel owns the text; the selection is pure UI state, so it lives here. Start with the
    // whole name selected so typing replaces it.
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    if (field.text != value) {
        // The ViewModel changed the text itself (e.g. trimmed it): keep the cursor at the end.
        field = TextFieldValue(value, TextRange(value.length))
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(requestFocus) { if (requestFocus) focusRequester.requestFocus() }

    OutlinedTextField(
        value = field,
        onValueChange = { edited ->
            field = edited
            if (edited.text != value) onValueChange(edited.text)
        },
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .shake(shakeTrigger),
        enabled = enabled,
        label = label?.let { { Text(it) } },
        suffix = { Text(extension, color = PaperloomTheme.colors.contentMuted) },
        supportingText = { Text(error?.asString() ?: stringResource(R.string.file_name_hint)) },
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { if (enabled) onDone() }),
        singleLine = true,
        shape = RoundedCornerShape(PaperloomTheme.radii.md),
        colors = paperloomTextFieldColors()
    )
}

@PreviewLightDark
@Composable
private fun FileNameFieldPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                FileNameField(value = "Invoice_March_2026_compressed", onValueChange = {}, label = "File name")
                FileNameField(
                    value = "Invoice?",
                    onValueChange = {},
                    label = "File name",
                    error = AppError.NameInvalid().toUiMessage().body
                )
            }
        }
    }
}
