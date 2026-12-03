/**
 * Confirmation and message dialogs (`core:ui`, component, P3.3, ADR-009 §3, ADR-006).
 *
 * Two entry points:
 * - [AppDialog] with plain texts for confirmations ("Delete 3 files?").
 * - [AppDialog] with a `UiMessage` for errors that need a blocking choice (e.g. E07 "Name
 *   already used" → Keep both / Replace). Same content as `ErrorView` and snackbars, different
 *   surface (ADR-006 rule 5).
 * Buttons are `AppTextButton`s, so they're debounced and can't confirm twice.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Confirmation dialog.
 *
 * @param title the question or headline.
 * @param confirmText label of the confirming button ("Delete").
 * @param onConfirm called when it is tapped (debounced). The caller closes the dialog.
 * @param onDismissRequest called on back, outside tap or the dismiss button.
 * @param modifier applied to the dialog card.
 * @param body optional explanation under the title.
 * @param dismissText label of the cancel button, or null for a single-button dialog.
 * @param destructive true colours the confirm button with the accent (delete, discard).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    body: String? = null,
    dismissText: String? = null,
    destructive: Boolean = false
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        AppDialogCard(
            title = title,
            body = body,
            codeLabel = null,
            confirmText = confirmText,
            onConfirm = onConfirm,
            dismissText = dismissText,
            onDismiss = onDismissRequest,
            destructive = destructive,
            modifier = modifier
        )
    }
}

/**
 * Error dialog rendering a [UiMessage] (title, body, "Code Exx" and its actions).
 *
 * @param message from `AppError.toUiMessage()`.
 * @param onAction called with the tapped action; the ViewModel decides what it does.
 * @param onDismissRequest called on back or outside tap, and for the OK button of messages
 *   without a primary action.
 * @param modifier applied to the dialog card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDialog(
    message: UiMessage,
    onAction: (UiAction) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        AppMessageDialogCard(message = message, onAction = onAction, onDismiss = onDismissRequest, modifier = modifier)
    }
}

/** [UiMessage] content of the error dialog; internal so screenshot tests can render it. */
@Composable
internal fun AppMessageDialogCard(
    message: UiMessage,
    onAction: (UiAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = message.primaryAction
    val secondary = message.secondaryAction
    AppDialogCard(
        title = message.title.asString(),
        body = message.body.asString(),
        codeLabel = message.codeLabel.asString(),
        // Messages that only inform (no actions) still need a way out: a plain OK.
        confirmText = stringResource(primary?.label ?: UiAction.Ok.label),
        onConfirm = { if (primary != null) onAction(primary) else onDismiss() },
        dismissText = secondary?.let { stringResource(it.label) },
        onDismiss = { if (secondary != null) onAction(secondary) else onDismiss() },
        destructive = false,
        modifier = modifier
    )
}

/**
 * Dialog card layout shared by both dialogs and `FileNameDialog`; internal so screenshot tests can
 * render it.
 *
 * @param confirmEnabled false greys out the confirm button (e.g. while saving).
 * @param content optional extra content under the texts (e.g. a text field), above the buttons.
 */
@Composable
internal fun AppDialogCard(
    title: String,
    body: String?,
    codeLabel: String?,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String?,
    onDismiss: () -> Unit,
    destructive: Boolean,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(PaperloomTheme.radii.xl),
        color = colors.surface,
        contentColor = colors.content,
        shadowElevation = PaperloomTheme.elevation.modal
    ) {
        Column(
            modifier = Modifier.padding(start = spacing.lg, end = spacing.lg, top = spacing.lg, bottom = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = PaperloomTheme.typography.titleLarge
            )
            if (body != null) {
                Text(text = body, style = PaperloomTheme.typography.bodyMedium, color = colors.contentMuted)
            }
            if (codeLabel != null) {
                Text(text = codeLabel, style = PaperloomTheme.typography.labelSmall, color = colors.contentMuted)
            }
            content?.invoke(this)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (dismissText != null) {
                    AppTextButton(text = dismissText, onClick = onDismiss)
                }
                AppTextButton(
                    text = confirmText,
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    color = if (destructive) colors.accent else colors.primary
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AppDialogPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                AppDialogCard(
                    title = "Delete 3 files?",
                    body = "They'll be removed from this phone.",
                    codeLabel = null,
                    confirmText = "Delete",
                    onConfirm = {},
                    dismissText = "Cancel",
                    onDismiss = {},
                    destructive = true
                )
                AppMessageDialogCard(message = AppError.NameExists().toUiMessage(), onAction = {}, onDismiss = {})
            }
        }
    }
}
