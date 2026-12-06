/**
 * Immersive mode for the viewer (`feature:viewer`, P6.1).
 *
 * When the user taps the pages to hide the viewer's bars, the status and navigation bars hide too;
 * a swipe from the edge shows them for a moment (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`). They
 * always come back when the viewer leaves the screen. The app is edge-to-edge (`MainActivity`) and
 * the viewer pads its content with the insets *ignoring visibility*, so hiding the bars never
 * shifts the pages.
 */
package com.paperloom.pdf.feature.viewer

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Shows or hides the system bars.
 *
 * @param hidden true to hide the status and navigation bars.
 * @param lightStatusBar true for dark status icons, null to keep the existing appearance.
 */
@Composable
internal fun ImmersiveSystemBars(hidden: Boolean, lightStatusBar: Boolean? = null) {
    val view = LocalView.current
    DisposableEffect(view, hidden, lightStatusBar) {
        // Null in previews (no activity window), where there is nothing to hide.
        val window = if (view.isInEditMode) null else view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousAppearance = controller?.isAppearanceLightStatusBars
        if (lightStatusBar != null) controller?.isAppearanceLightStatusBars = lightStatusBar
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (lightStatusBar != null && controller != null && previousAppearance != null) {
                controller.isAppearanceLightStatusBars = previousAppearance
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** @return the activity behind this context, or null for previews and detached contexts. */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
