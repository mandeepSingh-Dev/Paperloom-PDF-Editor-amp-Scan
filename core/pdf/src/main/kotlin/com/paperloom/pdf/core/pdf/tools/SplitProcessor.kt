/**
 * The Split tool's work (`core:pdf`, session 8A; screen in 8B, P8.3).
 *
 * Cuts one PDF into several new files, inside the run's temp job. Grouping ([SplitMode]): one
 * file per range, every N pages, one file per page, or by size. By size starts from an estimate
 * (the file's bytes spread evenly over its pages) and checks every written part: a part over the
 * limit with more than one page is cut in half and written again, so uneven files (one huge scan
 * page among text pages) still end up under the limit where possible. Parts are named
 * `{name}_part1.pdf`, `{name}_part2.pdf` …; with "one ZIP" they're packed into
 * `{name}_split.zip` instead (the Result screen handles a ZIP output from 8B on).
 *
 * The input is never changed and stays open until the last part is saved (parts share its page
 * content, see [PageSubsetWriter]). Bound into the worker's processor set in `di/PageToolsModule`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.tool.SplitMode
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Splits a PDF. */
internal class SplitProcessor @Inject constructor(
    private val files: FileRepository,
    private val documents: ToolDocuments,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Split)

    /**
     * Splits the first input with `input.options` ([ToolOptions.Split]; one file per page if absent).
     *
     * @return the parts in page order (or one ZIP), or E41 (no input), E01/E02, E10/E20/E27, E21,
     *   E25, E43 (a range or count that doesn't fit the file), E03, E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        val options = input.options as? ToolOptions.Split ?: ToolOptions.Split(SplitMode.SinglePages)
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val entry = when (val described = files.describeAll(listOf(ref))) {
            is AppResult.Success -> described.value.first()
            is AppResult.Failure -> return described
        }
        val base = ToolDocuments.baseName(entry.displayName)
        return runPageTool(input.tool, dispatchers, logger) {
            val opened = ArrayList<PDDocument>(1)
            try {
                documents.open(ref, input.job, INPUT_NAME, opened).flatMap { source ->
                    groups(options.mode, source.numberOfPages, entry).flatMap { grouping ->
                        val parts = writeParts(source, grouping, options.mode, Output(base, input.job), onProgress)
                        AppResult.Success(parts)
                    }
                }
            } finally {
                opened.closeAll()
            }
        }.flatMap { parts -> if (options.asZip) zip(parts, base, input.job) else AppResult.Success(parts) }
    }

    /**
     * The first grouping of 0-based page indices for [mode].
     *
     * @return the groups (never empty), or E43 for an empty, out-of-range or non-positive setting.
     */
    private fun groups(mode: SplitMode, pageCount: Int, entry: FileEntry): AppResult<List<List<Int>>> {
        val invalid = AppResult.Failure(AppError.InvalidRange(maxPage = pageCount))
        val all = List(pageCount) { it }
        return when (mode) {
            is SplitMode.Ranges -> rangeGroups(mode.ranges, pageCount)

            is SplitMode.EveryN -> if (mode.pages < 1) invalid else AppResult.Success(all.chunked(mode.pages))

            SplitMode.SinglePages -> AppResult.Success(all.map { listOf(it) })

            is SplitMode.BySize -> if (mode.maxBytes < 1) {
                invalid
            } else {
                AppResult.Success(all.chunked(pagesPerPart(mode.maxBytes, pageCount, entry.sizeBytes)))
            }
        }
    }

    /**
     * First guess of pages per part for a [maxBytes] limit: the file's size spread evenly over its
     * pages. An unknown size (-1) starts with one part; the size check halves it as needed.
     */
    private fun pagesPerPart(maxBytes: Long, pageCount: Int, sizeBytes: Long): Int {
        if (sizeBytes <= 0) return pageCount
        val perPage = (sizeBytes / pageCount).coerceAtLeast(1)
        return (maxBytes / perPage).coerceIn(1, pageCount.toLong()).toInt()
    }

    /** One group per range text; no ranges, or a blank or invalid one → E43. */
    private fun rangeGroups(ranges: List<String>, pageCount: Int): AppResult<List<List<Int>>> {
        val groups = ranges.map { text ->
            if (text.isBlank()) null else ToolDocuments.pageIndices(text, pageCount).getOrNull()
        }
        return if (groups.isEmpty() || groups.any { it == null }) {
            AppResult.Failure(AppError.InvalidRange(maxPage = pageCount))
        } else {
            AppResult.Success(groups.filterNotNull())
        }
    }

    /**
     * Writes every group as its own PDF, re-cutting oversized parts in [SplitMode.BySize].
     *
     * @return the parts, in page order.
     */
    private suspend fun writeParts(
        source: PDDocument,
        groups: List<List<Int>>,
        mode: SplitMode,
        output: Output,
        onProgress: suspend (ToolProgress) -> Unit
    ): List<ProcessedFile> {
        val job = output.job
        val total = groups.sumOf { it.size }
        val queue = ArrayDeque(groups)
        val parts = ArrayList<ProcessedFile>(groups.size)
        var done = 0
        while (queue.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val group = queue.removeFirst()
            val number = parts.size + 1
            val file = job.file("part_$number.pdf")
            PageSubsetWriter.write(source, group, file, job.directory)
            if (mode is SplitMode.BySize && group.size > 1 && file.length() > mode.maxBytes) {
                // Too big: write both halves instead (front half first, keeping page order).
                file.delete()
                val half = group.size / 2
                queue.addFirst(group.drop(half))
                queue.addFirst(group.take(half))
                continue
            }
            parts += ProcessedFile(file, ToolDocuments.outputName(output.base, "$PART_SUFFIX$number"))
            done += group.size
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * done / total, done, total))
        }
        return parts
    }

    /**
     * Packs [parts] into one ZIP (stored entries named like the parts would be).
     *
     * @return the ZIP as the only output, or E03/E05 when it can't be written.
     */
    private suspend fun zip(
        parts: List<ProcessedFile>,
        base: String,
        job: TempJob
    ): AppResult<List<ProcessedFile>> =
        runPageTool(ToolId.Split, dispatchers, logger) {
            val zip = job.file(ZIP_NAME)
            ZipOutputStream(zip.outputStream().buffered()).use { out ->
                for (part in parts) {
                    currentCoroutineContext().ensureActive()
                    out.putNextEntry(ZipEntry(entryName(part.displayName)))
                    part.file.inputStream().use { it.copyTo(out) }
                    out.closeEntry()
                }
            }
            AppResult.Success(listOf(ProcessedFile(zip, "${base}_$ZIP_SUFFIX$ZIP_EXTENSION")))
        }

    /** A ZIP entry name can't contain path separators (they would create folders, or escape one). */
    private fun entryName(displayName: String): String = displayName.replace('/', '_').replace('\\', '_')

    /** Constants. */
    private companion object {
        /** Neutral names inside the job folder (ADR-007). */
        const val INPUT_NAME = "input.pdf"
        const val ZIP_NAME = "split.zip"

        const val PART_SUFFIX = "part"
        const val ZIP_SUFFIX = "split"
        const val ZIP_EXTENSION = ".zip"
    }
}
