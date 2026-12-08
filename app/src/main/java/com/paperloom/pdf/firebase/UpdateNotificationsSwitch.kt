/**
 * Settings control for the public Paperloom updates topic and Android notification permission.
 */
package com.paperloom.pdf.firebase

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppSwitch

/**
 * Offers optional update notifications. Consent is persisted only after Android grants permission.
 *
 * @param checked current saved choice.
 * @param enabled whether settings can accept a write.
 * @param onCheckedChange persists the new choice.
 */
@Composable
internal fun UpdateNotificationsSwitch(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onCheckedChange(true)
    }
    AppSwitch(
        checked = checked,
        onCheckedChange = { wanted ->
            if (wanted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                request.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onCheckedChange(wanted)
            }
        },
        label = stringResource(R.string.settings_update_notifications),
        description = stringResource(R.string.settings_update_notifications_description),
        modifier = modifier,
        enabled = enabled
    )
}
