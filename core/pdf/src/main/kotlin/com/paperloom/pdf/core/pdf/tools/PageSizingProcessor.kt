/**
 * Worker entry point for Crop and Resize. Edits page geometry in the job's output only.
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
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.sizing.applyPageCrop
import com.paperloom.pdf.core.pdf.tools.sizing.resizePage
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.rendering.PDFRenderer
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Writes a cropped or resized copy while retaining the original page order and PDF content.
 *
 * @param files reads the input's display name.
 * @param loader opens the original PDF using job scratch storage.
 * @param dispatchers moves work to IO.
 * @param logger logs catalogue errors through the shared runner.
 */
internal class PageSizingProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    /** The tools using this processor. */
    override val tools: Set<ToolId> = setOf(ToolId.Crop, ToolId.Resize)

    /** Applies [input]'s settings to a copy. Reports errors and updates through the usual tool flow. */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val source = input.inputs.singleOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, null))
        return files.describe(source).flatMap { info ->
            runPageTool(input.tool, dispatchers, logger) {
                loader.headerError(source)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(source, null, PdfMemory.heavy(input.job.directory)).use { document ->
                    val error = loader.structureError(document) ?: document.sizingError(input.options, input.tool)
                    if (error != null) return@use AppResult.Failure(error)
                    applySizing(document, input.options, onProgress)
                    val suffix = if (input.tool == ToolId.Crop) "cropped" else "resized"
                    onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                    val output = input.job.file("$suffix.pdf")
                    if (document.isEncrypted) reprotect(document)
                    document.save(output)
                    val name = ToolDocuments.outputName(ToolDocuments.baseName(info.displayName), suffix)
                    AppResult.Success(listOf(ProcessedFile(output, name)))
                }
            }
        }
    }

    /** Validates the decoded options and permissions against this actual document. */
    private fun PDDocument.sizingError(options: ToolOptions, tool: ToolId): AppError? {
        val access = currentAccessPermission
        if (isEncrypted && (!access.canAssembleDocument() || !access.canModify())) {
            return AppError.UnsupportedRestricted()
        }
        val valid = when (options) {
            is ToolOptions.Crop -> tool == ToolId.Crop && options.pageCount == numberOfPages &&
                options.previewPage in 0 until numberOfPages &&
                (options.autoDetect || options.crop.hasValidBounds()) &&
                (0 until numberOfPages).any { options.scope.includes(it, options.previewPage) }

            is ToolOptions.Resize -> tool == ToolId.Resize && options.pageCount == numberOfPages &&
                options.spec.isValid

            else -> false
        }
        return if (valid) null else AppError.ToolFailed()
    }

    /** Processes the target pages one at a time so auto-crop keeps just one small bitmap in memory. */
    private suspend fun applySizing(
        document: PDDocument,
        options: ToolOptions,
        onProgress: suspend (ToolProgress) -> Unit
    ) {
        val crop = options as? ToolOptions.Crop
        val resize = options as? ToolOptions.Resize
        val renderer = crop?.takeIf { it.autoDetect }?.let {
            PDFRenderer(document).apply { setSubsamplingAllowed(true) }
        }
        val total = document.numberOfPages
        document.pages.forEachIndexed { index, page ->
            currentCoroutineContext().ensureActive()
            if (crop != null && crop.scope.includes(index, crop.previewPage)) {
                val bounds = renderer?.let { detectPageMargins(it, page, index) } ?: crop.crop
                applyPageCrop(page, bounds)
            }
            if (resize != null) resizePage(document, page, resize.spec)
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * (index + 1) / total, index + 1, total))
        }
    }

    /** Retains the permission flags for PDFs that open with an empty user password. */
    private fun reprotect(document: PDDocument) {
        val policy = StandardProtectionPolicy(UUID.randomUUID().toString(), "", document.currentAccessPermission)
        policy.encryptionKeyLength = AES_BITS
        document.protect(policy)
    }

    private companion object {
        const val AES_BITS = 256
    }
}
