/**
 * Vault credential screen actions. Secret inputs are kept out of saved state and diagnostics.
 */
package com.paperloom.pdf.vault

import com.paperloom.pdf.core.domain.vault.VaultBiometricRequest
import javax.crypto.Cipher

/** Actions from the masked PIN keypad and recovery/biometric screens. */
internal sealed interface VaultAccessEvent {
    /** Adds one masked keypad [digit]. */
    data class Digit(val digit: Char) : VaultAccessEvent {
        override fun toString(): String = "Digit(<redacted>)"
    }

    /** Deletes one digit. */
    data object Delete : VaultAccessEvent

    /** Switches between four and six digits before choosing a PIN. */
    data object SwitchLength : VaultAccessEvent

    /** Confirms the current step. */
    data object Continue : VaultAccessEvent

    /** Starts the recovery flow. */
    data object Recover : VaultAccessEvent

    /** Replaces the typed recovery [value]. */
    data class RecoveryText(val value: String) : VaultAccessEvent {
        override fun toString(): String = "RecoveryText(<redacted>)"
    }

    /** Skips optional biometric enrollment. */
    data object UsePinOnly : VaultAccessEvent

    /** Replaces the recovery code after PIN or recovery unlock. */
    data object ReplaceCode : VaultAccessEvent

    /** Prepares Android biometric enrollment or unlock. */
    data class BeginBiometric(val enroll: Boolean) : VaultAccessEvent

    /** Android returned the [cipher] for the exact [request]. */
    data class CompleteBiometric(val request: VaultBiometricRequest, val cipher: Cipher) : VaultAccessEvent {
        override fun toString(): String = "CompleteBiometric(<redacted>)"
    }

    /** Android cancelled or rejected the [request]. */
    data class CancelBiometric(val request: VaultBiometricRequest, val showError: Boolean) : VaultAccessEvent

    /** Refreshes the visually displayed retry countdown. */
    data object Tick : VaultAccessEvent

    /** Locks the current session and displays the enter-PIN screen. */
    data object Lock : VaultAccessEvent
}
