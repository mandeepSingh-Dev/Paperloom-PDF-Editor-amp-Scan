/**
 * System share sheet and print framework calls for one PDF (`core:ui`, system helpers, P7.6).
 *
 * Screens turn their `Share` / `Print` effects into these calls (the tool Result screen in
 * `feature:tools`; the Files tab still has its own copies from P5.2). No file work happens here:
 * the URI to share comes from `FileRepository.shareableUri`, and printing streams through the
 * `write` function the ViewModel hands over (the repository copies on IO).
 */
package com.paperloom.pdf.core.ui.system

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintManager
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.ui.R
import java.io.OutputStream
import kotlinx.coroutines.CoroutineScope

/** MIME type of every shared or printed PDF. */
const val PDF_MIME_TYPE: String = "application/pdf"

/** MIME type of a shared ZIP (Split's "one ZIP" output, P8.3). */
const val ZIP_MIME_TYPE: String = "application/zip"

/**
 * Opens the system share sheet for one PDF. The read grant travels with the intent and its
 * ClipData (the chooser needs the ClipData to pass the grant on).
 *
 * @param context an Activity context (Compose's `LocalContext`).
 * @param uri a URI other apps may read: a `FileProvider` or `content://` URI from
 *   `FileRepository.shareableUri`. Never logged.
 * @param onNoApp called with a localised message when nothing on the phone can receive a PDF.
 * @param mimeType the file's type: [PDF_MIME_TYPE] (default) or [ZIP_MIME_TYPE] for a ZIP output (P8.3).
 */
fun sharePdf(context: Context, uri: String, onNoApp: (String) -> Unit, mimeType: String = PDF_MIME_TYPE) {
    // Uri.parse: core:ui has no core-ktx dependency for `toUri()`.
    val contentUri = Uri.parse(uri)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, contentUri)
        clipData = ClipData.newRawUri(null, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.share_pdf_title)))
    } catch (_: ActivityNotFoundException) {
        onNoApp(context.getString(R.string.share_pdf_none))
    }
}

/**
 * Starts a print job for one PDF through [PdfPrintAdapter].
 *
 * @param context an Activity context (the print dialog needs one).
 * @param scope where the copy runs; the screen's scope, so leaving the screen cancels it.
 * @param jobName shown in the print dialog and notification (the file name).
 * @param write copies the PDF into the spooler's stream; from the repository, on IO.
 */
fun printPdf(
    context: Context,
    scope: CoroutineScope,
    jobName: String,
    write: suspend (OutputStream) -> AppResult<Unit>
) {
    val printManager = context.getSystemService(PrintManager::class.java) ?: return
    val adapter = PdfPrintAdapter(
        jobName = jobName,
        scope = scope,
        write = write,
        failureMessage = context.getString(R.string.print_pdf_failed)
    )
    printManager.print(jobName, adapter, null)
}
