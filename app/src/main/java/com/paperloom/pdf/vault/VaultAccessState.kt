/**
 * Screen state for PIN setup, unlock and one-time recovery disclosure.
 */
package com.paperloom.pdf.vault

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.domain.vault.VaultAuthStatus
import com.paperloom.pdf.core.domain.vault.VaultBiometricRequest
import com.paperloom.pdf.core.domain.vault.VaultRecoveryCode
import com.paperloom.pdf.core.common.text.UiText

/** Stages of the SetPin Canvas flow and corresponding unlock paths. */
internal enum class VaultStage {
    Loading, Unavailable, ChoosePin, ConfirmPin, Unlock, RecoveryInput, RecoveryPin, RecoveryConfirm,
    RecoveryDisplay, OfferBiometric, Unlocked
}

/**
 * The visible credential screen. PIN fields appear only as dot counts.
 *
 * @property stage active screen step.
 * @property pinLength chosen or configured PIN length.
 * @property enteredDots number of filled PIN dots.
 * @property busy whether a credential operation is running.
 * @property error localized error for the current step.
 * @property status configured methods and retry waits.
 * @property recoveryInput user-entered recovery code, held in memory during recovery.
 * @property recoveryCode a freshly issued code that is displayed once.
 * @property biometric Android operation pending authentication.
 * @property managesCredentials whether this unlock used PIN or recovery.
 */
@Immutable
internal data class VaultAccessState(
    val stage: VaultStage = VaultStage.Loading,
    val pinLength: Int = 4,
    val enteredDots: Int = 0,
    val busy: Boolean = false,
    val error: UiText? = null,
    val status: VaultAuthStatus = VaultAuthStatus(),
    val recoveryInput: String = "",
    val recoveryCode: VaultRecoveryCode? = null,
    val biometric: VaultBiometricRequest? = null,
    val managesCredentials: Boolean = false
) {
    /** Rejects PIN submission while an active cooldown is shown. */
    val pinReady: Boolean get() =
        !busy && enteredDots == pinLength && (stage != VaultStage.Unlock || status.retryAfterSeconds == 0L)

    /** Checks the recovery format before allowing the user to enter a new PIN. */
    val recoveryReady: Boolean
        get() {
            val text = recoveryInput.filterNot { it.isWhitespace() || it == '-' }.lowercase()
            val shaped = text.length == RECOVERY_HEX_COUNT && text.all { it in '0'..'9' || it in 'a'..'f' }
            return shaped && status.recoveryRetryAfterSeconds == 0L && !busy
        }

    /** Redacts the entered and generated recovery codes. */
    override fun toString(): String = "VaultAccessState(stage=$stage, busy=$busy)"
}

private const val RECOVERY_HEX_COUNT = 32
