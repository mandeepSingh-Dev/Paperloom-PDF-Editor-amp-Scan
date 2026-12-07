/**
 * Settings choices and confirmations (:app). Reuses the shared sheets, option cards and alert dialogs.
 */
package com.paperloom.pdf.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.R
import com.paperloom.pdf.core.model.settings.AppSettings
import com.paperloom.pdf.core.model.settings.SaveLocation
import com.paperloom.pdf.core.model.settings.ThemeMode
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Renders the active panel or catalogue error.
 *
 * @param state current dialog and preference values.
 * @param onEvent dispatches choices and confirmation.
 * @param modifier applied to the active panel.
 */
@Composable
internal fun SettingsDialogs(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenVault: () -> Unit
) {
    val dismiss = { onEvent(SettingsEvent.Dismiss) }
    val settings = state.settings ?: AppSettings()
    when (val panel = state.panel) {
        SettingsPanel.Appearance -> SettingsChoiceSheet(
            title = R.string.settings_appearance,
            choices = ThemeMode.entries,
            selected = settings.themeMode,
            label = { it.labelRes },
            onSelect = { onEvent(SettingsEvent.Theme(it)) },
            onDismiss = dismiss,
            modifier = modifier
        )

        SettingsPanel.SaveLocation -> SettingsChoiceSheet(
            title = R.string.settings_save_location,
            choices = SaveLocation.entries,
            selected = settings.saveLocation,
            label = { it.labelRes },
            onSelect = { onEvent(SettingsEvent.Destination(it)) },
            onDismiss = dismiss,
            modifier = modifier
        )

        SettingsPanel.Cache -> AppDialog(
            title = stringResource(R.string.settings_clear_cache),
            body = stringResource(R.string.settings_cache_body),
            confirmText = stringResource(R.string.settings_clear_cache),
            dismissText = stringResource(android.R.string.cancel),
            onConfirm = { onEvent(SettingsEvent.ClearCache) },
            onDismissRequest = dismiss,
            modifier = modifier
        )

        SettingsPanel.Vault -> VaultIntro(
            status = state.vaultStatus,
            inProgress = state.busy,
            error = state.error,
            onPrepare = { onEvent(SettingsEvent.PrepareVault) },
            onContinue = onOpenVault,
            onDismiss = dismiss,
            modifier = modifier
        )

        null -> state.error?.let {
            AppDialog(message = it, onAction = { dismiss() }, onDismissRequest = dismiss, modifier = modifier)
        }

        else -> SettingsInfo(panel, dismiss, modifier)
    }
}

@Composable
private fun <T> SettingsChoiceSheet(
    title: Int,
    choices: List<T>,
    selected: T,
    label: (T) -> Int,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    AppBottomSheet(onDismissRequest = onDismiss, modifier = modifier, title = stringResource(title)) {
        Column(
            modifier = Modifier.heightIn(max = PaperloomTheme.sizes.welcomeArtwork)
                .verticalScroll(rememberScrollState()).padding(vertical = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            choices.forEach { choice ->
                OptionCard(
                    title = stringResource(label(choice)),
                    description = null,
                    selected = choice == selected,
                    onClick = { onSelect(choice) }
                )
            }
        }
    }
}

@Composable
private fun SettingsInfo(panel: SettingsPanel, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val (title, body) = when (panel) {
        SettingsPanel.Language -> R.string.settings_language to R.string.settings_language_body
        SettingsPanel.AppLock -> R.string.settings_app_lock to R.string.settings_app_lock_body
        SettingsPanel.Help -> R.string.settings_faq to R.string.settings_help_body
        else -> R.string.settings_pro to R.string.settings_pro_pending
    }
    AppDialog(
        title = stringResource(title),
        body = stringResource(body),
        confirmText = stringResource(android.R.string.ok),
        onConfirm = onDismiss,
        onDismissRequest = onDismiss,
        modifier = modifier
    )
}
