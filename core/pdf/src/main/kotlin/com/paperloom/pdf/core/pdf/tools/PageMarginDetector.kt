/**
 * Low-resolution, upright page margin detection for the preview and Crop worker.
 */
package com.paperloom.pdf.core.pdf.tools

import android.graphics.Bitmap
import android.graphics.Color
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.pages.CropBoundsRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.rendering.PDFRenderer
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Opens a scratch PDF to detect the page bounds without changing the source. */
internal class PdfBoxCropBoundsRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val jobs: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : CropBoundsRepository {
    /** Detects the upright crop for [page] using the same detector as export. */
    override suspend fun detect(document: PdfDocumentRef, page: Int): AppResult<CropRect> =
        runPageTool(ToolId.Crop, dispatchers, logger) {
            val job = when (val created = jobs.createJob()) {
                is AppResult.Success -> created.value
                is AppResult.Failure -> return@runPageTool created
            }
            try {
                loader.headerError(document)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(document, null, PdfMemory.light(job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    if (page !in 0 until pdf.numberOfPages) {
                        return@use AppResult.Failure(AppError.InvalidRange(maxPage = pdf.numberOfPages))
                    }
                    val renderer = PDFRenderer(pdf).apply { setSubsamplingAllowed(true) }
                    AppResult.Success(detectPageMargins(renderer, pdf.getPage(page), page))
                }
            } finally {
                withContext(NonCancellable) { jobs.endJob(job) }
            }
        }
}

/** True when the manual crop is finite, nonempty and contained in the current visible page. */
internal fun CropRect.hasValidBounds(): Boolean =
    left in 0f..1f && top in 0f..1f && right in 0f..1f && bottom in 0f..1f && right > left && bottom > top

/**
 * Finds non-white content on [page] at [index] with a bounded raster from [renderer].
 *
 * @return full bounds for blank or edge-to-edge pages.
 */
internal suspend fun detectPageMargins(renderer: PDFRenderer, page: PDPage, index: Int): CropRect {
    val geometry = page.toGeometry()
    val scale = (MAX_RASTER_EDGE / maxOf(geometry.displayedWidth, geometry.displayedHeight)).coerceAtMost(1f)
    val bitmap = renderer.renderImage(index, scale)
    return try {
        detectPixels(bitmap)
    } finally {
        bitmap.recycle()
    }
}

/** Finds the inclusive dark-pixel extent, then pads it so light content adjacent to it is retained. */
private suspend fun detectPixels(bitmap: Bitmap): CropRect {
    val width = bitmap.width
    val height = bitmap.height
    val row = IntArray(width)
    var left = width
    var right = -1
    var top = height
    var bottom = -1
    for (y in 0 until height) {
        currentCoroutineContext().ensureActive()
        bitmap.getPixels(row, 0, width, 0, y, width, 1)
        val first = row.indexOfFirst(::isForeground)
        if (first < 0) continue
        left = minOf(left, first)
        right = maxOf(right, row.indexOfLast(::isForeground))
        top = minOf(top, y)
        bottom = y
    }
    if (right < left || bottom < top) return CropRect.Full
    return CropRect(
        left = (left.toFloat() / width - INSET_GUARD).coerceAtLeast(0f),
        top = (top.toFloat() / height - INSET_GUARD).coerceAtLeast(0f),
        right = ((right + 1f) / width + INSET_GUARD).coerceAtMost(1f),
        bottom = ((bottom + 1f) / height + INSET_GUARD).coerceAtMost(1f)
    ).normalized() ?: CropRect.Full
}

/** Treats a nearly white or transparent pixel as background. */
private fun isForeground(pixel: Int): Boolean =
    Color.alpha(pixel) >= MIN_ALPHA && minOf(Color.red(pixel), Color.green(pixel), Color.blue(pixel)) < INK_THRESHOLD

private const val MAX_RASTER_EDGE = 720f
private const val INSET_GUARD = 0.015f
private const val INK_THRESHOLD = 235
private const val MIN_ALPHA = 128
