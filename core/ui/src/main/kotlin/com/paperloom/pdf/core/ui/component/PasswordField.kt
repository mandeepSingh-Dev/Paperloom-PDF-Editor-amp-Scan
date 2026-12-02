/**
 * Password input with show/hide toggle and inline error (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Used to open protected PDFs (E21/E22) and to set passwords (Protect tool). The field shakes
 * when [shakeTrigger] changes, e.g. after a wrong password. The typed value is never logged
 * (ADR-007) and autocorrect/suggestions are off so the keyboard doesn't learn it.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.shake
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Password field.
 *
 * @param value current text, owned by the ViewModel.
 * @param onValueChange called with the edited text.
 * @param modifier position; fills the width.
 * @param label field label; "Password" by default.
 * @param error inline error under the field (e.g. the E22 body), or null. Comes from
 *   `AppError.toUiMessage()`, never raw exception text (ADR-006).
 * @param shakeTrigger change it (e.g. increment) to shake the field once.
 * @param enabled false blocks editing.
 * @param imeAction keyboard action key; Done by default.
 * @param onImeAction called when that key is pressed (e.g. submit).
 */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.password_label),
    error: UiText? = null,
    shakeTrigger: Int = 0,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
) {
    // Purely visual and screen-local, so it lives here rather than in the ViewModel. Saveable so
    // rotation keeps the choice; the password itself is never saved by this component.
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .shake(shakeTrigger),
        enabled = enabled,
        label = { Text(label) },
        trailingIcon = {
            AppIconButton(
                icon = painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                contentDescription = stringResource(
                    if (visible) R.string.cd_hide_password else R.string.cd_show_password
                ),
                onClick = { visible = !visible },
                enabled = enabled,
                tint = PaperloomTheme.colors.contentMuted
            )
        },
        supportingText = error?.let { message -> { Text(message.asString()) } },
        isError = error != null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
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
private fun PasswordFieldPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            PasswordField(
                value = "secret",
                onValueChange = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                error = UiText.Resource(R.string.error_e22_body)
            )
        }
    }
}
