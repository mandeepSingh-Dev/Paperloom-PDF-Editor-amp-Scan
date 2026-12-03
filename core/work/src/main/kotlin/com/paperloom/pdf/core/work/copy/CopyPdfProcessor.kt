/**
 * The developer "Copy PDF" tool (`core:work`, session 7B: P7.5 / P7.8 test tool).
 *
 * Makes a byte-for-byte copy of one PDF, **slowly on purpose** (about [TARGET_DURATION_MILLIS] in
 * total, one step per page), so the four-step framework can be tried end to end on a phone:
 * progress text, leaving the app mid-job, cancel (no partial file), process death. The
 * "Copy PDF (fails)" variant stops halfway with E41 to show the failure path. Reached from the
 * debug menu only (`ToolRegistry.devTools`); it lives here because it needs nothing but the file
 * layer. All file work runs on the IO dispatcher.
 */
package com.paperloom.pdf.core.work.copy

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Copies a PDF in page-sized steps. */
class CopyPdfProcessor @Inject constructor(
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val dispatchers: DispatcherProvider
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.CopyPdf, ToolId.CopyPdfFails)

    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val source = input.inputs.firstOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val entry = when (val described = files.describe(source)) {
            is AppResult.Success -> described.value
            is AppResult.Failure -> return AppResult.Failure(described.error)
        }
        // Page count only labels the steps; a protected or odd file is still copied.
        val pageCount = pdf.inspect(source).getOrNull()?.pageCount ?: 0
        val local = input.job.file(SOURCE_NAME)
        val output = input.job.file(OUTPUT_NAME)
        val copied = copyToLocal(source, local).flatMap {
            copySlowly(local, output, pageCount, failHalfway = input.tool == ToolId.CopyPdfFails, onProgress)
        }
        return when (copied) {
            is AppResult.Failure -> AppResult.Failure(copied.error)
            is AppResult.Success -> {
                onProgress(ToolProgress(ToolStep.Saving, fraction = 1f))
                AppResult.Success(listOf(ProcessedFile(output, outputName(entry.displayName))))
            }
        }
    }

    /** Reads the whole source into the job folder first, so content providers are read once. */
    private suspend fun copyToLocal(source: PdfDocumentRef, local: File): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingApp { FileOutputStream(local).use { stream -> files.copyTo(source, stream) } }
                .flatMap { it }
        }

    /**
     * Copies [local] to [output] in one chunk per page (at most [MAX_STEPS]), pausing between
     * chunks. Cancellation lands in `delay`, so a cancelled copy stops within one step and the
     * worker deletes the half-written [output].
     *
     * @return success, E41 halfway when [failHalfway], or the mapped I/O error (E03, E04, E05).
     */
    private suspend fun copySlowly(
        local: File,
        output: File,
        pageCount: Int,
        failHalfway: Boolean,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<Unit> = withContext(dispatchers.io) {
        val steps = pageCount.coerceIn(1, MAX_STEPS)
        val pause = (TARGET_DURATION_MILLIS / steps).coerceAtLeast(MIN_STEP_MILLIS)
        // Bytes per step; copied through a small buffer so a big one-page file never needs a big array.
        val bytesPerStep = local.length() / steps + 1
        var failed = false
        val copied = runCatchingApp {
            local.inputStream().use { reader ->
                output.outputStream().use { writer ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    for (step in 1..steps) {
                        if (failHalfway && step > steps / 2) {
                            failed = true
                            break
                        }
                        copyBytes(reader, writer, buffer, bytesPerStep)
                        // Page shown = step mapped onto the real page count when steps were capped.
                        val page = if (pageCount > 0) step * pageCount / steps else 0
                        onProgress(ToolProgress(ToolStep.Processing, step.toFloat() / steps, page, pageCount))
                        delay(pause)
                    }
                    // Anything left over from rounding, in one go.
                    if (!failed) reader.copyTo(writer)
                }
            }
        }
        if (failed) AppResult.Failure(AppError.ToolFailed()) else copied
    }

    /** Copies up to [limit] bytes from [reader] to [writer]; stops early at the end of the file. */
    private fun copyBytes(reader: InputStream, writer: OutputStream, buffer: ByteArray, limit: Long) {
        var left = limit
        while (left > 0) {
            val read = reader.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt())
            if (read <= 0) return
            writer.write(buffer, 0, read)
            left -= read
        }
    }

    /** "Report.pdf" → "Report_copy.pdf"; `ToolOutputStore` cleans and de-duplicates it. */
    private fun outputName(displayName: String): String =
        displayName.removeSuffix(FileNameValidator.PDF_EXTENSION).removeSuffix(".PDF") + COPY_SUFFIX +
            FileNameValidator.PDF_EXTENSION

    /** Tuning of the deliberate slowness. */
    private companion object {
        /** Whole copy takes about this long, whatever the page count (until steps hit the minimum). */
        const val TARGET_DURATION_MILLIS = 10_000L

        /** Shortest pause between steps, so 300-page files still finish in about a minute. */
        const val MIN_STEP_MILLIS = 50L

        /** Most steps (one per page up to here). */
        const val MAX_STEPS = 300

        /** Copy buffer (64 KB). */
        const val BUFFER_SIZE = 64 * 1024

        const val COPY_SUFFIX = "_copy"

        /** Neutral names inside the job folder (ADR-007). */
        const val SOURCE_NAME = "source.pdf"
        const val OUTPUT_NAME = "output.pdf"
    }
}
