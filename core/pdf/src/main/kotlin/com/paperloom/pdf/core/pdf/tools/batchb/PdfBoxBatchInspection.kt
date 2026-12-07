/** Scratch-safe PDF inspection shared by Batch B screens. */
package com.paperloom.pdf.core.pdf.tools.batchb

import android.graphics.Bitmap
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.tool.BatchPdfInspection
import com.paperloom.pdf.core.domain.tool.DocumentContent
import com.paperloom.pdf.core.domain.tool.EmbeddedImage
import com.paperloom.pdf.core.domain.tool.EmbeddedImages
import com.paperloom.pdf.core.domain.tool.WordStatistics
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.runPageTool
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.IdentityHashMap
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Counts PDF resources and text on IO, with one private scratch job per operation. */
internal class PdfBoxBatchInspection @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val temp: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : BatchPdfInspection {
    override suspend fun images(ref: PdfDocumentRef): AppResult<EmbeddedImages> =
        inspect(ref, ToolId.ExtractImages, needsExtraction = true) { pdf ->
            val images = mutableListOf<EmbeddedImage>()
            pdf.visitImages { descriptor, image ->
                val preview = if (descriptor.number <= PREVIEW_COUNT) image.preview() else null
                images.add(descriptor.copy(preview = preview))
            }
            AppResult.Success(EmbeddedImages(pdf.numberOfPages, images))
        }

    override suspend fun words(ref: PdfDocumentRef, range: String?): AppResult<WordStatistics> =
        inspect(ref, ToolId.WordCount, needsExtraction = true) { it.countWords(range) }

    override suspend fun content(ref: PdfDocumentRef): AppResult<DocumentContent> =
        inspect(ref, ToolId.DocumentInfo, needsExtraction = false) { AppResult.Success(it.readContent()) }

    private suspend fun <T> inspect(
        ref: PdfDocumentRef,
        tool: ToolId,
        needsExtraction: Boolean,
        read: suspend (PDDocument) -> AppResult<T>
    ): AppResult<T> = temp.createJob().flatMap { job ->
        try {
            runPageTool(tool, dispatchers, logger) {
                loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(ref, null, PdfMemory.heavy(job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    if (needsExtraction && pdf.isEncrypted && !pdf.currentAccessPermission.canExtractContent()) {
                        return@use AppResult.Failure(AppError.UnsupportedRestricted())
                    }
                    read(pdf)
                }
            }
        } finally {
            withContext(NonCancellable) { temp.endJob(job) }
        }
    }
}

private suspend fun PDDocument.visitImages(accept: (EmbeddedImage, PDImage) -> Unit): Int {
    val context = currentCoroutineContext()
    val counter = ImageCounter()
    pages.forEachIndexed { index, page ->
        context.ensureActive()
        PageImages(page, context) { accept(counter.next(it, index + 1), it) }.processPage(page)
    }
    return counter.total
}

private suspend fun PDDocument.readContent(): DocumentContent {
    val fonts = IdentityHashMap<COSBase, Boolean>()
    val visited = IdentityHashMap<COSBase, Unit>()
    val resources = ArrayDeque<PDResources>()
    var annotations = 0
    for (page in pages) {
        currentCoroutineContext().ensureActive()
        annotations += page.annotations.size
        page.resources?.let(resources::addLast)
    }
    while (resources.isNotEmpty()) {
        currentCoroutineContext().ensureActive()
        val next = resources.removeLast()
        if (visited.put(next.cosObject, Unit) != null) continue
        for (name in next.fontNames) next.getFont(name)?.let { fonts[it.cosObject] = it.isEmbedded }
        for (name in next.xObjectNames) {
            (next.getXObject(name) as? PDFormXObject)?.resources?.let(resources::addLast)
        }
    }
    val form = documentCatalog.acroForm
    val fields = form?.fieldTree?.count() ?: 0
    return DocumentContent(fonts.size, fonts.values.count { it }, visitImages { _, _ -> }, annotations, fields)
}

private fun PDImage.preview(): ByteArray? {
    if (width.toLong() * height > PREVIEW_SOURCE_PIXELS) return null
    val sample = maxOf(1, (maxOf(width, height) + PREVIEW_EDGE - 1) / PREVIEW_EDGE)
    return try {
        val bitmap = getImage(null, sample) ?: return null
        try {
            val output = ByteArrayOutputStream()
            val largest = maxOf(bitmap.width, bitmap.height)
            if (largest <= PREVIEW_EDGE) {
                bitmap.writePreview(output)
            } else {
                val width = (bitmap.width * PREVIEW_EDGE / largest).coerceAtLeast(1)
                val height = (bitmap.height * PREVIEW_EDGE / largest).coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
                try {
                    scaled.writePreview(output)
                } finally {
                    scaled.recycle()
                }
            }
        } finally {
            bitmap.recycle()
        }
    } catch (_: IOException) {
        null
    }
}

private fun Bitmap.writePreview(output: ByteArrayOutputStream): ByteArray? =
    if (compress(Bitmap.CompressFormat.PNG, PREVIEW_QUALITY, output)) output.toByteArray() else null

private const val PREVIEW_COUNT = 72
private const val PREVIEW_EDGE = 144
private const val PREVIEW_SOURCE_PIXELS = 4_000_000L
private const val PREVIEW_QUALITY = 100
