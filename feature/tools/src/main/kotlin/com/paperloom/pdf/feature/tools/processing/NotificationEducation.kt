/** A one-time education sheet before the Android notification permission request. */
package com.paperloom.pdf.feature.tools.processing

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keeps the processing job running while the user decides whether to request notifications. */
@Composable
internal fun NotificationEducation(working: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var show by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(working, prefs) {
        if (working) {
            val seen = withContext(Dispatchers.IO) { prefs.getBoolean(SEEN, false) }
            val granted = context.hasNotifications()
            if (granted && !seen) prefs.markSeen()
            show = !seen && !granted
        }
    }
    if (working && show) {
        val dismiss = {
            prefs.markSeen()
            show = false
        }
        NotificationEducationSheet(dismiss) {
            dismiss()
            if (!context.hasNotifications()) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun NotificationEducationSheet(dismiss: () -> Unit, allow: () -> Unit) {
    AppBottomSheet(onDismissRequest = dismiss, title = stringResource(R.string.batch_e_notify_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
            Text(stringResource(R.string.batch_e_notify_body))
            PrimaryButton(stringResource(R.string.batch_e_notify_allow), allow, modifier = Modifier.fillMaxWidth())
            SecondaryButton(stringResource(R.string.batch_e_notify_later), dismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun Context.hasNotifications(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun SharedPreferences.markSeen() {
    edit().putBoolean(SEEN, true).apply()
}

private const val PREFS = "notification-education"
private const val SEEN = "seen"
