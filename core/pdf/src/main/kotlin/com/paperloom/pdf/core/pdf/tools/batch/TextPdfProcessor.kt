/** Converts a process-private draft into a paginated PDF using Android text shaping. */
package com.paperloom.pdf.core.pdf.tools.batch

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.tool.TextPdfPaper
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.tools.runPageTool
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Handles the Text to PDF worker without writing draft text to saved state or WorkManager data. */
internal class TextPdfProcessor @Inject constructor(
    private val drafts: ToolSecretStore,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    override val tools = setOf(ToolId.TextToPdf)

    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val options = input.options as? ToolOptions.TextToPdf
            ?: return AppResult.Failure(AppError.ToolFailed())
        val text = drafts.get(options.draftId)
        if (text.isNullOrBlank() || text.length > ToolOptions.TextToPdf.MAX_CHARACTERS) {
            return AppResult.Failure(AppError.ToolFailed())
        }
        val result = runPageTool(input.tool, dispatchers, logger) {
            onProgress(ToolProgress(ToolStep.Processing, null))
            val output = input.job.file("text.pdf")
            val pdf = PdfDocument()
            try {
                pdf.writeDraft(text, options)
                onProgress(ToolProgress(ToolStep.Saving, null))
                output.outputStream().use(pdf::writeTo)
            } finally {
                pdf.close()
            }
            AppResult.Success(listOf(ProcessedFile(output, "Text.pdf")))
        }
        if (result is AppResult.Success) drafts.remove(options.draftId)
        return result
    }
}

private suspend fun PdfDocument.writeDraft(text: String, options: ToolOptions.TextToPdf) {
    val portraitWidth = if (options.paper == TextPdfPaper.A4) A4_WIDTH else LETTER_WIDTH
    val portraitHeight = if (options.paper == TextPdfPaper.A4) A4_HEIGHT else LETTER_HEIGHT
    val width = if (options.landscape) portraitHeight else portraitWidth
    val height = if (options.landscape) portraitWidth else portraitHeight
    val margin = if (options.narrowMargins) NARROW_MARGIN else STANDARD_MARGIN
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = options.fontSize.coerceIn(MIN_FONT, MAX_FONT).toFloat()
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width - 2 * margin).build()
    var line = 0
    var pageNumber = 1
    while (line < layout.lineCount) {
        currentCoroutineContext().ensureActive()
        val top = layout.getLineTop(line)
        var end = line + 1
        while (end < layout.lineCount && layout.getLineBottom(end) - top <= height - 2 * margin) end++
        val page = startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber++).create())
        try {
            page.canvas.drawDraftPage(layout, margin, width, top, layout.getLineBottom(end - 1))
        } finally {
            finishPage(page)
        }
        line = end
    }
}

private fun Canvas.drawDraftPage(layout: StaticLayout, margin: Int, width: Int, top: Int, bottom: Int) {
    save()
    translate(margin.toFloat(), (margin - top).toFloat())
    // Use one layout for all pages so shaped text and wrapping stay identical across page breaks.
    clipRect(0, top, width - 2 * margin, bottom)
    layout.draw(this)
    restore()
}

private const val A4_WIDTH = 595
private const val A4_HEIGHT = 842
private const val LETTER_WIDTH = 612
private const val LETTER_HEIGHT = 792
private const val STANDARD_MARGIN = 54
private const val NARROW_MARGIN = 36
private const val MIN_FONT = 10
private const val MAX_FONT = 24
