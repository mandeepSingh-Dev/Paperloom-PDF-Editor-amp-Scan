/**
 * Builds one PageOps insertion using the organizer order and a blank, PDF or image source.
 */
package com.paperloom.pdf.core.pdf.tools

import android.net.Uri
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pages.PageOpsRepository
import com.paperloom.pdf.core.domain.pages.PagePlanner
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.pages.PageOp
import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.InsertPageSource
import com.paperloom.pdf.core.model.tool.OrganizePages
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.tools.create.PicturePageLayout
import javax.inject.Inject

/**
 * Executes insertion jobs delegated by the organizer processor.
 *
 * @param files provides the original document name for Result.
 * @param pdf inspects page counts, sizes and permissions.
 * @param images converts pictures to a temporary PDF.
 * @param pageOps writes the final PDF using the computed plan.
 */
internal class InsertPagesProcessor @Inject constructor(
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val images: ImagePdfProcessor,
    private val pageOps: PageOpsRepository
) {
    /**
     * Writes a copy using [options] and the URIs in [input], reporting [onProgress].
     *
     * @return one output, or the existing file, PDF, conversion or page-plan catalogue error.
     */
    suspend fun process(
        input: ToolRunInput,
        options: ToolOptions.InsertPages,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val original = input.inputs.firstOrNull()
        val pages = OrganizePages.decode(options.order.pages, options.order.pageCount)
        if (original == null || pages == null) return AppResult.Failure(AppError.ToolFailed())
        val plan = PagePlan(options.order.pageCount, pages)
        if (options.at !in 0..pages.size) return AppResult.Failure(AppError.InvalidRange(maxPage = pages.size))
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        return files.describeAll(listOf(original)).flatMap { descriptions ->
            insertion(input, options).flatMap { op ->
                PagePlanner.apply(plan, op).flatMap { result ->
                    val output = input.job.file(OUTPUT_NAME)
                    onProgress(ToolProgress(ToolStep.Processing, fraction = null))
                    pageOps.write(original, null, result, output).flatMap {
                        onProgress(ToolProgress(ToolStep.Saving, fraction = null))
                        val base = ToolDocuments.baseName(descriptions.first().displayName)
                        val name = ToolDocuments.outputName(base, OUTPUT_SUFFIX)
                        AppResult.Success(listOf(ProcessedFile(output, name)))
                    }
                }
            }
        }
    }

    /** Resolves the source indicated by [options] into one operation against [input]. */
    private suspend fun insertion(input: ToolRunInput, options: ToolOptions.InsertPages): AppResult<PageOp> =
        when (options.source) {
            InsertPageSource.Blank -> pdf.inspect(input.inputs.first()).map { info ->
                val size = info.firstPageSize ?: PageSize(PicturePageLayout.A4_WIDTH, PicturePageLayout.A4_HEIGHT)
                PageOp.InsertBlank(options.at, size)
            }

            InsertPageSource.Pdf -> {
                val source = input.inputs.drop(1).singleOrNull()
                if (source == null) AppResult.Failure(AppError.ToolFailed()) else importPdf(source, options.at)
            }

            InsertPageSource.Images -> imagePdf(input, options.at)
        }

    /** Reads all pages of [source] for insertion at [at], respecting the source's PDF permissions. */
    private suspend fun importPdf(source: PdfDocumentRef, at: Int): AppResult<PageOp> =
        pdf.inspect(source).flatMap { info ->
            when {
                info.needsPassword -> AppResult.Failure(AppError.PasswordRequired())
                info.isEncrypted && !info.permissions.canAssemble -> AppResult.Failure(AppError.UnsupportedRestricted())
                else -> AppResult.Success(PageOp.InsertFrom(at, source, info.pageCount))
            }
        }

    /** Uses the existing image processor to make an intermediate PDF from [input] for slot [at]. */
    private suspend fun imagePdf(input: ToolRunInput, at: Int): AppResult<PageOp> {
        val pictures = input.inputs.drop(1).map { ImagePage(uri = it.uri) }
        val conversion = input.copy(
            tool = ToolId.ImagesToPdf,
            inputs = emptyList(),
            options = ToolOptions.ImagesToPdf(pictures, pageSize = PdfPageSize.FitImage)
        )
        return images.process(conversion) {}.flatMap { outputs ->
            val pdfFile = outputs.singleOrNull()?.file ?: return@flatMap AppResult.Failure(AppError.ToolFailed())
            val source = PdfDocumentRef(Uri.fromFile(pdfFile).toString())
            AppResult.Success(PageOp.InsertFrom(at, source, pictures.size))
        }
    }

    private companion object {
        /** Neutral job path and the suffix of the downloadable result. */
        const val OUTPUT_NAME = "inserted.pdf"
        const val OUTPUT_SUFFIX = "inserted"
    }
}
