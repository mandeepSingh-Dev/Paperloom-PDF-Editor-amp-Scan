/**
 * Window-scoped brightness and wake behaviour for the Reader (feature:viewer, P15.3).
 */
package com.paperloom.pdf.feature.viewer

import android.view.Window
import android.view.WindowManager.LayoutParams
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Applies Reader [brightness] and [keepAwake] while the Viewer destination is resumed.
 * Restores both original window values when a different destination takes over.
 */
@Composable
internal fun ViewerReaderWindow(brightness: Float?, keepAwake: Boolean) {
    val window = LocalContext.current.findActivity()?.window
    LifecycleResumeEffect(window, brightness, keepAwake) {
        val restore = window?.applyReaderOverrides(brightness, keepAwake)
        onPauseOrDispose { restore?.invoke() }
    }
}

/** Gives the front-most Reader sheet window the same settings, including a live slider preview. */
@Composable
internal fun ViewerReaderDialogWindow(brightness: Float?, keepAwake: Boolean) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    DisposableEffect(window, brightness, keepAwake) {
        val restore = window?.applyReaderOverrides(brightness, keepAwake)
        onDispose { restore?.invoke() }
    }
}

private fun Window.applyReaderOverrides(brightness: Float?, keepAwake: Boolean): () -> Unit {
    val previousBrightness = attributes.screenBrightness
    val wasAwake = attributes.flags and LayoutParams.FLAG_KEEP_SCREEN_ON != 0
    val addedWakeFlag = keepAwake && !wasAwake
    if (brightness != null) setReaderBrightness(brightness)
    if (addedWakeFlag) addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
    return {
        if (brightness != null) setReaderBrightness(previousBrightness)
        if (addedWakeFlag) clearFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

private fun Window.setReaderBrightness(value: Float) {
    // Avoid making a window attribute update when the user's override did not change.
    val params = attributes
    if (params.screenBrightness != value) {
        params.screenBrightness = value
        attributes = params
    }
}
