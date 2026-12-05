/**
 * Dialog with a multi-line text field (`core:ui`, component, P11.4 text box & sticky note).
 *
 * Used by Annotate to type a text box or a sticky note's comment (new or edited), and meant for
 * any later "type a short text" step (e.g. a stamp's custom text, Phase 12). Built on the same card
 * as [AppDialog]. Stateless: the ViewModel owns the text; the field only keeps the cursor. The
 * field gets focus (and the keyboard) when the dialog opens.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Text entry dialog.
 *
 * @param title heading ("Text box", "Note").
 * @param value the text, owned by the ViewModel.
 * @param onValueChange called with the edited text.
 * @param confirmText label of the confirm button ("Done").
 * @param onConfirm confirm button (debounced).
 * @param onDismissRequest back, outside tap or Cancel.
 * @param modifier applied to the dialog card.
 * @param placeholder hint shown while the field is empty, or null.
 * @param confirmEnabled false greys out the confirm button (e.g. nothing typed yet).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEntryDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    confirmEnabled: Boolean = true
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        TextEntryDialogCard(
            title = title,
            value = value,
            onValueChange = onValueChange,
            confirmText = confirmText,
            onConfirm = onConfirm,
            onDismiss = onDismissRequest,
            placeholder = placeholder,
            confirmEnabled = confirmEnabled,
            modifier = modifier,
            requestFocus = true
        )
    }
}

/**
 * The dialog's card, separate so previews and screenshot tests can render it without a window.
 *
 * @param requestFocus true focuses the field (and so opens the keyboard) when first shown; false in
 *   previews.
 */
@Composable
internal fun TextEntryDialogCard(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    placeholder: String?,
    confirmEnabled: Boolean,
    modifier: Modifier = Modifier,
    requestFocus: Boolean = false
) {
    // The ViewModel owns the text; the cursor is pure UI state, so it lives here (at the end, so
    // editing an existing note carries on where it stopped).
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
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
        confirmEnabled = confirmEnabled
    ) {
        OutlinedTextField(
            value = field,
            onValueChange = { edited ->
                field = edited
                if (edited.text != value) onValueChange(edited.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PaperloomTheme.sizes.textEntryMinHeight)
                .focusRequester(focusRequester),
            placeholder = placeholder?.let { { Text(it, color = PaperloomTheme.colors.contentMuted) } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(PaperloomTheme.radii.md),
            colors = paperloomTextFieldColors()
        )
    }
}

@PreviewLightDark
@Composable
private fun TextEntryDialogPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                TextEntryDialogCard(
                    title = "Text box",
                    value = "Approved — ship in Q1",
                    onValueChange = {},
                    confirmText = "Done",
                    onConfirm = {},
                    onDismiss = {},
                    placeholder = "Type here",
                    confirmEnabled = true
                )
                TextEntryDialogCard(
                    title = "Note",
                    value = "",
                    onValueChange = {},
                    confirmText = "Done",
                    onConfirm = {},
                    onDismiss = {},
                    placeholder = "Write a comment",
                    confirmEnabled = false
                )
            }
        }
    }
}
