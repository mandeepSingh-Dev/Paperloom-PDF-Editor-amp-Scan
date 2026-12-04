/**
 * The Compress screen's size estimates (`core:pdf`, P9.1, Phase 9).
 *
 * Implements `CompressRepository`: opens the file, lists its distinct images, takes the
 * [MAX_SAMPLES] biggest that Compress would touch, decodes each once and encodes it at every
 * level in memory (same [CompressProfile]s and [ImageRecompressor] as the real run). The saving
 * measured on the sample is applied to all such images; everything else (text, fonts, images
 * Compress leaves alone) counts as unchanged. Nothing is written except PdfBox scratch files in a
 * temp job that is ended afterwards. Logs only error codes (ADR-007).
 */
package com.paperloom.pdf.core.pdf.tools.compress

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.tool.CompressRepository
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CompressEstimate
import com.paperloom.pdf.core.model.tool.CompressLevel
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.util.IdentityHashMap
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Estimates Compress results with PdfBox. */
internal class PdfBoxCompressRepository @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : CompressRepository {

    override suspend fun estimate(document: PdfDocumentRef): AppResult<CompressEstimate> =
        files.describe(document).flatMap { entry ->
            tempFiles.createJob().flatMap { job ->
                try {
                    withContext(dispatchers.io) {
                        pdfCatching { estimateBlocking(document, entry.sizeBytes, job) }.flatMap { it }
                    }
                } finally {
                    withContext(NonCancellable) { tempFiles.endJob(job) }
                }
            }
        }.onFailure { error ->
            logger.w(TAG) { "estimate failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
        }

    /** Opens the file and measures the sample (IO dispatcher). */
    private suspend fun estimateBlocking(
        ref: PdfDocumentRef,
        sizeBytes: Long,
        job: TempJob
    ): AppResult<CompressEstimate> {
        loader.headerError(ref)?.let { return AppResult.Failure(it) }
        return loader.load(ref, null, PdfMemory.heavy(job.directory)).use { document ->
            loader.structureError(document)?.let { return@use AppResult.Failure(it) }
            val images = distinctImages(document)
            val candidates = images.filter { ImageRecompressor.isCandidate(it.image) }
            val totalImageBytes = images.sumOf { it.image.cosObject.length }
            val candidateBytes = candidates.sumOf { it.image.cosObject.length }
            // Unknown file size (some providers don't report it): the images are a lower bound.
            val fileBytes = max(sizeBytes, totalImageBytes)
            val sample = candidates.sortedByDescending { it.image.cosObject.length }.take(MAX_SAMPLES)
            val sampleBytes = sample.sumOf { it.image.cosObject.length }
            val sampleAfter = CompressLevel.entries.associateWith { 0L }.toMutableMap()
            for (found in sample) {
                currentCoroutineContext().ensureActive()
                measure(found).forEach { (level, bytes) ->
                    sampleAfter[level] = sampleAfter.getValue(level) + bytes
                }
            }
            val estimates = CompressLevel.entries.associateWith { level ->
                val ratio = if (sampleBytes > 0) sampleAfter.getValue(level).toDouble() / sampleBytes else 1.0
                val saved = (candidateBytes * (1 - ratio)).toLong()
                (fileBytes - saved).coerceIn(0, fileBytes)
            }
            AppResult.Success(CompressEstimate(fileBytes, estimates))
        }
    }

    /** Every image of the file once (an image shared by many pages is one entry). */
    private fun distinctImages(document: PDDocument): List<PageImage> {
        val byStream = IdentityHashMap<COSStream, PageImage>()
        document.pages.forEach { page ->
            PageImageWalker.forEach(page) { found -> byStream.putIfAbsent(found.image.cosObject, found) }
        }
        return byStream.values.toList()
    }

    /**
     * The size [found] would have at each level: decoded once at Light's size, encoded per level.
     * A level that would leave the image alone (or save too little) counts its original size, as
     * the real run keeps it then.
     */
    private fun measure(found: PageImage): Map<CompressLevel, Long> {
        val original = found.image.cosObject.length
        val longSide = max(found.image.width, found.image.height)
        val decodeSide = ImageRecompressor.targetLongSide(found.image, found.pageLongSide, CompressProfile.LIGHT)
        val bitmap = ImageRecompressor.decode(found.image, decodeSide)
        return CompressLevel.entries.associateWith { level ->
            val profile = CompressProfile.of(level)
            val target = ImageRecompressor.targetLongSide(found.image, found.pageLongSide, profile)
            val encoded = if (bitmap == null || (target >= longSide && !profile.reencodeUnscaled)) {
                original
            } else {
                ImageRecompressor.encode(bitmap, target, profile.jpegQuality).size.toLong()
            }
            if (encoded <= original * (1 - ImageRecompressor.MIN_SAVING_SHARE)) min(encoded, original) else original
        }
    }

    private companion object {
        const val TAG = "CompressEstimate"

        /** Images decoded for the estimate: enough to be representative, few enough to stay quick. */
        const val MAX_SAMPLES = 4
    }
}
