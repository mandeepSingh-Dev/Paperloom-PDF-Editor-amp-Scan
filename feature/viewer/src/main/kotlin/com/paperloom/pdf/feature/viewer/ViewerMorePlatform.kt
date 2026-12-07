/**
 * Explicitly confirmed web/clipboard actions for Viewer (feature:viewer, P15.7).
 */
package com.paperloom.pdf.feature.viewer

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle

/** @return whether copying or opening the confirmed link succeeded. */
internal fun runViewerLinkAction(context: Context, effect: ViewerMoreEffect.Link): Boolean {
    val address = effect.link.address
    val safe = validatedViewerLink(address) ?: return false
    return try {
        if (effect.copy) {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            val clip = ClipData.newPlainText(null, address)
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
            clipboard?.setPrimaryClip(clip)
            clipboard != null
        } else {
            val uri = Uri.parse(safe.address)
            val intent = if (safe.email) Intent(Intent.ACTION_SENDTO, uri)
            else Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
            context.startActivity(intent)
            true
        }
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
