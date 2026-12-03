/**
 * The "Report" error action (`core:ui`, P6.6, ADR-006 rule 6, ADR-007).
 *
 * Any screen whose `ErrorView` offers `UiAction.Report` sends an effect, and its composable calls
 * [shareErrorReport]. That opens the system share sheet with a short plain-text report the user can
 * send by e-mail or chat: error code, app version, device model and Android version. **Never the
 * file, its name, URI or contents, and no stack trace** (ADR-007); the code alone tells support
 * which catalogue entry was hit. Shared here because every feature will offer Report.
 */
package com.paperloom.pdf.core.ui.error

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.ui.R

/**
 * Opens the share sheet with an error report for [code].
 *
 * @param context an Activity context (Compose's `LocalContext`).
 * @param code the catalogue code of the error being reported.
 * @return false when no app can receive the report (the caller may show a snackbar).
 */
fun shareErrorReport(context: Context, code: ErrorCode): Boolean {
    val body = context.getString(
        R.string.error_report_body,
        code.id,
        appVersion(context),
        "${Build.MANUFACTURER} ${Build.MODEL}",
        Build.VERSION.RELEASE,
        Build.VERSION.SDK_INT
    )
    val send = Intent(Intent.ACTION_SEND).apply {
        type = REPORT_MIME_TYPE
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.error_report_subject, code.id))
        putExtra(Intent.EXTRA_TEXT, body)
    }
    return try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.error_report_chooser)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** "1.0 (1)" from the installed package; "?" if the package manager can't answer. */
private fun appVersion(context: Context): String = try {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        // The int overload is deprecated on Android 13+, but the only one before it.
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    "${info.versionName} (${info.longVersionCode})"
} catch (_: PackageManager.NameNotFoundException) {
    UNKNOWN_VERSION
}

/** Plain text, so any mail or chat app can take it. */
private const val REPORT_MIME_TYPE = "text/plain"

/** Shown when the version can't be read (should never happen for our own package). */
private const val UNKNOWN_VERSION = "?"
