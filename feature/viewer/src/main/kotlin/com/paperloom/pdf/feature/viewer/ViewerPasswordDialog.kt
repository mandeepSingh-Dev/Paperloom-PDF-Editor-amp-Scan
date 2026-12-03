/**
 * The password dialog of a protected PDF (`feature:viewer`, P6.3, canvas `Password`).
 *
 * Shown by `ViewerScreen` while `ViewerUiState.passwordPrompt` is set. Stateless: it renders a
 * [PasswordPrompt] and sends `ViewerEvent.Password` events; `ViewerViewModel` tries the password.
 * Layout from the canvas: gradient lock tile, "Password protected", "Enter the password to open"
 * + file name, kit `PasswordField` (shakes and shows the E22 message after a wrong password),
 * "Remember for this file" checkbox (opt-in, off by default) and Cancel / Open side by side.
 *
 * Tapping outside doesn't close it (a stray tap would throw the user out of the viewer); back
 * and Cancel leave the viewer. The field takes focus so the keyboard opens straight away.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.DialogProperties
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.component.PasswordField
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Password dialog.
 *
 * @param prompt what to show (typed text, remember box, error, progress).
 * @param fileName the file's display name (user data, shown as is); empty hides the line.
 * @param onEvent receives the dialog's `ViewerEvent.Password` events.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ViewerPasswordDialog(prompt: PasswordPrompt, fileName: String, onEvent: (ViewerEvent) -> Unit) {
    BasicAlertDialog(
        onDismissRequest = { onEvent(ViewerEvent.Password.Cancel) },
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        PasswordCard(prompt = prompt, fileName = fileName, onEvent = onEvent)
    }
}

/** The dialog card; internal so previews can render it without a dialog window. */
@Composable
internal fun PasswordCard(
    prompt: PasswordPrompt,
    fileName: String,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(PaperloomTheme.radii.xl),
        color = colors.surface,
        contentColor = colors.content,
        shadowElevation = PaperloomTheme.elevation.modal
    ) {
        Column(
            modifier = Modifier.padding(start = spacing.lg, end = spacing.lg, top = spacing.lg, bottom = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            LockBadge()
            PasswordHeading(fileName = fileName)
            PasswordField(
                value = prompt.password,
                onValueChange = { onEvent(ViewerEvent.Password.Changed(it)) },
                modifier = Modifier.focusRequester(focusRequester),
                error = prompt.error,
                shakeTrigger = prompt.wrongAttempts,
                enabled = !prompt.isChecking,
                onImeAction = { onEvent(ViewerEvent.Password.Submit) }
            )
            RememberRow(
                checked = prompt.remember,
                enabled = !prompt.isChecking,
                onCheckedChange = { onEvent(ViewerEvent.Password.RememberChanged(it)) }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SecondaryButton(
                    text = stringResource(R.string.viewer_password_cancel),
                    onClick = { onEvent(ViewerEvent.Password.Cancel) },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = stringResource(R.string.viewer_password_open),
                    onClick = { onEvent(ViewerEvent.Password.Submit) },
                    modifier = Modifier.weight(1f),
                    enabled = prompt.password.isNotEmpty(),
                    loading = prompt.isChecking
                )
            }
        }
    }
}

/** Gradient tile with a padlock (canvas: 64 dp, radius 20, brand gradient, soft glow). */
@Composable
private fun LockBadge() {
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Box(
        modifier = Modifier
            .size(PaperloomTheme.sizes.passwordBadge)
            .shadow(PaperloomTheme.elevation.modal, shape)
            .background(PaperloomTheme.gradients.brandVividLinear(), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_viewer_lock),
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.passwordBadgeIcon),
            tint = PaperloomTheme.colors.onGradient
        )
    }
}

/** "Password protected" and "Enter the password to open" + the file name in bold. */
@Composable
private fun PasswordHeading(fileName: String) {
    val colors = PaperloomTheme.colors
    val typography = PaperloomTheme.typography
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        Text(
            text = stringResource(R.string.viewer_password_title),
            modifier = Modifier.semantics { heading() },
            style = typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.viewer_password_body),
            style = typography.bodyMedium,
            color = colors.contentMuted,
            textAlign = TextAlign.Center
        )
        if (fileName.isNotEmpty()) {
            Text(
                text = fileName,
                style = typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** "Remember for this file": the whole row toggles (debounced, ≥ 48 dp), read as one checkbox. */
@Composable
private fun RememberRow(checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = PaperloomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
            .debouncedClickable(enabled = enabled, role = Role.Checkbox) { onCheckedChange(!checked) }
            // The checkbox has no click handler of its own (the row toggles), so state is set here.
            .semantics { toggleableState = ToggleableState(checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = colors.primary,
                uncheckedColor = colors.outline,
                checkmarkColor = colors.onPrimary
            )
        )
        Text(
            text = stringResource(R.string.viewer_password_remember),
            style = PaperloomTheme.typography.bodyMedium,
            color = colors.content
        )
    }
}

@PreviewLightDark
@Composable
private fun PasswordCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surfaceVariant) {
            PasswordCard(
                prompt = PasswordPrompt(
                    password = "delhi2026",
                    remember = true,
                    error = AppError.WrongPassword().toUiMessage().body,
                    wrongAttempts = 1
                ),
                fileName = "Bank_Statement_Oct.pdf",
                onEvent = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.lg)
            )
        }
    }
}
