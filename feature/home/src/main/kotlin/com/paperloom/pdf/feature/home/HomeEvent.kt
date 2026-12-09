/**
 * User actions and one-off effects of the Home tab (`feature:home`, P5.4).
 *
 * Events go from `HomeScreen` to `HomeViewModel.onEvent`; effects come back once through
 * `CollectEffects` (snackbars, switching to the Files tab).
 */
package com.paperloom.pdf.feature.home

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.theme.QuickAction

/** Everything the user can do on the Home screen. */
sealed interface HomeEvent {
    /** The screen came back to the foreground: refresh the greeting, listing and saved page. */
    data object Resumed : HomeEvent

    /** "Continue" on the continue-reading card. */
    data object ContinueReading : HomeEvent

    /** Opens the PDF picker from the first-use reading card. */
    data object PickReadingPdf : HomeEvent

    /** A quick-action tile was tapped. */
    data class QuickActionSelected(val action: QuickAction) : HomeEvent

    /** A Recent row was tapped. */
    data class OpenFile(val ref: PdfDocumentRef) : HomeEvent

    /** "See all" next to Recent, or "Browse files" on its empty state. */
    data object SeeAllFiles : HomeEvent

    /** A popular-tool chip was tapped. */
    data class ToolSelected(val tool: HomeTool) : HomeEvent

    /** A pinned tool was opened from Home. */
    data class OpenPinnedTool(val tool: ToolId) : HomeEvent

    /** The PRO button in the header. */
    data object Upgrade : HomeEvent

    /** The Search button in the header. */
    data object Search : HomeEvent

    /** The Create button (FAB). */
    data object OpenCreate : HomeEvent

    /** The Create sheet was swiped away, its scrim tapped or back pressed. */
    data object DismissCreate : HomeEvent

    /** A row in the Create sheet. */
    data class CreateSelected(val option: CreateOption) : HomeEvent

    /** A button on the Recent card's error view. */
    data class ErrorAction(val action: UiAction) : HomeEvent

    /**
     * The system file picker of "Import from device" returned [uri] (null when cancelled).
     * User data: never logged.
     */
    data class Imported(val uri: String?) : HomeEvent {
        /** Hides the URI (ADR-007). */
        override fun toString(): String = "Imported(${uri != null})"
    }
}

/** One-off things the screen does for the ViewModel. */
sealed interface HomeEffect {
    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : HomeEffect

    /** Switch to the Files tab (it owns the library and the file-access prompts). */
    data object OpenFiles : HomeEffect

    /** Opens the shared library and tool search destination. */
    data object OpenSearch : HomeEffect

    /** Opens the Pro paywall from the Home header. */
    data object OpenPaywall : HomeEffect

    /** Open [ref] in the viewer (P6.1). */
    data class OpenViewer(val ref: PdfDocumentRef) : HomeEffect

    /** Open a built tool (P10: tools without files open their screen, others the file picker). */
    data class OpenTool(val tool: ToolId) : HomeEffect

    /** "Import from device": open the system picker for one PDF. */
    data object PickPdf : HomeEffect
}
