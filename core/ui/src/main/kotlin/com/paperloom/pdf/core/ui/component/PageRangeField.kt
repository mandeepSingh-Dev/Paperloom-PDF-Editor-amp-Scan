/**
 * Page-range input such as "1-3, 7" (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Used by Split, Extract, Delete pages and Print ranges. The field only displays: the ViewModel
 * validates the text with `PageRangeParser.parse` (core:common) and passes the failure's message
 * (E43 via `toUiMessage().body`) as [error]. Without an error the hint shows an example and the
 * page count, so users know the valid range before they make a mistake.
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.shake
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Page-range field.
 *
 * @param value current text, owned by the ViewModel.
 * @param onValueChange called with the edited text; validate it there.
 * @param pageCount pages in the document, shown in the hint.
 * @param modifier position; fills the width.
 * @param error validation message from the catalogue (E43), or null while the text is valid or
 *   not yet checked.
 * @param shakeTrigger change it to shake the field (e.g. when "Split" is tapped with bad input).
 * @param label field label; "Pages" by default.
 * @param enabled false blocks editing.
 * @param imeAction keyboard action key; Done by default.
 * @param onImeAction called when that key is pressed.
 */
@Composable
fun PageRangeField(
    value: String,
    onValueChange: (String) -> Unit,
    pageCount: Int,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    shakeTrigger: Int = 0,
    label: String = stringResource(R.string.page_range_label),
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
) {
    val hint = pluralStringResource(R.plurals.page_range_hint, pageCount, pageCount)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .shake(shakeTrigger),
        enabled = enabled,
        label = { Text(label) },
        supportingText = { Text(error?.asString() ?: hint) },
        isError = error != null,
        // Text keyboard: number pads on many phones have no comma or hyphen.
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Text,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        singleLine = true,
        shape = RoundedCornerShape(PaperloomTheme.radii.md),
        colors = paperloomTextFieldColors()
    )
}

@PreviewLightDark
@Composable
private fun PageRangeFieldPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                PageRangeField(value = "1-3, 7", onValueChange = {}, pageCount = 24)
                PageRangeField(
                    value = "1-30",
                    onValueChange = {},
                    pageCount = 24,
                    error = AppError.InvalidRange(maxPage = 24).toUiMessage().body
                )
            }
        }
    }
}
