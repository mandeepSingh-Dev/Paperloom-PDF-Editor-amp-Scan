/**
 * Device-local vault authentication and a process-local unlocked session.
 */
package com.paperloom.pdf.core.domain.vault

import com.paperloom.pdf.core.common.result.AppResult
import javax.crypto.Cipher

/**
 * Whether credentials and an optional biometric verifier exist.
 *
 * @property pinLength zero before setup, otherwise four or six.
 * @property biometricEnabled a biometric verifier has been enrolled.
 * @property retryAfterSeconds remaining PIN wait.
 * @property recoveryRetryAfterSeconds remaining recovery wait.
 */
data class VaultAuthStatus(
    val pinLength: Int = 0,
    val biometricEnabled: Boolean = false,
    val retryAfterSeconds: Long = 0,
    val recoveryRetryAfterSeconds: Long = 0
)

/**
 * A single Android auth-per-use cryptographic operation.
 *
 * @property cipher the instance that must be passed to and returned by Android BiometricPrompt.
 */
class VaultBiometricRequest(val cipher: Cipher) {
    /** Never exposes the operation handle. */
    override fun toString(): String = "VaultBiometricRequest(<redacted>)"
}

/** A recovery credential shown only by the setup or replacement operation that created it. */
class VaultRecoveryCode(val display: String) {
    /** Does not surface the recovery code in diagnostic strings. */
    override fun toString(): String = "VaultRecoveryCode(<redacted>)"
}

/** In-process access gate shared by authentication and document storage. */
interface VaultSession {
    /** Whether an authenticated session is open in this process. */
    val isUnlocked: Boolean

    /** Invalidates the session and pending authentication results. */
    fun lock()
}

/** All calls are main-safe and keep credentials out of logs and navigation state. */
interface VaultAuthRepository {
    /** Reads configured modes and current cooldowns without authenticating. */
    suspend fun status(): AppResult<VaultAuthStatus>

    /** Sets the initial [pin] and returns the first recovery code; cannot replace existing credentials. */
    suspend fun setup(pin: String): AppResult<VaultRecoveryCode>

    /** Validates the [pin] and opens a process-local session on success. */
    suspend fun unlock(pin: String): AppResult<Unit>

    /** Consumes [code] and atomically sets [newPin], invalidating prior biometrics and issuing a new code. */
    suspend fun recover(code: String, newPin: String): AppResult<VaultRecoveryCode>

    /** Replaces the recovery code after PIN or recovery authentication. */
    suspend fun replaceRecoveryCode(): AppResult<VaultRecoveryCode>

    /** Prepares a biometric unlock, or enrollment when [enroll] is true and PIN access is active. */
    suspend fun beginBiometric(enroll: Boolean): AppResult<VaultBiometricRequest>

    /** Completes a single [request] using the [authenticated] cipher returned by Android. */
    suspend fun finishBiometric(request: VaultBiometricRequest, authenticated: Cipher): AppResult<Unit>

    /** Rejects further callbacks for the cancelled biometric [request]. */
    suspend fun cancelBiometric(request: VaultBiometricRequest)
}
