/**
 * Global library search, with optional on-demand text scanning (feature:files, P15.9).
 */
package com.paperloom.pdf.feature.files.search

import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.search.SearchQuery
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.files.FileDetailsFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Searches names immediately and reads document text only at the user's request. */
@HiltViewModel
internal class GlobalSearchViewModel @Inject constructor(
    private val files: FileRepository,
    private val documentText: DocumentSearchRepository,
    private val time: TimeSource
) : BaseViewModel<GlobalSearchState, GlobalSearchEvent, Nothing>(GlobalSearchState()) {
    private var entries = emptyList<FileEntry>()
    private var tools = emptyList<SearchTool>()
    private var listing: Job? = null
    private var scan: Job? = null

    private var visible = false

    init {
        loadFiles()
    }

    /** Applies [event] and cancels obsolete background work. */
    override fun onEvent(event: GlobalSearchEvent) {
        when (event) {
            is GlobalSearchEvent.Query -> changeQuery(event.text)
            is GlobalSearchEvent.Tab -> setState { copy(tab = event.tab) }
            is GlobalSearchEvent.Tools -> {
                tools = event.tools
                publishMatches()
            }

            GlobalSearchEvent.SearchText -> {
                setState { copy(requestedText = true) }
                startScan()
            }

            GlobalSearchEvent.StopText -> {
                scan?.cancel()
                setState {
                    copy(
                        requestedText = false,
                        scanningText = false,
                        text = emptyList(),
                        textComplete = false,
                        skippedFiles = 0,
                        limitedText = false
                    )
                }
            }

            GlobalSearchEvent.Paused -> {
                visible = false
                scan?.cancel()
                setState { copy(scanningText = false) }
            }

            GlobalSearchEvent.Resumed -> {
                visible = true
                if (!currentState.textComplete && scan?.isActive != true) startScan()
            }
            GlobalSearchEvent.Reload -> loadFiles()
        }
    }

    private fun loadFiles() {
        listing?.cancel()
        listing = viewModelScope.launch {
            setState { copy(loadingFiles = true, fileError = null) }
            when (val result = files.listPdfs()) {
                is AppResult.Success -> {
                    entries = result.value.distinctBy(FileEntry::ref)
                    setState { copy(loadingFiles = false) }
                    publishMatches()
                    startScan()
                }

                is AppResult.Failure -> setState {
                    copy(loadingFiles = false, fileError = result.error.toUiMessage())
                }
            }
        }
    }

    private fun changeQuery(query: String) {
        scan?.cancel()
        setState {
            copy(
                query = query.take(SearchLimits.QUERY_LENGTH),
                text = emptyList(),
                scanningText = false,
                textComplete = false,
                skippedFiles = 0,
                limitedText = false
            )
        }
        publishMatches()
        startScan()
    }

    private fun publishMatches() {
        val query = SearchQuery(currentState.query).normalized
        val now = time.nowMillis()
        val matchedFiles = rankedMatches(entries, query, FileEntry::displayName)
            .map { SearchFile(it, FileDetailsFormatter.details(it, now)) }
        val matchedTools = rankedMatches(tools, query, SearchTool::label, SearchTool::keywords)
        setState { copy(files = matchedFiles, tools = matchedTools) }
    }

    private fun startScan() {
        val current = currentState
        val query = SearchQuery(current.query)
        if (!visible || !current.requestedText || current.loadingFiles) return
        if (query.normalized.length < SearchLimits.MIN_TEXT_QUERY) return
        scan?.cancel()
        val candidates = (current.files.map(SearchFile::entry) + entries).distinctBy(FileEntry::ref)
        setState {
            copy(scanningText = true, text = emptyList(), skippedFiles = 0, limitedText = false, textComplete = false)
        }
        scan = viewModelScope.launch {
            delay(SearchLimits.DEBOUNCE)
            scanText(query, candidates)
        }
    }

    private suspend fun scanText(query: SearchQuery, candidates: List<FileEntry>) {
        var total = 0
        for (entry in candidates) {
            val limit = minOf(SearchLimits.PER_FILE, SearchLimits.TOTAL_TEXT - total)
            when (val result = documentText.findSnippets(entry.ref, query, limit)) {
                is AppResult.Success -> {
                    if (result.value.isNotEmpty()) {
                        val found = result.value.map { SearchText(entry, it) }
                        total += found.size
                        setState {
                            copy(text = text + found, limitedText = limitedText || found.size == limit)
                        }
                    }
                }

                is AppResult.Failure -> setState { copy(skippedFiles = skippedFiles + 1) }
            }
            if (total >= SearchLimits.TOTAL_TEXT) break
        }
        setState { copy(scanningText = false, textComplete = true) }
    }
}

/** Limits keep the optional foreground scan and snippets bounded. */
internal object SearchLimits {
    const val MIN_TEXT_QUERY = 2
    const val QUERY_LENGTH = 160
    const val DEBOUNCE = 250L
    const val PER_FILE = 8
    const val TOTAL_TEXT = 100
}

private fun <T> rankedMatches(
    values: List<T>,
    query: String,
    label: (T) -> String,
    aliases: (T) -> List<String> = { emptyList() }
): List<T> {
    if (query.isEmpty()) return emptyList()
    val words = query.split(' ')
    return values.mapNotNull { value ->
        val name = label(value)
        val score = when {
            name.startsWith(query, ignoreCase = true) -> MatchRank.StartsWith
            name.contains(query, ignoreCase = true) -> MatchRank.NameContains
            words.all { word -> name.contains(word, ignoreCase = true) } -> MatchRank.AllWords
            words.all { word -> (aliases(value) + name).any { it.contains(word, ignoreCase = true) } } ->
                MatchRank.Alias
            else -> null
        }
        score?.let { value to it }
    }.sortedWith(compareBy<Pair<T, MatchRank>> { it.second }.thenBy { label(it.first).lowercase() })
        .map { it.first }
}

private enum class MatchRank { StartsWith, NameContains, AllWords, Alias }
