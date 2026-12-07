/**
 * Numeric keypad and masked PIN dots for SetPin, confirmation and unlock.
 */
package com.paperloom.pdf.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Shows the masked keypad and available recovery or biometric alternatives.
 *
 * @param state the presentation with a count of entered dots.
 * @param canPrompt true when biometrics can be requested.
 * @param onEvent receives the keyed actions.
 */
@Composable
internal fun VaultPinScreen(
    state: VaultAccessState,
    canPrompt: Boolean,
    onEvent: (VaultAccessEvent) -> Unit
) {
    val choosing = state.stage == VaultStage.ChoosePin || state.stage == VaultStage.RecoveryPin
    val unlocking = state.stage == VaultStage.Unlock
    val wait = if (unlocking) state.status.retryAfterSeconds else 0L
    if (choosing) {
        Text(stringResource(R.string.vault_pin_help, state.pinLength))
        SecondaryButton(
            text = stringResource(
                if (state.pinLength == 4) R.string.vault_pin_use_six else R.string.vault_pin_use_four
            ),
            onClick = { onEvent(VaultAccessEvent.SwitchLength) },
            enabled = !state.busy
        )
    }
    PinDots(state.enteredDots, state.pinLength)
    VaultRetryWait(wait)
    PinPad(enabled = !state.busy && wait == 0L && state.biometric == null, onEvent = onEvent)
    VaultPrimary(
        if (unlocking) R.string.vault_access_unlock_button else R.string.vault_access_continue,
        state,
        onEvent,
        enabled = state.pinReady
    )
    if (unlocking && state.status.biometricEnabled && canPrompt) {
        SecondaryButton(
            text = stringResource(R.string.vault_bio_unlock),
            onClick = { onEvent(VaultAccessEvent.BeginBiometric(enroll = false)) },
            enabled = !state.busy && state.biometric == null,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (unlocking) {
        SecondaryButton(
            text = stringResource(R.string.vault_access_recover),
            onClick = { onEvent(VaultAccessEvent.Recover) },
            enabled = !state.busy && state.biometric == null,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Uses an accessible count and never displays the entered PIN. */
@Composable
private fun PinDots(filled: Int, total: Int) {
    val summary = stringResource(R.string.vault_pin_dots, filled, total)
    val colors = PaperloomTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = summary },
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm, Alignment.CenterHorizontally)
    ) {
        repeat(total) {
            Box(
                Modifier.size(PaperloomTheme.spacing.sm)
                    .background(if (it < filled) colors.primary else colors.outline, shape = CircleShape)
            )
        }
    }
}

/** Three digit rows, zero and a localized delete action. */
@Composable
private fun PinPad(enabled: Boolean, onEvent: (VaultAccessEvent) -> Unit) {
    val gap = PaperloomTheme.spacing.sm
    DIGITS.chunked(KEYS_PER_ROW).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { digit ->
                SecondaryButton(
                    text = digit.toString(),
                    onClick = { onEvent(VaultAccessEvent.Digit(digit)) },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        Spacer(Modifier.weight(1f))
        SecondaryButton(
            text = "0",
            onClick = { onEvent(VaultAccessEvent.Digit('0')) },
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        SecondaryButton(
            text = stringResource(R.string.vault_pin_delete),
            onClick = { onEvent(VaultAccessEvent.Delete) },
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
    }
}

private const val DIGITS = "123456789"
private const val KEYS_PER_ROW = 3
