/**
 * Canvas-derived introduction to device-bound storage from Settings.
 */
package com.paperloom.pdf.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.R
import com.paperloom.pdf.core.model.vault.VaultStorageStatus
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Introduces private storage and lets the owner prepare its device key.
 *
 * @param status verified readiness, or null while unknown.
 * @param inProgress whether the storage operation is active.
 * @param error catalogue message if storage is unavailable.
 * @param onPrepare explicitly initializes an empty vault.
 * @param onContinue opens credential setup or unlock.
 * @param onDismiss closes the introduction.
 * @param modifier controls the bottom sheet placement.
 */
@Composable
internal fun VaultIntro(
    status: VaultStorageStatus?,
    inProgress: Boolean,
    error: UiMessage?,
    onPrepare: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.vault_intro_title),
        modifier = modifier
    ) {
        VaultIntroContent(status, inProgress, error, onPrepare, onContinue, onDismiss)
    }
}

/** Shows the Canvas feature rows and the current storage setup action. */
@Composable
private fun VaultIntroContent(
    status: VaultStorageStatus?,
    inProgress: Boolean,
    error: UiMessage?,
    onPrepare: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    val typography = PaperloomTheme.typography
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = PaperloomTheme.sizes.welcomeArtwork)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(stringResource(R.string.vault_intro_body), style = typography.bodyMedium)
        VaultFeature(R.string.vault_intro_on_device, R.string.vault_intro_on_device_body, UiR.drawable.ic_tool_protect)
        VaultFeature(R.string.vault_intro_private, R.string.vault_intro_private_body, UiR.drawable.ic_visibility_off)
        VaultFeature(R.string.vault_intro_unlock, R.string.vault_intro_unlock_body, UiR.drawable.ic_tool_protect)
        if (error != null) {
            Text(error.title.asString(), color = colors.error, style = typography.titleSmall)
            Text(error.body.asString(), style = typography.bodyMedium)
        }
    }
    if (status == VaultStorageStatus.Ready) {
        Text(stringResource(R.string.vault_intro_ready), style = typography.titleSmall)
        PrimaryButton(
            text = stringResource(R.string.vault_access_continue),
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        PrimaryButton(
            text = stringResource(R.string.vault_intro_prepare),
            onClick = onPrepare,
            modifier = Modifier.fillMaxWidth(),
            loading = inProgress,
            enabled = !inProgress
        )
        SecondaryButton(
            text = stringResource(R.string.vault_intro_later),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** One feature row with a decorative icon and localized label and detail. */
@Composable
private fun VaultFeature(title: Int, body: Int, icon: Int) {
    val typography = PaperloomTheme.typography
    val colors = PaperloomTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.primary)
        Column {
            Text(stringResource(title), style = typography.titleSmall)
            Text(stringResource(body), style = typography.bodySmall, color = colors.contentMuted)
        }
    }
}

/** The empty vault introduction in both app themes. */
@PreviewLightDark
@Composable
private fun VaultIntroPreview() {
    PaperloomTheme { VaultIntroContent(VaultStorageStatus.NotPrepared, false, null, {}, {}, {}) }
}
