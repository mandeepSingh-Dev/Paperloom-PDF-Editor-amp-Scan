/**
 * Device-local vault credentials, throttled attempts, and biometric challenges.
 */
package com.paperloom.pdf.core.data.vault

import android.content.Context
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.UserNotAuthenticatedException
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ThrowableMapper
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.vault.VaultAuthRepository
import com.paperloom.pdf.core.domain.vault.VaultAuthStatus
import com.paperloom.pdf.core.domain.vault.VaultBiometricRequest
import com.paperloom.pdf.core.domain.vault.VaultRecoveryCode
import com.paperloom.pdf.core.domain.vault.VaultRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Serializes authentication and commits all factor state as one encrypted record.
 *
 * @param context provides the vault's private no-backup location.
 * @param vault prepares underlying encrypted storage for first setup.
 * @param session process-local access gate.
 * @param clock provides boot-aware retry deadlines.
 * @param dispatchers moves key and file operations away from Compose.
 */
@Singleton
internal class DeviceVaultAuthRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val vault: VaultRepository,
    private val session: VaultAccessSession,
    private val clock: VaultClock,
    private val dispatchers: DispatcherProvider
) : VaultAuthRepository {
    private val credentials = VaultCredentialFile(File(context.noBackupFilesDir, "vault"))
    private val random = SecureRandom()
    private val mutex = Mutex()
    private var pending: PendingBiometric? = null

    /** Reads current modes and the persisted retry deadlines. */
    override suspend fun status(): AppResult<VaultAuthStatus> = operation {
        val now = clock.now()
        val stored = readCurrent(now) ?: return@operation AppResult.Success(VaultAuthStatus())
        AppResult.Success(
            VaultAuthStatus(
                pinLength = stored.pinLength,
                biometricEnabled = stored.biometric != null,
                retryAfterSeconds = stored.pinWait.secondsLeft(now),
                recoveryRetryAfterSeconds = stored.recoveryWait.secondsLeft(now)
            )
        )
    }

    /** Creates the first credential set; an existing PIN is never overwritten by setup. */
    override suspend fun setup(pin: String): AppResult<VaultRecoveryCode> = operation {
        val ticket = session.ticket()
        if (!validVaultPin(pin) || credentials.read() != null) return@operation failure()
        vault.prepare().flatMap { changePin(pin, ticket) }
    }

    /** Validates the PIN and records failures before returning to the screen. */
    override suspend fun unlock(pin: String): AppResult<Unit> = operation {
        val ticket = session.ticket()
        val now = clock.now()
        val stored = readCurrent(now) ?: return@operation failure()
        val wait = stored.pinWait.secondsLeft(now)
        if (wait > 0) return@operation AppResult.Failure(AppError.LockedOut(wait))
        val valid = validVaultPin(pin) && pin.length == stored.pinLength && stored.verifier.matches(pin)
        if (!valid) {
            val failed = stored.pinWait.failed(clock.now())
            withContext(NonCancellable) { credentials.write(stored.copy(pinWait = failed)) }
            return@operation retryFailure(failed, AppError.WrongPin(failed.attemptsLeft))
        }
        credentials.write(stored.copy(pinWait = VaultThrottle()))
        pending = null
        openSession(ticket, UnlockMethod.Credential)
    }

    /** Replaces the PIN only after verifying and consuming the current recovery code. */
    override suspend fun recover(code: String, newPin: String): AppResult<VaultRecoveryCode> = operation {
        val ticket = session.ticket()
        if (!validVaultPin(newPin)) return@operation failure()
        val now = clock.now()
        val stored = readCurrent(now) ?: return@operation failure()
        val wait = stored.recoveryWait.secondsLeft(now)
        if (wait > 0) return@operation AppResult.Failure(AppError.LockedOut(wait))
        if (!recoveryMatches(code, stored.recoveryDigest)) {
            val failed = stored.recoveryWait.failed(clock.now())
            withContext(NonCancellable) { credentials.write(stored.copy(recoveryWait = failed)) }
            return@operation retryFailure(failed, AppError.InvalidRecoveryCode)
        }
        changePin(newPin, ticket)
    }

    /** Rotates recovery after a PIN or recovery authentication. */
    override suspend fun replaceRecoveryCode(): AppResult<VaultRecoveryCode> = operation {
        val ticket = session.ticket()
        if (!session.canChange(ticket)) return@operation AppResult.Failure(AppError.VaultLocked)
        val stored = credentials.read() ?: return@operation failure()
        val recovery = newVaultRecovery(random)
        if (!session.canChange(ticket)) return@operation AppResult.Failure(AppError.VaultLocked)
        credentials.write(stored.copy(recoveryDigest = recovery.digest, recoveryWait = VaultThrottle()))
        AppResult.Success(recovery.code)
    }

    /** Opens exactly one pending Keystore operation for the system prompt. */
    override suspend fun beginBiometric(enroll: Boolean): AppResult<VaultBiometricRequest> = operation {
        pending = null
        val ticket = session.ticket()
        val stored = credentials.read() ?: return@operation failure()
        val cipher = if (enroll) {
            if (!session.canChange(ticket)) return@operation AppResult.Failure(AppError.VaultLocked)
            VaultBiometricKey.enrollment()
        } else {
            VaultBiometricKey.unlock(stored.biometric ?: return@operation failure())
        }
        val request = VaultBiometricRequest(cipher)
        pending = PendingBiometric(request, ticket, enroll)
        AppResult.Success(request)
    }

    /** Finishes the exact cryptographic operation supplied to Android's prompt. */
    override suspend fun finishBiometric(
        request: VaultBiometricRequest,
        authenticated: Cipher
    ): AppResult<Unit> = operation {
        val challenge = pending?.takeIf { it.request === request } ?: return@operation failure()
        pending = null
        if (request.cipher !== authenticated || session.ticket() != challenge.ticket) {
            return@operation AppResult.Failure(AppError.VaultLocked)
        }
        val stored = credentials.read() ?: return@operation failure()
        if (challenge.enroll) {
            if (!session.canChange(challenge.ticket)) return@operation AppResult.Failure(AppError.VaultLocked)
            val proof = VaultBiometricKey.finishEnrollment(authenticated)
            credentials.write(stored.copy(biometric = proof))
            AppResult.Success(Unit)
        } else {
            val proof = stored.biometric ?: return@operation failure()
            if (!VaultBiometricKey.finishUnlock(authenticated, proof)) return@operation failure()
            credentials.write(stored.copy(pinWait = VaultThrottle()))
            openSession(challenge.ticket, UnlockMethod.Biometric)
        }
    }

    /** Drops this biometric [request] unless it has already been replaced. */
    override suspend fun cancelBiometric(request: VaultBiometricRequest) {
        mutex.withLock { if (pending?.request === request) pending = null }
    }

    /** Handles crypto and atomic IO on the vault dispatcher under one mutex. */
    private suspend fun <T> operation(block: suspend () -> AppResult<T>): AppResult<T> =
        withContext(dispatchers.io) {
            mutex.withLock { runCatchingApp(AuthErrors, block).flatMap { it } }
        }

    /** Re-arms a wait after reboot, and commits its expiry without erasing the failure count. */
    private suspend fun readCurrent(now: VaultTime): VaultCredentials? {
        val stored = credentials.read() ?: return null
        val pin = stored.pinWait.currentAt(now)
        val recovery = stored.recoveryWait.currentAt(now)
        if (pin == stored.pinWait && recovery == stored.recoveryWait) return stored
        return stored.copy(pinWait = pin, recoveryWait = recovery).also { credentials.write(it) }
    }

    /** Atomically replaces the PIN verifier, the code and the biometric proof. */
    private suspend fun changePin(pin: String, ticket: Long): AppResult<VaultRecoveryCode> {
        val verifier = deriveVaultPin(pin, random)
        val recovery = newVaultRecovery(random)
        if (session.ticket() != ticket) return AppResult.Failure(AppError.VaultLocked)
        credentials.write(VaultCredentials(pin.length, verifier, recovery.digest))
        pending = null
        // Setup/recovery still return the new code even if the app locked during the atomic write.
        session.open(ticket, UnlockMethod.Credential)
        return AppResult.Success(recovery.code)
    }

    /** Preserves the lock if an earlier authentication returns after the session was invalidated. */
    private fun openSession(ticket: Long, method: UnlockMethod): AppResult<Unit> =
        if (session.open(ticket, method)) AppResult.Success(Unit) else AppResult.Failure(AppError.VaultLocked)

    /** Returns the currently applicable cooldown or factor-specific [error]. */
    private fun retryFailure(wait: VaultThrottle, error: AppError): AppResult.Failure {
        val seconds = wait.secondsLeft(clock.now())
        return AppResult.Failure(if (seconds > 0) AppError.LockedOut(seconds) else error)
    }
}

/** Latest biometric cipher and the session generation it belongs to. */
private class PendingBiometric(val request: VaultBiometricRequest, val ticket: Long, val enroll: Boolean)

/** Redacts private details by mapping only error types. */
private object AuthErrors : ThrowableMapper {
    override fun map(throwable: Throwable): AppError = when (throwable) {
        is KeyPermanentlyInvalidatedException, is VaultKeyUnavailable -> AppError.KeyInvalidated(throwable)
        is UserNotAuthenticatedException -> AppError.VaultLocked
        is GeneralSecurityException -> AppError.AccessDenied(throwable)
        else -> WriteThrowableMapper.map(throwable)
    }
}

private fun failure() = AppResult.Failure(AppError.ToolFailed())
