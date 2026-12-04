/**
 * Google's ML Kit Document Scanner, launched from Compose (`feature:tools-create`, P10.3).
 *
 * The scanner is a full-screen Google Play services UI (camera, edge detection, crop, gallery
 * import, its own filters) started from an Activity with an `IntentSender`; it returns one JPEG per
 * page (`file://` URIs in this app's cache). [rememberDocumentScanner] wraps that in an activity
 * result launcher: `scan(pageLimit)` opens it, and exactly one callback reports the outcome —
 * pages, cancelled, or unavailable. "Unavailable" covers phones without Google Play services, a
 * scanner module that can't be downloaded, or no Activity; Scan maps it to the catalogue's E60
 * "Scanner unavailable" (ADR-006). Nothing is logged (the URIs are user data, ADR-007).
 *
 * This is platform glue only (like the file picker's launchers); what to do with the pages is the
 * Scan ViewModel's job.
 */
package com.paperloom.pdf.feature.tools.create.common

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.IntentSender
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

/**
 * Opens the scanner.
 *
 * @property launch starts a scan of at most `pageLimit` pages.
 */
@Stable
class DocumentScannerLauncher internal constructor(private val launch: (Int) -> Unit) {
    /** Opens Google's scanner for up to [pageLimit] pages (at least 1). */
    fun scan(pageLimit: Int) = launch(pageLimit.coerceAtLeast(1))
}

/**
 * Remembers a scanner launcher.
 *
 * @param onPages the user finished with at least one page: the pages' JPEG URIs in order.
 * @param onCancelled the user closed the scanner without pages.
 * @param onUnavailable the scanner can't run here (no Play services, module download failed).
 * @return the launcher; call [DocumentScannerLauncher.scan] from a click or a one-off effect.
 */
@Composable
internal fun rememberDocumentScanner(
    onPages: (List<String>) -> Unit,
    onCancelled: () -> Unit,
    onUnavailable: () -> Unit
): DocumentScannerLauncher {
    val context = LocalContext.current
    val currentOnPages by rememberUpdatedState(onPages)
    val currentOnCancelled by rememberUpdatedState(onCancelled)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val pages = if (result.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                ?.pages.orEmpty()
                .map { it.imageUri.toString() }
        } else {
            emptyList()
        }
        if (pages.isEmpty()) currentOnCancelled() else currentOnPages(pages)
    }
    return remember(context, launcher) {
        DocumentScannerLauncher { pageLimit ->
            val activity = context.findActivity()
            if (activity == null) {
                currentOnUnavailable()
                return@DocumentScannerLauncher
            }
            val options = GmsDocumentScannerOptions.Builder()
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .setGalleryImportAllowed(true)
                .setPageLimit(pageLimit)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()
            GmsDocumentScanning.getClient(options)
                .getStartScanIntent(activity)
                .addOnSuccessListener { sender ->
                    try {
                        launcher.launch(IntentSenderRequest.Builder(sender).build())
                    } catch (_: ActivityNotFoundException) {
                        currentOnUnavailable()
                    } catch (_: IntentSender.SendIntentException) {
                        currentOnUnavailable()
                    }
                }
                // Any failure here means the scanner can't start (Play services missing / too old,
                // module not downloadable); the exception text is never shown (ADR-006).
                .addOnFailureListener { currentOnUnavailable() }
        }
    }
}

/** The Activity behind this context (Compose's context is usually a wrapper around it). */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
