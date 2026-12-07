/** Android authentication bridge for the whole-app lock. */
package com.paperloom.pdf.applock

import android.app.Activity
import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.paperloom.pdf.R
import com.paperloom.pdf.vault.canPromptForVaultBiometrics

/** Commands shared by the root gate and App lock settings. */
internal class AppLockActions(
    val authenticate: (AppLockRequest, Boolean) -> Unit,
    val edit: (AppLockPolicy) -> Unit,
    val openSecurity: () -> Unit,
    val canUseBiometrics: Boolean
)

/** Keeps the credential result registered while either protected screen is composed. */
@Composable
internal fun rememberAppLockActions(model: AppLockViewModel): AppLockActions {
    val context = LocalContext.current
    var biometricRequest by remember { mutableStateOf<AppLockRequest?>(null) }
    val credentials = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val request = model.state.value.request
        if (request != null) model.finish(request, result.resultCode == Activity.RESULT_OK)
    }
    biometricRequest?.let { request ->
        DeviceBiometricPrompt(request) { success, error ->
            biometricRequest = null
            model.finish(request, success, error)
        }
    }
    val canUseBiometrics = context.canPromptForVaultBiometrics()
    return AppLockActions(
        authenticate = { request, preferBiometrics ->
            if (model.begin(request)) {
                val intent = context.deviceCredentialIntent()
                when {
                    intent == null -> model.finish(request, false, AppLockError.NoCredential)
                    preferBiometrics && canUseBiometrics -> biometricRequest = request
                    else -> try {
                        credentials.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        model.finish(request, false, AppLockError.Authentication)
                    } catch (_: SecurityException) {
                        model.finish(request, false, AppLockError.Authentication)
                    }
                }
            }
        },
        edit = model::updatePolicy,
        openSecurity = {
            try {
                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                // Some managed devices omit the settings activity. The lock remains in place.
            }
        },
        canUseBiometrics = canUseBiometrics
    )
}

@Suppress("DEPRECATION") // Standalone credential-only Android prompt, including API 28 and 29.
private fun Context.deviceCredentialIntent() =
    getSystemService(KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent(
        getString(R.string.app_lock_title), getString(R.string.app_lock_device_prompt)
    )

/** Uses Android's biometric prompt and keeps cancellation scoped to one attempt. */
@Composable
private fun DeviceBiometricPrompt(request: AppLockRequest, result: (Boolean, AppLockError?) -> Unit) {
    val context = LocalContext.current
    val currentResult by rememberUpdatedState(result)
    DisposableEffect(request, context) {
        val signal = CancellationSignal()
        var active = true
        fun complete(success: Boolean, error: AppLockError? = null) {
            if (active) {
                active = false
                currentResult(success, error)
            }
        }
        val executor = ContextCompat.getMainExecutor(context)
        val builder = BiometricPrompt.Builder(context)
            .setTitle(context.getString(R.string.app_lock_title))
            .setNegativeButton(context.getString(android.R.string.cancel), executor) { _, _ ->
                complete(false)
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        }
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                complete(true)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (!active) return
                val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                complete(false, if (cancelled) null else AppLockError.Authentication)
            }
        }
        try {
            builder.build().authenticate(signal, executor, callback)
        } catch (_: IllegalArgumentException) {
            complete(false, AppLockError.Authentication)
        } catch (_: IllegalStateException) {
            complete(false, AppLockError.Authentication)
        } catch (_: SecurityException) {
            complete(false, AppLockError.Authentication)
        }
        onDispose {
            complete(false)
            signal.cancel()
        }
    }
}
