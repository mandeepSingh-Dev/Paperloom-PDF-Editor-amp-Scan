/**
 * Document Info fields and explicit metadata removal in the Metadata tool.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.model.tool.DetailField
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import java.text.DateFormat
import java.util.Date

/**
 * Shows editable document details and a destructive confirmation for the privacy action.
 *
 * @param state the metadata snapshot and draft.
 * @param onEvent edits a field or routes the confirmed removal.
 * @param modifier controls placement.
 */
@Composable
internal fun DetailsEditor(
    state: DocumentEditState,
    onEvent: (DocumentEditEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val details = state.details ?: return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        DetailField.entries.forEach { field ->
            OutlinedTextField(
                value = state.fields[field].orEmpty(),
                onValueChange = { onEvent(DocumentEditEvent.Field(field, it)) },
                label = { Text(stringResource(field.label())) },
                supportingText = if (field == DetailField.Keywords) {
                    { Text(stringResource(R.string.doc_edit_keywords_hint)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        InfoRow(R.string.doc_edit_created, details.createdMillis?.formattedDate())
        InfoRow(R.string.doc_edit_modified, details.modifiedMillis?.formattedDate())
        InfoRow(R.string.doc_edit_version, details.version.toString())
        InfoRow(R.string.doc_edit_producer, details.producer.takeIf(String::isNotBlank))
        SecondaryButton(
            text = stringResource(R.string.doc_edit_remove_details),
            color = PaperloomTheme.colors.error,
            onClick = { onEvent(DocumentEditEvent.ConfirmClear(true)) },
            enabled = details.hasDetails,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.clearConfirm) {
        AppDialog(
            title = stringResource(R.string.doc_edit_remove_details),
            body = stringResource(R.string.doc_edit_remove_body),
            confirmText = stringResource(R.string.doc_edit_remove_action),
            onConfirm = { onEvent(DocumentEditEvent.Clear) },
            onDismissRequest = { onEvent(DocumentEditEvent.ConfirmClear(false)) },
            dismissText = stringResource(R.string.doc_edit_cancel),
            destructive = true
        )
    }
}

/** A read-only [label] and its metadata [value]. */
@Composable
private fun InfoRow(label: Int, value: String?) {
    val typography = PaperloomTheme.typography
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        Text(stringResource(label), style = typography.labelLarge, modifier = Modifier.weight(1f))
        Text(value ?: stringResource(R.string.doc_edit_unavailable), style = typography.bodyMedium)
    }
}

/** Local date and time representation for the source's epoch timestamp. */
private fun Long.formattedDate(): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(this))

/** Editable field label. */
private fun DetailField.label(): Int = when (this) {
    DetailField.Title -> R.string.doc_edit_title_field
    DetailField.Author -> R.string.doc_edit_author_field
    DetailField.Subject -> R.string.doc_edit_subject_field
    DetailField.Creator -> R.string.doc_edit_creator_field
    DetailField.Keywords -> R.string.doc_edit_keywords_field
}
