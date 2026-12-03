/**
 * Dialog with a file-name field (`core:ui`, component, P5.3; canvas `RenameDialog`).
 *
 * Used by Rename in the Files actions sheet (P5.3) and later by the viewer's rename and tools'
 * "Save as" name step. Built on the same card as [AppDialog]. The field holds the name without
 * its extension and shows the extension as a fixed suffix; the whole name starts selected so
 * typing replaces it, like the canvas. Validation happens in the ViewModel
 * (`FileNameValidator`); this component only shows the [error] it gets.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
 * File-name dialog.
 *
 * @param title heading ("Rename file").
 * @param value the name without extension, owned by the ViewModel.
 * @param onValueChange called with the edited name.
 * @param confirmText label of the confirm button ("Rename").
 * @param onConfirm confirm button or the keyboard's Done key (debounced button).
 * @param onDismissRequest back, outside tap or Cancel.
 * @param modifier applied to the dialog card.
 * @param extension fixed suffix shown at the end of the field; ".pdf" by default.
 * @param error catalogue message (E06 / E07 body) to show under the field, or null for the hint.
 * @param shakeTrigger change it to shake the field (rejected name).
 * @param enabled false blocks editing and confirming (while the rename runs).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileNameDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    extension: String = stringResource(R.string.file_name_extension_pdf),
    error: UiText? = null,
    shakeTrigger: Int = 0,
    enabled: Boolean = true
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        FileNameDialogCard(
            title = title,
            value = value,
            onValueChange = onValueChange,
            confirmText = confirmText,
            onConfirm = onConfirm,
            onDismiss = onDismissRequest,
            extension = extension,
            error = error,
            shakeTrigger = shakeTrigger,
            enabled = enabled,
            modifier = modifier,
            requestFocus = true
        )
    }
}

/**
 * The dialog's card, separate so previews and screenshot tests can render it without a window.
 *
 * @param requestFocus true focuses the field (and so opens the keyboard) when first shown;
 *   false in previews.
 */
@Composable
internal fun FileNameDialogCard(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    extension: String,
    error: UiText?,
    shakeTrigger: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    requestFocus: Boolean = false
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

    AppDialogCard(
        title = title,
        body = null,
        codeLabel = null,
        confirmText = confirmText,
        onConfirm = onConfirm,
        dismissText = stringResource(R.string.action_cancel),
        onDismiss = onDismiss,
        destructive = false,
        modifier = modifier,
        confirmEnabled = enabled
    ) {
        OutlinedTextField(
            value = field,
            onValueChange = { edited ->
                field = edited
                if (edited.text != value) onValueChange(edited.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .shake(shakeTrigger),
            enabled = enabled,
            suffix = { Text(extension, color = PaperloomTheme.colors.contentMuted) },
            supportingText = { Text(error?.asString() ?: stringResource(R.string.file_name_hint)) },
            isError = error != null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { if (enabled) onConfirm() }),
            singleLine = true,
            shape = RoundedCornerShape(PaperloomTheme.radii.md),
            colors = paperloomTextFieldColors()
        )
    }
}

@PreviewLightDark
@Composable
private fun FileNameDialogPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                FileNameDialogCard(
                    title = "Rename file",
                    value = "Invoice_March_2026",
                    onValueChange = {},
                    confirmText = "Rename",
                    onConfirm = {},
                    onDismiss = {},
                    extension = ".pdf",
                    error = null,
                    shakeTrigger = 0,
                    enabled = true
                )
                FileNameDialogCard(
                    title = "Rename file",
                    value = "Invoice?",
                    onValueChange = {},
                    confirmText = "Rename",
                    onConfirm = {},
                    onDismiss = {},
                    extension = ".pdf",
                    error = AppError.NameInvalid().toUiMessage().body,
                    shakeTrigger = 0,
                    enabled = true
                )
            }
        }
    }
}
