/**
 * System bar contrast for full-screen Compose dialogs (core:ui, P15.4).
 */
package com.paperloom.pdf.core.ui.system

import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsetsController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Matches a full-screen dialog's status and navigation icons to the active Paperloom theme.
 * Place this inside the dialog so it updates the dialog window instead of the activity.
 */
@Composable
fun PaperloomDialogBars() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window
    val lightBackground = !PaperloomTheme.colors.isDark
    LaunchedEffect(window, lightBackground) {
        window?.applyPaperloomBarContrast(lightBackground)
    }
}

private fun Window.applyPaperloomBarContrast(lightBackground: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        insetsController?.setSystemBarsAppearance(if (lightBackground) mask else 0, mask)
    } else {
        decorView.applyLegacyBarContrast(lightBackground)
    }
}

@Suppress("DEPRECATION")
private fun View.applyLegacyBarContrast(lightBackground: Boolean) {
    // Android 9 and 10 expose the icon appearance on the decor view.
    val mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    val retained = systemUiVisibility and mask.inv()
    systemUiVisibility = if (lightBackground) retained or mask else retained
}
