/**
 * Hands an existing PDF to Android's print framework (`core:ui`, system helpers; P5.2 "Print",
 * moved here from `feature:files` in P7.6 so the tool Result screen prints the same way).
 *
 * The file already is a PDF, so there is nothing to lay out: [onLayout] reports a document with
 * an unknown page count and [onWrite] streams the bytes into the spooler's destination through the
 * `write` function the caller passes (e.g. `FilesEffect.Print`; the repository copies on IO). The spooler itself
 * picks the pages the user chose, so all pages are always reported as written.
 */
package com.paperloom.pdf.core.ui.system

import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import com.paperloom.pdf.core.common.result.AppResult
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Print adapter for one PDF.
 *
 * @param jobName shown in the print dialog and the print notification (the file name).
 * @param scope where the copy runs; the screen's scope, so leaving the screen cancels it.
 * @param write copies the PDF into the given stream.
 * @param failureMessage text the print dialog shows if the copy fails (already localised).
 */
class PdfPrintAdapter(
    private val jobName: String,
    private val scope: CoroutineScope,
    private val write: suspend (OutputStream) -> AppResult<Unit>,
    private val failureMessage: String
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(jobName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        // The PDF doesn't change with paper size or orientation; only the first layout is new.
        callback.onLayoutFinished(info, oldAttributes == null)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal,
        callback: WriteResultCallback
    ) {
        // onWrite is called on the main thread; the copy itself runs on IO inside the repository.
        val job = scope.launch {
            // The spooler owns the descriptor and closes it after the callback, so the stream is
            // only flushed here, never closed (closing it would close the spooler's descriptor).
            val output = FileOutputStream(destination.fileDescriptor)
            val result = write(output)
            output.flush()
            when {
                cancellationSignal.isCanceled -> callback.onWriteCancelled()
                result is AppResult.Success -> callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                else -> callback.onWriteFailed(failureMessage)
            }
        }
        // Cancelled from the print dialog, or the screen's scope ended mid-copy.
        job.invokeOnCompletion { cause -> if (cause is CancellationException) callback.onWriteCancelled() }
        cancellationSignal.setOnCancelListener { job.cancel() }
    }
}
