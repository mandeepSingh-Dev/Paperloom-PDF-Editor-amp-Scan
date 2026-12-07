/**
 * Android framework prompt for auth-per-use vault enrollment and unlock.
 */
package com.paperloom.pdf.vault

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.paperloom.pdf.R
import com.paperloom.pdf.core.domain.vault.VaultBiometricRequest

/** Whether the current device can offer a biometric flow. Android also validates per-use authentication. */
@Suppress("DEPRECATION") // Android 10 has only the no-argument capability check.
internal fun Context.canPromptForVaultBiometrics(): Boolean = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
        val manager = getSystemService(BiometricManager::class.java)
        manager?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
        getSystemService(BiometricManager::class.java)?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    }
    else -> packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
}

/**
 * Presents Android authentication for [request] until a result, cancellation or disposal.
 *
 * @param onEvent sends the actual authenticated cipher or cancellation to the repository.
 */
@Composable
internal fun VaultBiometricPrompt(request: VaultBiometricRequest, onEvent: (VaultAccessEvent) -> Unit) {
    val context = LocalContext.current
    val currentEvent by rememberUpdatedState(onEvent)
    val title = stringResource(R.string.vault_bio_prompt)
    val cancel = stringResource(R.string.vault_bio_cancel)
    DisposableEffect(request, context) {
        val signal = CancellationSignal()
        val executor = ContextCompat.getMainExecutor(context)
        val builder = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setNegativeButton(cancel, executor) { _, _ ->
                currentEvent(VaultAccessEvent.CancelBiometric(request, showError = false))
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        }
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val cipher = result.cryptoObject?.cipher
                if (cipher != null) currentEvent(VaultAccessEvent.CompleteBiometric(request, cipher))
                else currentEvent(VaultAccessEvent.CancelBiometric(request, showError = true))
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                currentEvent(VaultAccessEvent.CancelBiometric(request, showError = !cancelled))
            }
        }
        try {
            builder.build().authenticate(BiometricPrompt.CryptoObject(request.cipher), signal, executor, callback)
        } catch (_: IllegalArgumentException) {
            currentEvent(VaultAccessEvent.CancelBiometric(request, showError = true))
        } catch (_: SecurityException) {
            currentEvent(VaultAccessEvent.CancelBiometric(request, showError = true))
        } catch (_: IllegalStateException) {
            currentEvent(VaultAccessEvent.CancelBiometric(request, showError = true))
        }
        onDispose {
            signal.cancel()
            currentEvent(VaultAccessEvent.CancelBiometric(request, showError = false))
        }
    }
}
