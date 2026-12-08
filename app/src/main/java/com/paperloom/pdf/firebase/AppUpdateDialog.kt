/**
 * Animated Remote Config update dialog. A required update cannot be dismissed into the app.
 */
package com.paperloom.pdf.firebase

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Shows required and optional updates for [config].
 *
 * @param openCount number of fresh launches used for optional update cadence.
 * @param onExit closes the activity if the user chooses to leave a required update.
 * @param modifier applied to the dialog card.
 */
@Composable
internal fun AppUpdateDialog(
    config: ReleaseConfig,
    openCount: Long,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val required = config.requiredVersion > 0
    var dismissedVersion by rememberSaveable { mutableIntStateOf(0) }
    val interval = config.optionalOpenInterval
    val optionalDue = openCount > 0 && interval > 0 && openCount % interval == 0L
    if (!required && (!optionalDue || config.recommendedVersion <= dismissedVersion)) return

    val context = LocalContext.current
    var storeError by remember { mutableStateOf(false) }
    val onDismiss: () -> Unit = { if (!required) dismissedVersion = config.recommendedVersion }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = !required, dismissOnClickOutside = !required)
    ) {
        UpdateCard(
            required = required,
            latestVersionName = config.latestVersionName,
            requiredMessage = config.requiredMessage,
            storeError = storeError,
            onUpdate = { storeError = !context.openPlayListing(config.updateUrl) },
            onSecondary = if (required) onExit else onDismiss,
            modifier = modifier
        )
    }
}

@Composable
private fun UpdateCard(
    required: Boolean,
    latestVersionName: String,
    requiredMessage: String,
    storeError: Boolean,
    onUpdate: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = PaperloomTheme.motion
    val spacing = PaperloomTheme.spacing
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered || theme.reduced) 1f else 0f,
        animationSpec = theme.standard(),
        label = "updateDialog"
    )
    Surface(
        modifier = modifier.graphicsLayer {
            alpha = progress
            scaleX = START_SCALE + (1f - START_SCALE) * progress
            scaleY = scaleX
        },
        color = PaperloomTheme.colors.surface,
        shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                text = stringResource(if (required) R.string.update_required_title else R.string.update_optional_title),
                modifier = Modifier.semantics { heading() },
                style = PaperloomTheme.typography.titleLarge,
                color = PaperloomTheme.colors.content
            )
            Text(
                text = updateMessage(required, requiredMessage),
                style = PaperloomTheme.typography.bodyMedium,
                color = PaperloomTheme.colors.content
            )
            if (latestVersionName.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.update_latest_version, latestVersionName),
                    style = PaperloomTheme.typography.labelLarge,
                    color = PaperloomTheme.colors.content
                )
            }
            if (storeError) {
                Text(stringResource(R.string.update_store_error), color = PaperloomTheme.colors.error)
            }
            PrimaryButton(
                text = stringResource(R.string.update_open_store),
                onClick = onUpdate,
                modifier = Modifier.fillMaxWidth()
            )
            AppTextButton(
                text = stringResource(if (required) R.string.update_exit else R.string.update_later),
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun updateMessage(required: Boolean, message: String): String = when {
    required && message.isNotEmpty() -> message
    required -> stringResource(R.string.update_required_body)
    else -> stringResource(R.string.update_optional_body)
}

private fun Context.openPlayListing(configuredUrl: String): Boolean {
    val releaseId = BuildConfig.APPLICATION_ID.removeSuffix(".debug")
    val supplied = configuredUrl.toUri()
    val webListing = supplied.takeIf {
        it.scheme == "https" && it.host == "play.google.com" && it.userInfo == null &&
            it.port in listOf(-1, HTTPS_PORT) && it.path == "/store/apps/details" &&
            it.getQueryParameters("id").singleOrNull() == releaseId
    } ?: "https://play.google.com/store/apps/details?id=$releaseId".toUri()
    val marketListing = webListing.buildUpon().scheme("market").authority("details").path("").build()
    val market = Intent(Intent.ACTION_VIEW, marketListing).setPackage("com.android.vending")
    val browser = Intent(Intent.ACTION_VIEW, webListing)
    return listOf(market, browser).any { intent ->
        try {
            startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

private const val START_SCALE = 0.94f
private const val HTTPS_PORT = 443
