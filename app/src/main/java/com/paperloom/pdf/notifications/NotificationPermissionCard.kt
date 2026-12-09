/**
 * Home and Settings surfaces for Android notification permission.
 */
package com.paperloom.pdf.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Renders the notification permission dialog on Home or sticky card in Settings.
 *
 * @param inSettings whether to render as a settings card or dialog.
 * @param modifier applied to the component.
 */
@Composable
internal fun NotificationPermissionCard(inSettings: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val manager = remember(context) { NotificationManagerCompat.from(context) }
    var allowed by remember(manager) { mutableStateOf(manager.areNotificationsEnabled()) }
    val history = remember(context) { context.getSharedPreferences(PERMISSION_HISTORY, Context.MODE_PRIVATE) }
    var dialogDismissed by remember(history) {
        mutableStateOf(history.getBoolean(HOME_EXPLANATION_DISMISSED, false))
    }
    val permission = Manifest.permission.POST_NOTIFICATIONS
    var fallBackIfBlocked by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val checkFallback = fallBackIfBlocked
        fallBackIfBlocked = false
        history.edit { putBoolean(REQUESTED_NOTIFICATIONS, true) }
        allowed = manager.areNotificationsEnabled()
        if (checkFallback && !granted && !allowed &&
            activity?.shouldShowRequestPermissionRationale(permission) == false
        ) {
            context.openNotificationSettings()
        }
    }
    LifecycleResumeEffect(manager) {
        allowed = manager.areNotificationsEnabled()
        onPauseOrDispose { }
    }

    if (!allowed) {
        val onAction: () -> Unit = {
            val shouldExplain = activity?.shouldShowRequestPermissionRationale(permission) == true
            val canRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED &&
                (!history.getBoolean(REQUESTED_NOTIFICATIONS, false) || shouldExplain)
            if (canRequest) {
                // An earlier request elsewhere in the app may have exhausted Android's prompt.
                fallBackIfBlocked = inSettings && !shouldExplain
                request.launch(permission)
            } else {
                context.openNotificationSettings()
            }
        }

        if (inSettings) {
            NotificationCardContent(modifier, onAction)
        } else if (!dialogDismissed) {
            Dialog(onDismissRequest = { dialogDismissed = true }) {
                NotificationDialogContent(
                    onAllow = {
                        dialogDismissed = true
                        onAction()
                    },
                    onDismiss = {
                        history.edit { putBoolean(HOME_EXPLANATION_DISMISSED, true) }
                        dialogDismissed = true
                    },
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun NotificationCardContent(
    modifier: Modifier = Modifier,
    onAllow: () -> Unit
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    ) {
        Column(
            modifier = Modifier.padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Text(
                text = stringResource(R.string.notification_permission_title),
                style = PaperloomTheme.typography.titleMedium,
                color = colors.content
            )
            Text(
                text = stringResource(R.string.notification_permission_body),
                style = PaperloomTheme.typography.bodyMedium,
                color = colors.contentMuted
            )
            PrimaryButton(
                text = stringResource(R.string.notification_permission_title),
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NotificationDialogContent(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                text = stringResource(R.string.notification_permission_title),
                style = PaperloomTheme.typography.titleLarge,
                color = colors.content
            )
            Text(
                text = stringResource(R.string.notification_permission_body),
                style = PaperloomTheme.typography.bodyMedium,
                color = colors.content
            )
            PrimaryButton(
                text = stringResource(R.string.notification_permission_title),
                onClick = onAllow,
                modifier = Modifier.fillMaxWidth()
            )
            AppTextButton(
                text = stringResource(R.string.vault_intro_later),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

private const val PERMISSION_HISTORY = "notification_permission_prompt"
private const val REQUESTED_NOTIFICATIONS = "requested_notifications"
private const val HOME_EXPLANATION_DISMISSED = "home_explanation_dismissed"
