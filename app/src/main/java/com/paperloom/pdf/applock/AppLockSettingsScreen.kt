/** Settings destination for the Paperloom entry lock and Recents privacy. */
package com.paperloom.pdf.applock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.serialization.Serializable

/** Opens the App lock preferences from the Privacy group. */
@Serializable
internal data object AppLockSettingsRoute

/** Displays the device authentication policy and app privacy controls. */
@Composable
internal fun AppLockSettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val controls = LocalAppLock.current ?: return
    val state = controls.state
    val policy = state.policy ?: return
    val actions = controls.actions
    val editable = !state.busy && state.request == null
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier,
        containerColor = PaperloomTheme.colors.background,
        topBar = { AppTopBar(stringResource(R.string.app_lock_title), onBack = onBack) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            LockSwitch(R.string.app_lock_enable, policy.enabled, editable) {
                val request = if (policy.enabled) AppLockRequest.Disable else AppLockRequest.Enable
                actions.authenticate(request, false)
            }
            Text(stringResource(R.string.app_lock_enable_summary))
            LockSwitch(
                R.string.app_lock_biometric_preference, policy.biometrics,
                editable && policy.enabled && actions.canUseBiometrics
            ) { actions.edit(policy.copy(biometrics = it)) }
            LockSwitch(R.string.app_lock_hide_recents, policy.hideRecents, editable) {
                actions.edit(policy.copy(hideRecents = it))
            }
            LockDelays(policy, editable && policy.enabled, actions.edit)
            SecondaryButton(stringResource(R.string.app_lock_device_settings), actions.openSecurity)
            Text(stringResource(R.string.app_lock_recovery_help))
            AppLockErrorText(state.error)
        }
    }
}

@Composable
private fun LockSwitch(label: Int, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Row(
        Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun LockDelays(policy: AppLockPolicy, enabled: Boolean, edit: (AppLockPolicy) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Column(Modifier.selectableGroup()) {
        Text(stringResource(R.string.app_lock_after), style = PaperloomTheme.typography.titleMedium)
        for (delay in AppLockDelay.entries) {
            val selected = delay == policy.delay
            Row(
                Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget).selectable(
                    selected, enabled = enabled, role = Role.RadioButton, onClick = { edit(policy.copy(delay = delay)) }
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                RadioButton(selected, onClick = null, enabled = enabled)
                Text(stringResource(delay.label()))
            }
        }
    }
}

private fun AppLockDelay.label(): Int = when (this) {
    AppLockDelay.Immediate -> R.string.app_lock_immediate
    AppLockDelay.OneMinute -> R.string.app_lock_one_minute
    AppLockDelay.FiveMinutes -> R.string.app_lock_five_minutes
    AppLockDelay.FifteenMinutes -> R.string.app_lock_fifteen_minutes
}
