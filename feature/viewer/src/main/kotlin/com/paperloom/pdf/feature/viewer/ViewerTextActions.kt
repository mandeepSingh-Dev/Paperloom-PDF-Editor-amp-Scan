/**
 * Android clipboard and sharing for explicit viewer selection actions (feature:viewer, P15.2).
 */
package com.paperloom.pdf.feature.viewer

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle

/**
 * Delivers selected text from [effect] using the action explicitly chosen by the user.
 * @param context foreground activity context.
 * @return true if the clipboard write or opening the Android chooser succeeded.
 */
internal fun deliverViewerText(context: Context, effect: ViewerEffect.UseSelectedText): Boolean =
    if (effect.share) shareViewerText(context, effect.text) else copyViewerText(context, effect.text)

private fun copyViewerText(context: Context, text: String): Boolean {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
    val clip = ClipData.newPlainText(null, text)
    // Hide document content from the system's clipboard preview (Android 13+).
    clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    clipboard.setPrimaryClip(clip)
    return true
}

private fun shareViewerText(context: Context, text: String): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return try {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.viewer_selection_share_title)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
