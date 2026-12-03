/**
 * What `ToolWorker` reads and writes through WorkManager's `Data` (`core:work`, P7.5).
 *
 * WorkManager persists a job's input, progress and output as small key/value maps (`Data`, at most
 * 10 KB). This file is the one place that knows the keys, so the worker (writer) and
 * `WorkManagerToolJobRepository` (reader) can't drift apart. Only tool keys, `file://` /
 * `content://` URI strings, numbers, catalogue codes and the encoded `ToolOptions` (settings and
 * page ranges, session 8A) go in: never bytes, names or passwords.
 */
package com.paperloom.pdf.core.work

import androidx.work.Data
import androidx.work.workDataOf
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.domain.tool.ToolJobRequest
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep

/** Encodes and decodes a tool job's `Data`. */
internal object ToolWorkData {

    private const val KEY_TOOL = "tool"
    private const val KEY_INPUTS = "inputs"
    private const val KEY_OPTIONS = "options"
    private const val KEY_OUTPUTS = "outputs"
    private const val KEY_ERROR = "error"
    private const val KEY_STEP = "step"
    private const val KEY_FRACTION = "fraction"
    private const val KEY_PAGE = "page"
    private const val KEY_PAGES = "pages"

    /** Stored instead of a null fraction (`Data` has no nullable floats). */
    private const val UNKNOWN_FRACTION = -1f

    /**
     * Input of a new job. 20 URIs (Merge's maximum) plus the options (range text, a few flags) stay
     * well under the 10 KB limit; a larger input makes `enqueue` throw, which the repository maps
     * to E41.
     */
    fun input(request: ToolJobRequest): Data = workDataOf(
        KEY_TOOL to request.tool.key,
        KEY_INPUTS to request.inputs.map { it.uri }.toTypedArray(),
        KEY_OPTIONS to ToolOptions.encode(request.options)
    )

    /** @return the tool of a job's input, or null for an unknown key (e.g. a removed tool). */
    fun readTool(data: Data): ToolId? = data.getString(KEY_TOOL)?.let(ToolId::fromKey)

    /**
     * @return the job's options: [ToolOptions.None] for jobs without any (including jobs queued
     *   before session 8A), null if they can't be read (the worker fails with E41).
     */
    fun readOptions(data: Data): ToolOptions? = ToolOptions.decode(data.getString(KEY_OPTIONS))

    /** @return the job's input documents, in order. */
    fun readInputs(data: Data): List<PdfDocumentRef> = data.getStringArray(KEY_INPUTS).orEmpty().map(::PdfDocumentRef)

    /** Progress, published with `setProgress`. */
    fun progress(progress: ToolProgress): Data = workDataOf(
        KEY_STEP to progress.step.name,
        KEY_FRACTION to (progress.fraction ?: UNKNOWN_FRACTION),
        KEY_PAGE to progress.page,
        KEY_PAGES to progress.pageCount
    )

    /** @return the published progress, or null before the first report (empty `Data`). */
    fun readProgress(data: Data): ToolProgress? {
        val step = data.getString(KEY_STEP)?.let { name -> ToolStep.entries.firstOrNull { it.name == name } }
            ?: return null
        val fraction = data.getFloat(KEY_FRACTION, UNKNOWN_FRACTION).takeIf { it >= 0f }
        return ToolProgress(step, fraction, data.getInt(KEY_PAGE, 0), data.getInt(KEY_PAGES, 0))
    }

    /** Output of a successful job. */
    fun success(outputs: List<PdfDocumentRef>): Data = workDataOf(KEY_OUTPUTS to outputs.map { it.uri }.toTypedArray())

    /** @return the outputs of a successful job. */
    fun readOutputs(data: Data): List<PdfDocumentRef> = data.getStringArray(KEY_OUTPUTS).orEmpty().map(::PdfDocumentRef)

    /** Output of a failed job: the catalogue code only. */
    fun failure(error: AppError): Data = workDataOf(KEY_ERROR to error.code.id)

    /**
     * @return the error of a failed job. Extra details (e.g. the bytes E03 needs) don't survive
     *   the trip, so messages fall back to their short form; unknown codes become E41.
     */
    fun readError(data: Data): AppError = data.getString(KEY_ERROR)?.let { errorsByCode[it]?.invoke() }
        ?: AppError.ToolFailed()

    /**
     * Codes a tool job can end with (see `ToolProcessor.process`) → a fresh error of that type.
     * A map rather than a `when`, to keep one flat table.
     */
    private val errorsByCode: Map<String, () -> AppError> = mapOf(
        ErrorCode.FILE_NOT_FOUND.id to { AppError.FileNotFound() },
        ErrorCode.PERMISSION_LOST.id to { AppError.PermissionLost() },
        ErrorCode.STORAGE_FULL.id to { AppError.StorageFull() },
        ErrorCode.READ_FAILED.id to { AppError.ReadFailed() },
        ErrorCode.WRITE_FAILED.id to { AppError.WriteFailed() },
        ErrorCode.FILE_TOO_LARGE.id to { AppError.FileTooLarge() },
        ErrorCode.NOT_A_PDF.id to { AppError.NotAPdf() },
        ErrorCode.CORRUPT.id to { AppError.Corrupt() },
        ErrorCode.PASSWORD_REQUIRED.id to { AppError.PasswordRequired() },
        ErrorCode.WRONG_PASSWORD.id to { AppError.WrongPassword() },
        ErrorCode.UNSUPPORTED_RESTRICTED.id to { AppError.UnsupportedRestricted() },
        ErrorCode.EMPTY_DOCUMENT.id to { AppError.EmptyDocument() },
        ErrorCode.OUT_OF_MEMORY.id to { AppError.OutOfMemory() },
        ErrorCode.TOOL_FAILED.id to { AppError.ToolFailed() },
        ErrorCode.NOT_SMALLER.id to { AppError.NotSmaller() },
        ErrorCode.TIMED_OUT.id to { AppError.TimedOut() },
        ErrorCode.OCR_FAILED.id to { AppError.OcrFailed() },
        ErrorCode.UNKNOWN.id to { AppError.Unknown() }
    )
}
