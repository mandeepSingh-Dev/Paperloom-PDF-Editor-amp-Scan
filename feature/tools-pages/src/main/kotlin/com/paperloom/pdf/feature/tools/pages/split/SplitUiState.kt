/**
 * State, events and effects of the Split screen (`feature:tools-pages`, P8.3, canvas `Split`).
 *
 * Four ways to group pages (by ranges, every N pages, single pages, by file size), a preview strip
 * with a cut mark between parts, the output naming line and Separate PDFs / One ZIP. In "By ranges"
 * the parts always cover the file from page 1 to the end: they're kept as cuts ("after page 3"),
 * so tapping between two pages in the strip adds or removes a cut, "+ Add range" halves the
 * longest part and ✕ joins a part to its neighbour. Everything the composables show is derived
 * here (parts, button text, helper line, names), so the screen only renders.
 */
package com.paperloom.pdf.feature.tools.pages.split

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.SplitMode
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/** The four mode tiles, in canvas order. */
enum class SplitChoice { Ranges, EveryN, Single, BySize }

/**
 * One row of "By ranges" ("File 2 · Pages 4 to 8").
 *
 * @property index 0-based part.
 * @property from first page (1-based).
 * @property to last page (1-based).
 */
data class SplitRangeRow(val index: Int, val from: Int, val to: Int) {
    /** "File 2". */
    val name: UiText get() = UiText.Resource(R.string.split_range_name, listOf(index + 1))
}

/**
 * Everything the Split screen shows.
 *
 * @property tool the Split tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name, size and page count once read; null while loading or after a failure.
 * @property loadError why the file can't be used (catalogue message with actions), or null.
 * @property choice the selected mode tile.
 * @property cuts "By ranges": 1-based pages after which a new file starts, ascending, each in
 *   1 until the page count.
 * @property everyN "Every N pages": pages per file as last chosen (clamped to the file).
 * @property sizeIndex "By file size": index into [SIZE_LIMITS_MB].
 * @property asZip deliver one ZIP instead of separate PDFs.
 * @property validationError a problem shown above the button (catalogue title), or null.
 * @property shakeTrigger bumped on every failed Start.
 * @property isStarting the file is being checked before Processing.
 */
data class SplitUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: PagesToolFile? = null,
    val loadError: UiMessage? = null,
    val choice: SplitChoice = SplitChoice.Ranges,
    val cuts: List<Int> = emptyList(),
    val everyN: Int = DEFAULT_EVERY_N,
    val sizeIndex: Int = DEFAULT_SIZE_INDEX,
    val asZip: Boolean = false,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** Name, size and page count are still being read. */
    val isLoading: Boolean get() = file == null && loadError == null

    /** Pages in the file (0 until loaded). */
    val pageCount: Int get() = file?.pageCount ?: 0

    /** Largest "every N" that still makes two files. */
    val maxEveryN: Int get() = (pageCount - 1).coerceAtLeast(1)

    /** [everyN] clamped to this file. */
    val effectiveEveryN: Int get() = everyN.coerceIn(1, maxEveryN)

    /** The chosen size limit in bytes. */
    val maxBytes: Long get() = SIZE_LIMITS_MB[sizeIndex.coerceIn(SIZE_LIMITS_MB.indices)] * BYTES_PER_MB

    /**
     * Pages per part for "By file size": the processor's first estimate (the file's bytes spread
     * evenly over its pages; it re-cuts any part that still ends up too big), or null when the
     * size is unknown.
     */
    private val pagesPerSizedPart: Int?
        get() {
            val size = file?.sizeBytes ?: return null
            if (size <= 0 || pageCount < 1) return null
            val perPage = (size / pageCount).coerceAtLeast(1)
            return (maxBytes / perPage).coerceIn(1, pageCount.toLong()).toInt()
        }

    /** The parts as 1-based page ranges, in page order (what the strip and the rows show). */
    val parts: List<IntRange>
        get() {
            val count = pageCount
            if (count < 1) return emptyList()
            val all = 1..count
            return when (choice) {
                SplitChoice.Ranges -> (listOf(0) + cuts + count).zipWithNext { last, end -> (last + 1)..end }
                SplitChoice.EveryN -> all.chunked(effectiveEveryN).map { it.first()..it.last() }
                SplitChoice.Single -> all.map { it..it }
                SplitChoice.BySize -> all.chunked(pagesPerSizedPart ?: count).map { it.first()..it.last() }
            }
        }

    /** Pages after which the strip draws a cut mark. */
    val cutMarks: Set<Int> get() = parts.dropLast(1).map { it.last }.toSet()

    /** The rows of "By ranges". */
    val rangeRows: List<SplitRangeRow>
        get() = parts.mapIndexed { index, range -> SplitRangeRow(index, range.first, range.last) }

    /** "+ Add range" works while some part still has two pages or more. */
    val canAddRange: Boolean get() = parts.any { it.last > it.first }

    /** ✕ on a row works while there are at least two parts. */
    val canRemoveRange: Boolean get() = parts.size > 1

    /** True when the size limit is known to leave the whole file in one part. */
    private val sizeFitsInOne: Boolean
        get() = choice == SplitChoice.BySize && pagesPerSizedPart != null && parts.size < 2

    /** True when the button may be pressed. */
    val canStart: Boolean
        get() = file != null && pageCount > 1 && !isStarting && !sizeFitsInOne &&
            (choice == SplitChoice.BySize || parts.size > 1)

    /** "Split into 3 files" ("Split into about 3 files" by size; "Split by size" when unknown). */
    val ctaText: UiText
        get() = when {
            choice != SplitChoice.BySize -> UiText.Plural(R.plurals.split_cta, parts.size, listOf(parts.size))
            pagesPerSizedPart == null -> UiText.Resource(R.string.split_cta_by_size)
            else -> UiText.Plural(R.plurals.split_cta_about, parts.size, listOf(parts.size))
        }

    /** Why the button is off, or null. */
    val disabledReason: UiText?
        get() = when {
            file == null || canStart || isStarting -> null
            pageCount < 2 -> UiText.Resource(R.string.split_one_page)
            sizeFitsInOne -> UiText.Resource(R.string.split_size_fits, listOf(sizeLabel))
            else -> UiText.Resource(R.string.split_add_cut)
        }

    /** "2 MB", the selected size limit. */
    val sizeLabel: UiText get() = sizeLabel(sizeIndex)

    /** The line under the preview for the modes without range rows, or null for "By ranges". */
    val helper: UiText?
        get() {
            val count = pageCount
            val files = UiText.Plural(R.plurals.split_files, parts.size, listOf(parts.size))
            return when (choice) {
                SplitChoice.Ranges -> null

                SplitChoice.EveryN -> {
                    val pages = UiText.Plural(R.plurals.split_pages, count, listOf(count))
                    val each = UiText.Plural(R.plurals.split_pages, effectiveEveryN, listOf(effectiveEveryN))
                    val even = count % effectiveEveryN == 0
                    val res = if (even) R.string.split_helper_every else R.string.split_helper_every_rest
                    UiText.Resource(res, listOf(pages, files, each))
                }

                SplitChoice.Single -> UiText.Plural(R.plurals.split_helper_single, count, listOf(count))

                SplitChoice.BySize -> if (pagesPerSizedPart == null) {
                    UiText.Resource(R.string.split_helper_size_unknown, listOf(sizeLabel))
                } else {
                    UiText.Resource(R.string.split_helper_size, listOf(files, sizeLabel))
                }
            }
        }

    /** "Named Report_part1.pdf, part2…" or "Saved as Report_split.zip". */
    val namingLine: UiText?
        get() {
            val base = file?.baseName ?: return null
            return if (asZip) {
                UiText.Resource(R.string.split_named_zip, listOf(base))
            } else {
                UiText.Resource(R.string.split_named_parts, listOf(base))
            }
        }

    /** "Report.pdf · 12 pages · 5.8 MB" under the title, once loaded. */
    val subtitle: UiText? get() = file?.summary

    /** The options handed to `core:pdf` SplitProcessor. */
    val options: ToolOptions.Split
        get() {
            val mode = when (choice) {
                SplitChoice.Ranges -> SplitMode.Ranges(
                    parts.map { if (it.first == it.last) "${it.first}" else "${it.first}-${it.last}" }
                )
                SplitChoice.EveryN -> SplitMode.EveryN(effectiveEveryN)
                SplitChoice.Single -> SplitMode.SinglePages
                SplitChoice.BySize -> SplitMode.BySize(maxBytes)
            }
            return ToolOptions.Split(mode = mode, asZip = asZip)
        }

    /** Hides the file (ADR-007). */
    override fun toString(): String =
        "SplitUiState(pages=$pageCount, $choice, parts=${parts.size}, zip=$asZip, error=${loadError?.code})"

    /** Defaults and the size choices. */
    companion object {
        /** "Every 4 pages" (canvas). */
        const val DEFAULT_EVERY_N = 4

        /** Size limits offered as chips, in MB. */
        val SIZE_LIMITS_MB: List<Long> = listOf(1L, 2L, 5L, 10L)

        /** 2 MB (canvas: "Max 2 MB each"). */
        const val DEFAULT_SIZE_INDEX = 1

        /** Decimal megabytes, matching how Android shows file sizes ("2.0 MB"). */
        const val BYTES_PER_MB = 1_000_000L

        /** "5 MB" for chip [index]. */
        fun sizeLabel(index: Int): UiText =
            UiText.Resource(R.string.split_size_mb, listOf(SIZE_LIMITS_MB[index.coerceIn(SIZE_LIMITS_MB.indices)]))
    }
}

/** User actions on the Split screen. */
sealed interface SplitEvent {
    /** A mode tile. */
    data class Choose(val choice: SplitChoice) : SplitEvent

    /** A tap between page [afterPage] and the next in the strip ("By ranges" only). */
    data class ToggleCut(val afterPage: Int) : SplitEvent

    /** "+ Add range". */
    data object AddRange : SplitEvent

    /** ✕ on range row [index]. */
    data class RemoveRange(val index: Int) : SplitEvent

    /** The "Pages per file" slider. */
    data class SetEveryN(val pages: Int) : SplitEvent

    /** A size chip. */
    data class SetSize(val index: Int) : SplitEvent

    /** Separate PDFs (false) or One ZIP (true). */
    data class SetZip(val asZip: Boolean) : SplitEvent

    /** A button on the load error (Retry reads the file again; the others go back to the picker). */
    data class ErrorAction(val action: UiAction) : SplitEvent

    /** The bottom button. */
    data object Start : SplitEvent
}

/** One-off effects of the Split screen. */
sealed interface SplitEffect {
    /** Hand the job to Processing. */
    data class Start(val file: PdfDocumentRef, val options: ToolOptions.Split) : SplitEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start(zip=${options.asZip})"
    }

    /** Leave the screen (back to the picker) after a load error. */
    data object Back : SplitEffect
}
