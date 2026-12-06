/**
 * Screen state of the viewer (`feature:viewer`, P6.1; password dialog P6.3; search P6.5).
 *
 * Built only by `ViewerViewModel`; `ViewerScreen` renders it as is. Zoom and pan change every
 * frame during a gesture, so they live in the screen's `ViewerZoomState`; only the settled zoom is
 * reported back (to be remembered with the page).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.model.settings.ReaderPreferences
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.viewer.speech.ReadAloudState

/**
 * Everything the viewer shows.
 *
 * @property document the open PDF.
 * @property title file name for the top bar (user data, shown as is); empty if unknown.
 * @property subtitle "3 pages · 2.4 MB", or null before the document is open.
 * @property pages size of every page, in order; empty until open.
 * @property isLoading the document is being opened.
 * @property error why it couldn't be opened, or null.
 * @property passwordPrompt the password dialog (P6.3), or null when it isn't shown.
 * @property initialPage zero-based page to start on (the remembered one).
 * @property initialZoom zoom to start with (the remembered one; 1 = fit width).
 * @property currentPage zero-based page in the middle of the screen.
 * @property barsVisible top bar, dock, page pill and fast-scroll handle are shown (a tap hides
 *   them, with the system bars).
 * @property showThumbnails true when the thumbnails grid overlay (P6.4) is open.
 * @property jumpToPage zero-based page index to jump to, or null when no jump is pending.
 * @property selection current displayed text selection, if any.
 * @property search search mode (P6.5), or null when it is closed.
 * @property reader active colour, scroll and brightness preferences.
 * @property keepScreenOn keep the display awake while reading.
 * @property contents embedded outline and personal bookmarks for this PDF.
 * @property readAloud visible Read aloud player, if started from this Viewer.
 * @property readerError failed preference write shown in the sheet, if any.
 * @property showReaderSettings whether the Reader bottom sheet is visible.
 */
data class ViewerUiState(
    val document: PdfDocumentRef,
    val title: String = "",
    val subtitle: UiText? = null,
    val pages: List<PageSize> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val passwordPrompt: PasswordPrompt? = null,
    val initialPage: Int = 0,
    val initialZoom: Float = 1f,
    val currentPage: Int = 0,
    val barsVisible: Boolean = true,
    val showThumbnails: Boolean = false,
    val jumpToPage: Int? = null,
    val search: SearchUiState? = null,
    val selection: ViewerTextSelection? = null,
    val reader: ReaderPreferences = ReaderPreferences(),
    val keepScreenOn: Boolean = false,
    val showReaderSettings: Boolean = false,
    val readerError: UiMessage? = null,
    val contents: ViewerContentsState = ViewerContentsState(),
    val readAloud: ReadAloudState? = null,
    val showMore: Boolean = false,
    val showDocumentInfo: Boolean = false,
    val webLink: ViewerWebLink? = null,
    val viewTurns: Int = 0
) {
    /** Number of pages; 0 until open. */
    val pageCount: Int get() = pages.size

    /** What fills the screen. */
    val body: ViewerBody
        get() = when {
            isLoading -> ViewerBody.Loading
            passwordPrompt != null -> ViewerBody.Locked
            error != null -> ViewerBody.Error
            else -> ViewerBody.Pages
        }

    /**
     * Image model for page [index] rendered [widthPx] wide (the app's fetcher renders it).
     */
    fun pageImage(index: Int, widthPx: Int): PdfPageRequest = PdfPageRequest(document, index, widthPx)

    /** Hides the name and any typed password (ADR-007). */
    override fun toString(): String =
        "ViewerUiState(pages=$pageCount, loading=$isLoading, error=${error?.code}, " +
            "locked=${passwordPrompt != null}, page=$currentPage, thumbnails=$showThumbnails, search=$search)"
}

/**
 * The password dialog of a protected file (P6.3, canvas `Password`).
 *
 * @property password what the user has typed. Held only while the dialog is up; never logged.
 * @property remember "Remember for this file" is ticked (opt-in, off by default).
 * @property error inline message under the field after a wrong password (E22), or null.
 * @property wrongAttempts counts wrong passwords; each change shakes the field.
 * @property isChecking the typed password is being tried; the Open button shows progress.
 */
data class PasswordPrompt(
    val password: String = "",
    val remember: Boolean = false,
    val error: UiText? = null,
    val wrongAttempts: Int = 0,
    val isChecking: Boolean = false
) {
    /** Open is offered once something is typed and no attempt is running. */
    val canSubmit: Boolean get() = password.isNotEmpty() && !isChecking

    /** Never prints the password (ADR-007). */
    override fun toString(): String =
        "PasswordPrompt(remember=$remember, error=${error != null}, attempts=$wrongAttempts, checking=$isChecking)"
}

/**
 * The states of the viewer's main area. [Locked] is a protected file waiting for its password: the
 * page area stays empty under the password dialog.
 */
enum class ViewerBody { Loading, Locked, Error, Pages }
