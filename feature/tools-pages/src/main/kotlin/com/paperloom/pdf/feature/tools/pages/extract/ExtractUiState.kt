/**
 * State, events and effects of the Extract pages screen (`feature:tools-pages`, P8.4, canvas
 * `Extract`).
 *
 * The page grid and the range field show one selection: tapping a page rewrites the field
 * ("1–3, 7"), typing valid ranges re-selects the grid. Everything the composables show is derived
 * here (button text, chip highlight, "4 selected"), so the screen only renders.
 */
package com.paperloom.pdf.feature.tools.pages.extract

import com.paperloom.pdf.core.common.pagerange.PageRangeFormatter
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/** The quick selection chips above the grid (canvas: All · Odd · Even · Clear). */
enum class QuickSelection { All, Odd, Even, Clear }

/**
 * Everything the Extract screen shows.
 *
 * @property tool the Extract pages tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name, size and page count once read; null while loading or after a failure.
 * @property loadError why the file can't be used (catalogue message with actions), or null.
 * @property selected chosen 1-based pages.
 * @property rangeText what the range field shows: the selection as "1–3, 7", or what the user is
 *   typing.
 * @property rangeError E43 body under the field after Done / Start with invalid text, or null.
 * @property rangeTextValid false while the typed text isn't valid ranges (the grid then keeps the
 *   last valid selection, and Start shows the error).
 * @property onePerPage "One PDF per page" instead of "One PDF".
 * @property validationError a problem shown above the button (catalogue title), or null.
 * @property shakeTrigger bumped on every failed Start or Done (field and line shake).
 * @property isStarting the file is being checked before Processing.
 */
data class ExtractUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: PagesToolFile? = null,
    val loadError: UiMessage? = null,
    val selected: Set<Int> = emptySet(),
    val rangeText: String = "",
    val rangeError: UiText? = null,
    val rangeTextValid: Boolean = true,
    val onePerPage: Boolean = false,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** Name, size and page count are still being read. */
    val isLoading: Boolean get() = file == null && loadError == null

    /** Pages in the file (0 until loaded). */
    val pageCount: Int get() = file?.pageCount ?: 0

    /** True when the button may be pressed. */
    val canStart: Boolean get() = file != null && selected.isNotEmpty() && !isStarting

    /** "Extract 4 pages", or "Extract pages" with nothing selected. */
    val ctaText: UiText
        get() = if (selected.isEmpty()) {
            UiText.Resource(R.string.extract_cta_none)
        } else {
            UiText.Plural(R.plurals.extract_cta, selected.size, listOf(selected.size))
        }

    /** "Select pages to extract" while nothing is selected (the button says why it's off). */
    val disabledReason: UiText?
        get() = if (file != null && selected.isEmpty()) UiText.Resource(R.string.extract_select_pages) else null

    /** "4 selected" next to the field. */
    val selectedLabel: UiText
        get() = UiText.Resource(R.string.extract_selected_count, listOf(selected.size))

    /** The chip whose selection matches exactly (highlighted), or null. */
    val activeQuickSelection: QuickSelection?
        get() = QuickSelection.entries.firstOrNull { quick -> file != null && pagesFor(quick, pageCount) == selected }

    /** "Report.pdf · 12 pages" under the title, once loaded. */
    val subtitle: UiText? get() = file?.summary

    /** The options handed to `core:pdf` ExtractProcessor ("1-3,7"). */
    val options: ToolOptions.Extract
        get() = ToolOptions.Extract(pages = PageRangeFormatter.format(selected), onePerPage = onePerPage)

    /** Hides the file (ADR-007). */
    override fun toString(): String =
        "ExtractUiState(pages=$pageCount, selected=${selected.size}, onePerPage=$onePerPage, error=${loadError?.code})"

    /** Page sets of the quick chips. */
    companion object {
        /** The 1-based pages [quick] selects in a file of [pageCount] pages. */
        fun pagesFor(quick: QuickSelection, pageCount: Int): Set<Int> {
            val all = 1..pageCount
            return when (quick) {
                QuickSelection.All -> all.toSet()
                QuickSelection.Odd -> all.filter { it % 2 == 1 }.toSet()
                QuickSelection.Even -> all.filter { it % 2 == 0 }.toSet()
                QuickSelection.Clear -> emptySet()
            }
        }
    }
}

/** User actions on the Extract screen. */
sealed interface ExtractEvent {
    /** A tap on page [page] (1-based). */
    data class TogglePage(val page: Int) : ExtractEvent

    /** One of the quick chips. */
    data class Quick(val selection: QuickSelection) : ExtractEvent

    /** Typing in the range field. */
    data class RangeChanged(val text: String) : ExtractEvent

    /** The keyboard's Done in the range field. */
    data object RangeDone : ExtractEvent

    /** "One PDF" (false) or "One PDF per page" (true). */
    data class SetOnePerPage(val onePerPage: Boolean) : ExtractEvent

    /** A button on the load error (Retry reads the file again; the others go back to the picker). */
    data class ErrorAction(val action: UiAction) : ExtractEvent

    /** The bottom button. */
    data object Start : ExtractEvent
}

/** One-off effects of the Extract screen. */
sealed interface ExtractEffect {
    /** Hand the job to Processing. */
    data class Start(val file: PdfDocumentRef, val options: ToolOptions.Extract) : ExtractEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start(onePerPage=${options.onePerPage})"
    }

    /** Leave the screen (back to the picker) after a load error. */
    data object Back : ExtractEffect
}
