/**
 * The save flow's UI on the placement screen (`feature:sign`, P12.2, canvas `SaveOptions`).
 *
 * - [SaveOptionsSheet]: kit `AppBottomSheet` "Save signed PDF" with two kit `OptionCard`s (overwrite /
 *   save as copy), the copy's kit `FileNameField`, a "Flatten signatures" kit `AppSwitch` (on by
 *   default) and the kit `PrimaryButton` (progress while saving). Built like Annotate's save sheet;
 *   features can't share code (ADR-005), and the kit already holds every piece.
 * - [DiscardSignaturesDialog]: back with placed, unsaved signatures — kit `AppDialog`, destructive.
 *
 * Both stateless: they render `SignDocumentState` parts and send `SignSaveEvent`s.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.FileNameField
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * "Save signed PDF" (canvas `SaveOptions`).
 *
 * @param sheet what the sheet shows.
 * @param isWriting a save is running: inputs are disabled and the button shows progress.
 * @param onEvent receives the sheet's events.
 */
@Composable
internal fun SaveOptionsSheet(sheet: SignSaveSheet, isWriting: Boolean, onEvent: (SignEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val confirm = { onEvent(SignSaveEvent.SaveConfirmed) }
    AppBottomSheet(
        onDismissRequest = { onEvent(SignSaveEvent.SheetDismissed) },
        title = stringResource(R.string.sign_save_title)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            OptionCard(
                title = stringResource(R.string.sign_save_overwrite),
                description = stringResource(R.string.sign_save_overwrite_body),
                selected = sheet.mode == SignSaveMode.Overwrite,
                onClick = { onEvent(SignSaveEvent.ModeSelected(SignSaveMode.Overwrite)) },
                enabled = !isWriting
            )
            OptionCard(
                title = stringResource(R.string.sign_save_copy),
                description = stringResource(R.string.sign_save_copy_body),
                selected = sheet.mode == SignSaveMode.Copy,
                onClick = { onEvent(SignSaveEvent.ModeSelected(SignSaveMode.Copy)) },
                enabled = !isWriting
            )
            if (sheet.mode == SignSaveMode.Copy) {
                FileNameField(
                    value = sheet.name,
                    onValueChange = { onEvent(SignSaveEvent.NameChanged(it)) },
                    label = stringResource(R.string.sign_save_name),
                    error = sheet.nameError,
                    shakeTrigger = sheet.shakeTrigger,
                    enabled = !isWriting,
                    onDone = confirm
                )
            }
            AppSwitch(
                checked = sheet.flatten,
                onCheckedChange = { onEvent(SignSaveEvent.FlattenChanged(it)) },
                label = stringResource(R.string.sign_save_flatten),
                description = stringResource(R.string.sign_save_flatten_body),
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

/** "Discard signatures?" (kit `AppDialog`, destructive): Discard leaves, Keep editing stays. */
@Composable
internal fun DiscardSignaturesDialog(onEvent: (SignEvent) -> Unit) {
    AppDialog(
        title = stringResource(R.string.sign_discard_title),
        confirmText = stringResource(R.string.sign_discard_confirm),
        onConfirm = { onEvent(SignSaveEvent.DiscardConfirmed) },
        onDismissRequest = { onEvent(SignSaveEvent.DiscardDismissed) },
        body = stringResource(R.string.sign_discard_body),
        dismissText = stringResource(R.string.sign_discard_keep),
        destructive = true
    )
}
