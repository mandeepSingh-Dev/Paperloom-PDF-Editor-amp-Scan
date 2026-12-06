/**
 * State and events for Contents and My bookmarks (feature:viewer, P15.5).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.pdf.PdfOutlineEntry
import com.paperloom.pdf.core.ui.error.UiMessage

/** Tabs within the Contents screen. */
enum class ContentsTab { Contents, Bookmarks }

/**
 * Contents overlay and bookmark indicator state for the open PDF.
 *
 * @property tab visible tab, or null when returning to the pages.
 * @property entries embedded outline in display order, or null before it loads.
 * @property collapsed positions of outline headings whose descendants are hidden.
 * @property outlineError PDF outline read failure.
 * @property bookmarks local zero-based page bookmarks, or null while loading.
 * @property bookmarkError local bookmark read failure.
 */
@Immutable
data class ViewerContentsState(
    val tab: ContentsTab? = null,
    val entries: List<PdfOutlineEntry>? = null,
    val collapsed: Set<Int> = emptySet(),
    val outlineError: UiMessage? = null,
    val bookmarks: Set<Int>? = null,
    val bookmarkError: UiMessage? = null
)

/** User actions in the Contents overlay. */
sealed interface ContentsEvent : ViewerEvent {
    /** Closes Contents and returns to the PDF. */
    data object Close : ContentsEvent

    /** Opens the requested [tab]. */
    data class SelectTab(val tab: ContentsTab) : ContentsEvent

    /** Expands or collapses the branches at [index] in the flattened outline. */
    data class ToggleBranch(val index: Int) : ContentsEvent

    /** Goes to [pageIndex] and closes the overlay. */
    data class Jump(val pageIndex: Int) : ContentsEvent

    /** Removes the personal bookmark on [pageIndex]. */
    data class Remove(val pageIndex: Int) : ContentsEvent

    /** Retries loading the active tab. */
    data object Retry : ContentsEvent
}
