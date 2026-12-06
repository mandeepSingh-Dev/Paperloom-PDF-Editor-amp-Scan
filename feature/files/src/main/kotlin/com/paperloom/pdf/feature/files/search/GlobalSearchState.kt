/**
 * Global search results and state (feature:files, P15.9).
 */
package com.paperloom.pdf.feature.files.search

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.UiMessage

/** Result tabs matching the global search canvas. */
internal enum class SearchTab { All, Files, Text, Tools }

/** Localized searchable metadata for a built tool. */
internal data class SearchTool(val id: ToolId, val label: String, val keywords: List<String>)

/** A file name result and its formatted details. */
internal data class SearchFile(val entry: FileEntry, val details: UiText)

/** A result inside the PDF. [match] redacts the snippet from diagnostics. */
internal data class SearchText(val entry: FileEntry, val match: SearchMatch)

/**
 * Global search presentation.
 * @property query typed search text, retained only in the screen.
 * @property tab selected result filter.
 * @property files filename matches in relevance order.
 * @property tools tool matches in relevance order.
 * @property text snippets discovered after the user requests a PDF text search.
 * @property loadingFiles library listing is being loaded.
 * @property fileError catalogue failure while loading the library.
 * @property requestedText user opted in to searching PDF contents in this screen.
 * @property scanningText a debounced text scan is active.
 * @property textComplete result set has finished scanning.
 * @property skippedFiles protected or unreadable PDFs encountered in the scan.
 * @property limitedText a result cap was reached.
 */
@Immutable
internal data class GlobalSearchState(
    val query: String = "",
    val tab: SearchTab = SearchTab.All,
    val files: List<SearchFile> = emptyList(),
    val tools: List<SearchTool> = emptyList(),
    val text: List<SearchText> = emptyList(),
    val loadingFiles: Boolean = true,
    val fileError: UiMessage? = null,
    val requestedText: Boolean = false,
    val scanningText: Boolean = false,
    val textComplete: Boolean = false,
    val skippedFiles: Int = 0,
    val limitedText: Boolean = false
) {
    /** Keep search queries and matches out of logs. */
    override fun toString(): String = "GlobalSearchState(tab=$tab, files=${files.size}, scanning=$scanningText)"
}

/** User inputs and foreground changes in global search. */
internal sealed interface GlobalSearchEvent {
    /** Updates the query without exposing it in diagnostics. */
    class Query(val text: String) : GlobalSearchEvent

    /** Selects a result filter. */
    data class Tab(val tab: SearchTab) : GlobalSearchEvent

    /** Supplies localized tool names from the screen's current resources. */
    data class Tools(val tools: List<SearchTool>) : GlobalSearchEvent

    /** Opts into the cancellable document-text search. */
    data object SearchText : GlobalSearchEvent

    /** Disables document-text searching for this session. */
    data object StopText : GlobalSearchEvent

    /** Cancels scanning while the destination is not visible. */
    data object Paused : GlobalSearchEvent

    /** Restarts an incomplete requested scan when returning to the destination. */
    data object Resumed : GlobalSearchEvent

    /** Requests the current accessible file list again. */
    data object Reload : GlobalSearchEvent
}
