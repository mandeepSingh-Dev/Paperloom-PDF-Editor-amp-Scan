/**
 * The Watermark tool's work (`core:pdf`, P12.4 Watermark, session 12D).
 *
 * Opens the picked PDF the way the page tools do (`ToolDocuments`: header sniff, file-backed scratch memory in the
 * run's temp job, owner-password-only files decrypted to a plain copy, files that need a password → E21), embeds the
 * picture once for a picture watermark (with its transparency, `embedTransparentPicture`), stamps every page with
 * `WatermarkStamp` and saves `{name}_watermarked.pdf` in the temp job. The input is never changed. Bound into the
 * worker's processor set in `di/StampToolsModule`. Nothing here logs user data (ADR-007).
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.annotation.write.embedTransparentPicture
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import com.paperloom.pdf.core.pdf.tools.watermark.WatermarkStamp
import com.tom_roush.pdfbox.pdmodel.PDDocument
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Stamps text or a picture on every page of one PDF. */
internal class WatermarkProcessor @Inject constructor(
    private val files: FileRepository,
    private val documents: ToolDocuments,
    private val sources: DocumentSourceResolver,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Watermark)

    /**
     * Watermarks the first input as `input.options` ([ToolOptions.Watermark]) says.
     *
     * @return one output, or E41 (no input or options, nothing to stamp), E04 `ReadFailed` (the picture can't be
     *   read any more), E01/E02, E10/E20/E27, E21, E25, E03, E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull()
        val options = input.options as? ToolOptions.Watermark
        if (ref == null || options == null) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val base = when (val described = files.describeAll(listOf(ref))) {
            is AppResult.Success -> ToolDocuments.baseName(described.value.first().displayName)
            is AppResult.Failure -> return described
        }
        return runPageTool(input.tool, dispatchers, logger) {
            val opened = ArrayList<PDDocument>(1)
            try {
                documents.open(ref, input.job, INPUT_NAME, opened).flatMap { document ->
                    stamp(document, options, Output(base, input.job), onProgress)
                }
            } finally {
                opened.closeAll()
            }
        }
    }

    /** Embeds the picture (if any), stamps every page and saves the result. */
    private suspend fun stamp(
        document: PDDocument,
        options: ToolOptions.Watermark,
        output: Output,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val image = options.imageUri?.let { uri -> embedTransparentPicture(document, sources, uri, MAX_IMAGE_PX) }
        val stamp = WatermarkStamp(document, options, image)
        val unreadablePicture = options.imageUri != null && image == null
        if (unreadablePicture || stamp.isEmpty) {
            return AppResult.Failure(if (unreadablePicture) AppError.ReadFailed() else AppError.ToolFailed())
        }
        val total = document.numberOfPages
        document.pages.forEachIndexed { index, page ->
            currentCoroutineContext().ensureActive()
            stamp.apply(page)
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * (index + 1) / total, index + 1, total))
        }
        onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
        val file = output.job.file(OUTPUT_NAME)
        document.save(file)
        return AppResult.Success(listOf(ProcessedFile(file, ToolDocuments.outputName(output.base, OUTPUT_SUFFIX))))
    }

    /** Constants. */
    private companion object {
        /** Neutral names inside the job folder (ADR-007). */
        const val INPUT_NAME = "input.pdf"
        const val OUTPUT_NAME = "watermarked.pdf"
        const val OUTPUT_SUFFIX = "watermarked"

        /** Longest side kept for a picture watermark (it covers at most 40 % of a page's short side). */
        const val MAX_IMAGE_PX = 1600
    }
}
