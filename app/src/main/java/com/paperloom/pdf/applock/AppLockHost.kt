/** Splash-to-app security boundary for the Paperloom activity. */
package com.paperloom.pdf.applock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.firstrun.StartupSplash

/** App lock state and callbacks available only under the activity gate. */
internal data class AppLockControls(val state: AppLockState, val actions: AppLockActions)

/** Supplies the activity's single security session to Settings and its App lock screen. */
internal val LocalAppLock = compositionLocalOf<AppLockControls?> { null }

/** Composes protected content only after policy is loaded and entry is authorized. */
@Composable
internal fun AppLockHost(
    model: AppLockViewModel,
    onExit: () -> Unit,
    onGateComposed: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    val actions = rememberAppLockActions(model)
    val saved = rememberSaveableStateHolder()
    val gateVisible = state.policy == null || state.locked
    SideEffect { onGateComposed(gateVisible) }
    if (!gateVisible) {
        CompositionLocalProvider(LocalAppLock provides AppLockControls(state, actions)) {
            saved.SaveableStateProvider("protected-app", content)
        }
    } else {
        BackHandler(onBack = onExit)
        if (state.policy == null && state.error == null) {
            StartupSplash(modifier)
        } else {
            AppLockGate(state, actions, model::load, modifier)
        }
    }
}

@Composable
private fun AppLockGate(
    state: AppLockState,
    actions: AppLockActions,
    retry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.app_lock_title), style = PaperloomTheme.typography.headlineMedium)
            AppLockErrorText(state.error)
            val policy = state.policy
            if (policy != null) {
                AppLockButtons(policy, state, actions)
            } else {
                PrimaryButton(stringResource(R.string.vault_access_retry), retry)
            }
        }
    }
}

@Composable
private fun AppLockButtons(policy: AppLockPolicy, state: AppLockState, actions: AppLockActions) {
    val useBiometrics = policy.biometrics && actions.canUseBiometrics
    val available = state.request == null
    val label = if (useBiometrics) R.string.app_lock_biometric_unlock else R.string.app_lock_device_unlock
    Text(stringResource(R.string.app_lock_locked_message))
    PrimaryButton(
        text = stringResource(label),
        onClick = { actions.authenticate(AppLockRequest.Unlock, useBiometrics) },
        enabled = available,
        modifier = Modifier.fillMaxWidth()
    )
    if (useBiometrics) {
        SecondaryButton(
            text = stringResource(R.string.app_lock_device_unlock),
            onClick = { actions.authenticate(AppLockRequest.Unlock, false) },
            enabled = available,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.error == AppLockError.NoCredential) {
        SecondaryButton(stringResource(R.string.app_lock_device_settings), actions.openSecurity)
    }
}

/** Displays a localized policy or authentication failure without platform details. */
@Composable
internal fun AppLockErrorText(error: AppLockError?) {
    val label = when (error) {
        AppLockError.Read -> R.string.app_lock_read_error
        AppLockError.Save -> R.string.app_lock_save_error
        AppLockError.Authentication -> R.string.app_lock_auth_error
        AppLockError.NoCredential -> R.string.app_lock_no_credential
        null -> return
    }
    Text(stringResource(label), color = PaperloomTheme.colors.error)
}
