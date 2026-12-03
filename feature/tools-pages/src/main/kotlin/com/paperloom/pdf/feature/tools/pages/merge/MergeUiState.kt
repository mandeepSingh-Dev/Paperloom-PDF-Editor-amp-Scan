/**
 * State, events and effects of the Merge screen (`feature:tools-pages`, P8.1, canvas `Merge`).
 *
 * The screen keeps the files in merge order, each with its page selection, plus the three
 * switches. Everything the composables show is derived here (button text, summary line, why the
 * button is off), so the screen only renders (CLAUDE.md "no logic in composables").
 */
package com.paperloom.pdf.feature.tools.pages.merge

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.MergeFile
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.feature.tools.pages.R

/**
 * One file in the merge list.
 *
 * @property ref the file. Never logged.
 * @property name its display name, or null while loading / when it can't be read.
 * @property sizeBytes its size, or -1 when unknown.
 * @property pageCount its page count, or null while loading / when it can't be read (e.g. it needs
 *   a password).
 * @property pages the chosen pages as range text ("1-3, 7"), "" for all pages.
 * @property selectedPages how many pages [pages] selects, or null when unknown.
 * @property error why the file can't be merged (catalogue title, e.g. "Password required"), or null.
 */
data class MergeItem(
    val ref: PdfDocumentRef,
    val name: String? = null,
    val sizeBytes: Long = -1,
    val pageCount: Int? = null,
    val pages: String = "",
    val selectedPages: Int? = null,
    val error: UiText? = null
) {
    /** Stable list key (a file is picked at most once). */
    val key: String get() = ref.uri

    /** True when every page is taken. */
    val allPages: Boolean get() = pages.isBlank()

    /** Thumbnail of the first page. */
    val thumbnail: PdfThumbnailRequest get() = PdfThumbnailRequest(ref)

    /** "24 pages", the error, or "" while unknown. */
    val details: UiText
        get() = error ?: pageCount?.let { UiText.Plural(R.plurals.merge_pages, it, listOf(it)) } ?: UiText.Raw("")

    /** The purple chip: "All pages" or "Pages 1–3". */
    val rangeLabel: UiText
        get() = if (allPages) {
            UiText.Resource(R.string.merge_all_pages)
        } else {
            UiText.Resource(R.string.merge_some_pages, listOf(pages))
        }

    /** Pages can be picked once the page count is known. */
    val canPickPages: Boolean get() = pageCount != null && error == null

    /** Hides the name and URI (ADR-007). */
    override fun toString(): String = "MergeItem(pages=$pageCount, all=$allPages)"
}

/**
 * The page picker sheet for one file.
 *
 * @property key the file's [MergeItem.key].
 * @property name the file name for the sheet title (user data).
 * @property pageCount pages in the file.
 * @property text what the user has typed so far.
 * @property error the range error (E43 body) after a failed Done, or null.
 * @property shakeTrigger bumped on every failed Done.
 */
data class PageRangeEditor(
    val key: String,
    val name: String,
    val pageCount: Int,
    val text: String,
    val error: UiText? = null,
    val shakeTrigger: Int = 0
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "PageRangeEditor(pages=$pageCount)"
}

/**
 * Everything the Merge screen shows.
 *
 * @property tool the Merge tool (min/max files, group gradient).
 * @property items the files in merge order.
 * @property isLoading names, sizes and page counts are being read.
 * @property bookmarkEachFile "Bookmark each file by name".
 * @property blankPageBetween "Blank page between files".
 * @property makeA4 "Make every page A4".
 * @property editor the open page picker, or null.
 * @property validationError a problem shown above the button (catalogue title), or null.
 * @property shakeTrigger bumped on every failed Start.
 * @property isStarting the files are being checked before Processing.
 */
data class MergeUiState(
    val tool: Tool,
    val items: List<MergeItem>,
    val isLoading: Boolean = true,
    val bookmarkEachFile: Boolean = true,
    val blankPageBetween: Boolean = false,
    val makeA4: Boolean = false,
    val editor: PageRangeEditor? = null,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** Files still needed before the button turns on (0 when enough). */
    private val missingFiles: Int get() = (tool.minFiles - items.size).coerceAtLeast(0)

    /** True when the button may be pressed. */
    val canStart: Boolean get() = !isLoading && missingFiles == 0 && !isStarting

    /** "Merge 3 files". */
    val ctaText: UiText get() = UiText.Plural(R.plurals.merge_cta, items.size, listOf(items.size))

    /** "Add 1 more file to merge" while there are too few files, else null. */
    val disabledReason: UiText?
        get() = missingFiles.takeIf { it > 0 }?.let { UiText.Plural(R.plurals.merge_need_more, it, listOf(it)) }

    /** True when another file can be added (below the tool's maximum). */
    val canAddFiles: Boolean get() = items.size < tool.maxFiles

    /** "3 files · 36 pages · about 7.1 MB", leaving out what isn't known yet; null while loading. */
    val summary: UiText?
        get() {
            if (isLoading) return null
            val files = UiText.Plural(R.plurals.merge_files, items.size, listOf(items.size))
            val pages = items.map { it.selectedPages }
                .takeIf { counts -> counts.all { it != null } }
                ?.sumOf { it ?: 0 }
                ?.let { UiText.Plural(R.plurals.merge_pages, it, listOf(it)) }
            val size = items.takeIf { list -> list.all { it.sizeBytes >= 0 } }
                ?.sumOf { it.sizeBytes }
                ?.let { UiText.Resource(R.string.merge_about_size, listOf(UiText.FileSize(it))) }
            val parts = listOfNotNull(files, pages, size)
            return when (parts.size) {
                1 -> files
                2 -> UiText.Resource(R.string.merge_summary_two, parts)
                else -> UiText.Resource(R.string.merge_summary_three, parts)
            }
        }

    /** The options handed to the processor (`core:pdf` MergeProcessor), in merge order. */
    val options: ToolOptions.Merge
        get() = ToolOptions.Merge(
            files = items.map { MergeFile(pages = it.pages) },
            bookmarkEachFile = bookmarkEachFile,
            blankPageBetween = blankPageBetween,
            makeA4 = makeA4
        )

    /** Hides file names and URIs (ADR-007). */
    override fun toString(): String = "MergeUiState(${items.size} files, loading=$isLoading)"
}

/** User actions on the Merge screen. */
sealed interface MergeEvent {
    /** A drag (or a TalkBack "Move up/down") moved the file at [from] to [to]. */
    data class Move(val from: Int, val to: Int) : MergeEvent

    /** ✕ on a file. */
    data class Remove(val key: String) : MergeEvent

    /** A tap on a file: open its page picker. */
    data class PickPages(val key: String) : MergeEvent

    /** Typing in the page picker. */
    data class PagesChanged(val text: String) : MergeEvent

    /** "Use all pages" in the page picker. */
    data object UseAllPages : MergeEvent

    /** "Done" in the page picker. */
    data object ConfirmPages : MergeEvent

    /** The page picker was dismissed without Done. */
    data object DismissPages : MergeEvent

    /** "Bookmark each file by name". */
    data class SetBookmarks(val on: Boolean) : MergeEvent

    /** "Blank page between files". */
    data class SetBlankPage(val on: Boolean) : MergeEvent

    /** "Make every page A4". */
    data class SetA4(val on: Boolean) : MergeEvent

    /** "Add files" in the header. */
    data object AddFiles : MergeEvent

    /** The bottom button. */
    data object Start : MergeEvent
}

/** One-off effects of the Merge screen. */
sealed interface MergeEffect {
    /** Hand the job to Processing with the files in merge order and the chosen options. */
    data class Start(val files: List<PdfDocumentRef>, val options: ToolOptions.Merge) : MergeEffect

    /** Open the picker with the current files preselected. */
    data class AddFiles(val files: List<PdfDocumentRef>) : MergeEffect
}
