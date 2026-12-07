/**
 * User actions and one-off effects of the viewer (`feature:viewer`, P6.1; password P6.3, thumbnails P6.4,
 * search P6.5, report P6.6).
 *
 * Events go from `ViewerScreen` to `ViewerViewModel.onEvent`; effects come back once through
 * `CollectEffects` (snackbars, leaving the screen).
 */
package com.paperloom.pdf.feature.viewer

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R as UiR
import com.paperloom.pdf.core.ui.error.UiAction

/** Everything the user can do in the viewer. */
sealed interface ViewerEvent {
    /** The page in the middle of the screen changed to [index] (zero-based). */
    data class PageChanged(val index: Int) : ViewerEvent

    /** A pinch or double tap settled at [zoom] (1 = fit width). */
    data class ZoomChanged(val zoom: Float) : ViewerEvent

    /** A single tap on the pages: show or hide the bars. */
    data object ToggleBars : ViewerEvent

    /** The screen went to the background or is closing: save the reading position now. */
    data object Paused : ViewerEvent

    /** The back arrow in the top bar. */
    data object Back : ViewerEvent

    /** A top-bar or dock button whose feature comes in a later step. */
    data class ToolSelected(val tool: ViewerTool) : ViewerEvent

    /**
     * Thumbnails grid and page jumps (P6.4). Grouped so the ViewModel handles them in one branch
     * (`afterThumbnailEvent`), which keeps `onEvent` within Detekt's complexity limit.
     */
    sealed interface Thumbnails : ViewerEvent

    /** Open the thumbnails grid (P6.4) from the page pill. */
    data object OpenThumbnails : Thumbnails

    /** Close the thumbnails grid (P6.4). */
    data object ThumbnailsClosed : Thumbnails

    /** Jump to page [index] requested from the thumbnails grid (P6.4). */
    data class PageJumpRequested(val index: Int) : Thumbnails

    /** Reset [ViewerUiState.jumpToPage] after scrolling the list. */
    data object JumpHandled : Thumbnails

    /** A button on the error view. */
    data class ErrorAction(val action: UiAction) : ViewerEvent

    /** Actions in the password dialog (P6.3). */
    sealed interface Password : ViewerEvent {
        /** The user edited the password. */
        class Changed(val password: String) : Password {
            /** Never prints the password (ADR-007); a plain class, so no generated data-class toString. */
            override fun toString(): String = "Password.Changed"
        }

        /** "Remember for this file" was ticked or unticked. */
        data class RememberChanged(val remember: Boolean) : Password

        /** Open, or the keyboard's Done key. */
        data object Submit : Password

        /** Cancel, back or a tap outside: leave the viewer. */
        data object Cancel : Password
    }

    /** Actions while searching the document (P6.5, canvas `ViewerSearch`); handled by `DocumentSearcher`. */
    sealed interface Search : ViewerEvent {
        /** The user edited the search text. */
        class QueryChanged(val text: String) : Search {
            /** Never prints the typed words (ADR-007). */
            override fun toString(): String = "Search.QueryChanged"
        }

        /** The "Aa" (match case) chip. */
        data object MatchCaseToggled : Search

        /** The "Whole word" chip. */
        data object WholeWordToggled : Search

        /** The ↓ button or the keyboard's search key: next match (wraps to the first). */
        data object Next : Search

        /** The ↑ button: previous match (wraps to the last). */
        data object Previous : Search

        /** A row of the results sheet: make match [index] current. */
        data class ResultTapped(val index: Int) : Search

        /** The sheet's handle: show or hide the results list. */
        data object ResultsToggled : Search

        /** "Try again" after a failed search. */
        data object Retry : Search

        /** "Run OCR" on a scanned PDF without text (P15.1). */
        data object RunOcr : Search

        /** Back arrow or system back: leave search mode. */
        data object Close : Search
    }
}

/** One-off things the screen does for the ViewModel. */
sealed interface ViewerEffect {
    /** Delivers [text] to the clipboard or share sheet according to [share]. Never logs it. */
    class UseSelectedText(val text: String, val share: Boolean) : ViewerEffect

    /** Opens Translate with an opaque in-memory selection handle. */
    class TranslateSelection(val draftId: String) : ViewerEffect

    /** Sends [selection] to Annotate; [passwordId] is its optional in-memory password handle. */
    data class HighlightSelection(
        val selection: ViewerTextSelection,
        val passwordId: String? = null
    ) : ViewerEffect {
        override fun toString(): String = "HighlightSelection(<redacted>)"
    }

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : ViewerEffect

    /** Opens Make Searchable for this document. */
    data object OpenOcr : ViewerEffect

    /** Leave the viewer. */
    data object Close : ViewerEffect

    /** Open the share sheet with an error report for [code] (the Report action, P6.6). */
    data class ShareReport(val code: ErrorCode) : ViewerEffect

    /**
     * Open this document in Annotate (P11.3, the dock's Annotate button).
     *
     * @property passwordId a `ToolSecretStore` id for the password that opened the file, or null
     *   for an unprotected file (ADR-010: never the password itself).
     */
    data class OpenAnnotate(val passwordId: String?) : ViewerEffect {
        /** Hides the handle (ADR-007). */
        override fun toString(): String = "OpenAnnotate(<redacted>)"
    }

    /**
     * Open this document in Fill & Sign (P12.2, the dock's Sign button).
     *
     * @property passwordId a `ToolSecretStore` id for the password that opened the file, or null
     *   (ADR-010: never the password itself).
     */
    data class OpenSign(val passwordId: String?) : ViewerEffect {
        /** Hides the handle (ADR-007). */
        override fun toString(): String = "OpenSign(<redacted>)"
    }
}

/**
 * Buttons of the top bar and the dock (canvas `Viewer`). Pages opens the thumbnails grid (P6.4),
 * Search opens document search (P6.5), Annotate and Sign open their editors, and Reader opens
 * reading preferences (P15.3). Outline opens Contents and Bookmark toggles the current page (P15.5).
 *
 * @property label text under the dock icon, or the button's content description.
 * @property icon stroke icon.
 * @property inDock true for the five dock items, false for the top-bar buttons.
 */
enum class ViewerTool(@param:StringRes val label: Int, @param:DrawableRes val icon: Int, val inDock: Boolean) {
    Search(R.string.viewer_cd_search, UiR.drawable.ic_search, inDock = false),
    Bookmark(R.string.viewer_cd_bookmark, R.drawable.ic_viewer_bookmark, inDock = false),
    More(R.string.viewer_cd_more, UiR.drawable.ic_more_vert, inDock = false),
    Pages(R.string.viewer_dock_pages, R.drawable.ic_viewer_pages, inDock = true),
    Outline(R.string.viewer_dock_outline, R.drawable.ic_viewer_outline, inDock = true),
    Annotate(R.string.viewer_dock_annotate, R.drawable.ic_viewer_annotate, inDock = true),
    Sign(R.string.viewer_dock_sign, R.drawable.ic_viewer_sign, inDock = true),
    Reader(R.string.viewer_dock_reader, R.drawable.ic_viewer_reader, inDock = true)
}
