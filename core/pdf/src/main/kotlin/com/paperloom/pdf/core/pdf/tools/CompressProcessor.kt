/**
 * The Compress tool's work (`core:pdf`, P9.1, Phase 9).
 *
 * Makes a PDF smaller without changing what it says: images sharper than the chosen level needs
 * are scaled down and stored as JPEG ([ImageRecompressor], shared images once), uncompressed page
 * and form content streams are deflated, and embedded page thumbnails (`/Thumb`, which no current
 * reader uses) are dropped. Text, vector drawings, links, bookmarks and forms are untouched.
 *
 * "Fit an upload limit" ([ToolOptions.Compress.targetBytes]) runs the levels from the chosen one
 * upwards, then two stronger steps, each from the original file, until the result fits; the
 * smallest attempt wins. **The original is kept when nothing got smaller**: the run then fails
 * with E42 `NotSmaller` ("we kept the original") instead of producing a bigger or same-size file.
 * Owner-password-only files stay restricted (re-protected with AES-256); files that forbid
 * changes fail with E25. Output `{name}_compressed.pdf` in the run's temp job; the input is never
 * changed. Bound into the worker's processor set in `di/SecurityToolsModule`.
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
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.compress.CompressProfile
import com.paperloom.pdf.core.pdf.tools.compress.ImageRecompressor
import com.paperloom.pdf.core.pdf.tools.compress.PageImage
import com.paperloom.pdf.core.pdf.tools.compress.PageImageWalker
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.File
import java.util.IdentityHashMap
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Compresses one PDF. */
internal class CompressProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Compress)

    /**
     * Compresses the first input as `input.options` ([ToolOptions.Compress]; other options mean
     * Balanced) says.
     *
     * @return one output, or E41 (no input), E01/E02, E10/E20/E27, E21 (needs a password), E25
     *   (changes not allowed), E42 (not smaller: the original is kept), E03, E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        val options = input.options as? ToolOptions.Compress ?: ToolOptions.Compress()
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val entry = when (val described = files.describeAll(listOf(ref))) {
            is AppResult.Success -> described.value.first()
            is AppResult.Failure -> return described
        }
        val base = ToolDocuments.baseName(entry.displayName)
        return runPageTool(input.tool, dispatchers, logger) {
            compressSmallest(ref, options, input.job, onProgress).flatMap { file ->
                // Never hand back a file that isn't smaller (unknown input size: can't tell).
                if (entry.sizeBytes > 0 && file.length() >= entry.sizeBytes) {
                    AppResult.Failure(AppError.NotSmaller())
                } else {
                    AppResult.Success(listOf(ProcessedFile(file, ToolDocuments.outputName(base, OUTPUT_SUFFIX))))
                }
            }
        }
    }

    /**
     * Runs the profile ladder (one step unless there's a target) and keeps the smallest result.
     *
     * @return the smallest output file, or the first attempt's error.
     */
    private suspend fun compressSmallest(
        ref: PdfDocumentRef,
        options: ToolOptions.Compress,
        job: TempJob,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<File> {
        var best: File? = null
        for ((step, profile) in CompressProfile.ladder(options.level, options.targetBytes > 0).withIndex()) {
            currentCoroutineContext().ensureActive()
            val output = job.file("compressed_$step.pdf")
            val attempt = compressOnce(ref, profile, output, job, onProgress)
            if (attempt is AppResult.Failure) return attempt
            val current = best
            // Keep the smaller of the best so far and this attempt; delete the other.
            val smallest = if (current == null || output.length() < current.length()) {
                current?.delete()
                output
            } else {
                output.delete()
                current
            }
            best = smallest
            if (options.targetBytes <= 0 || smallest.length() <= options.targetBytes) break
        }
        return best?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.ToolFailed())
    }

    /** One full pass with [profile] from the original file into [output]. */
    private suspend fun compressOnce(
        ref: PdfDocumentRef,
        profile: CompressProfile,
        output: File,
        job: TempJob,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<Unit> {
        loader.headerError(ref)?.let { return AppResult.Failure(it) }
        return loader.load(ref, null, PdfMemory.heavy(job.directory)).use { document ->
            val error = loader.structureError(document)
                ?: AppError.UnsupportedRestricted().takeIf {
                    document.isEncrypted && !document.currentAccessPermission.canModify()
                }
            if (error != null) return@use AppResult.Failure(error)
            // Original image stream → its replacement, or null to keep it (decided once per image).
            val replacements = IdentityHashMap<COSStream, PDImageXObject?>()
            val pageCount = document.numberOfPages
            for (index in 0 until pageCount) {
                currentCoroutineContext().ensureActive()
                compressPage(document, index, profile, replacements)
                val done = index + 1
                onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * done / pageCount, done, pageCount))
            }
            if (document.isEncrypted) PdfProtection.keepLimits(document)
            onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
            document.save(output)
            AppResult.Success(Unit)
        }
    }

    /** Thumbnail, content streams and images of one page. */
    private fun compressPage(
        document: PDDocument,
        index: Int,
        profile: CompressProfile,
        replacements: IdentityHashMap<COSStream, PDImageXObject?>
    ) {
        val page = document.getPage(index)
        page.cosObject.removeItem(COSName.THUMB)
        page.contentStreams.forEach { deflate(it.cosObject) }
        PageImageWalker.forEach(page, onForm = { deflate(it.cosObject) }) { found ->
            replacementFor(document, found, profile, replacements)?.let { found.resources.put(found.name, it) }
        }
    }

    /** The smaller image for [found] (computed once per image stream), or null to keep it. */
    private fun replacementFor(
        document: PDDocument,
        found: PageImage,
        profile: CompressProfile,
        replacements: IdentityHashMap<COSStream, PDImageXObject?>
    ): PDImageXObject? {
        val original = found.image.cosObject
        if (replacements.containsKey(original)) return replacements[original]
        val bytes = if (ImageRecompressor.isCandidate(found.image)) {
            ImageRecompressor.recompress(found.image, found.pageLongSide, profile)
        } else {
            null
        }
        val replacement = bytes?.let { JPEGFactory.createFromByteArray(document, it) }?.also { image ->
            // Keep tagged-PDF and layer links of the image.
            COPIED_KEYS.forEach { key -> original.getItem(key)?.let { image.cosObject.setItem(key, it) } }
        }
        replacements[original] = replacement
        return replacement
    }

    /**
     * Deflates a stream stored without any filter (some generators write page content raw).
     * Streams that already have a filter, and tiny ones, are left as they are.
     */
    private fun deflate(stream: COSStream) {
        if (stream.containsKey(COSName.FILTER) || stream.length < MIN_DEFLATE_BYTES) return
        val bytes = stream.createInputStream().use { it.readBytes() }
        stream.createOutputStream(COSName.FLATE_DECODE).use { it.write(bytes) }
    }

    /** Constants. */
    private companion object {
        const val OUTPUT_SUFFIX = "compressed"

        /** Uncompressed streams below this aren't worth deflating. */
        const val MIN_DEFLATE_BYTES = 1024L

        /** Image keys carried over to a replacement: structure parent (tags) and optional content (layers). */
        val COPIED_KEYS = listOf(COSName.STRUCT_PARENT, COSName.OC)
    }
}
