/**
 * Coordinates outline loading and personal bookmarks for one Viewer (feature:viewer, P15.5).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.viewer.PageBookmarkRepository
import com.paperloom.pdf.core.domain.viewer.PdfOutlineRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.toUiMessage
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps read/write work in the repositories and reports changes to the Viewer state.
 * @param outlines reads the document-provided outline.
 * @param bookmarks reads and writes the local bookmark set.
 */
class ViewerContentsController @Inject constructor(
    private val outlines: PdfOutlineRepository,
    private val bookmarks: PageBookmarkRepository
) {
    private var document: PdfDocumentRef? = null
    private lateinit var scope: CoroutineScope
    private lateinit var host: ViewerContentsHost
    private var observeJob: Job? = null
    private var outlineJob: Job? = null
    private val writes = Mutex()

    /** Attaches this controller to [document] for the lifetime of [scope]. */
    internal fun attach(document: PdfDocumentRef, scope: CoroutineScope, host: ViewerContentsHost) {
        this.document = document
        this.scope = scope
        this.host = host
        observeBookmarks()
    }

    /** Opens the embedded outline using [password] if the PDF was unlocked. */
    internal fun open(password: String?) {
        host.update { copy(tab = ContentsTab.Contents) }
        readOutline(password)
    }

    /** Toggles this document's personal bookmark on [pageIndex]. */
    internal fun toggleBookmark(pageIndex: Int) {
        val doc = document ?: return
        changeBookmark { bookmarks.toggle(doc, pageIndex) }
    }

    /** Handles panel [event], using [password] when opening the PDF for its outline. */
    internal fun onEvent(event: ContentsEvent, password: String?) {
        when (event) {
            ContentsEvent.Close, is ContentsEvent.Jump -> host.update { copy(tab = null) }
            is ContentsEvent.SelectTab -> {
                host.update { copy(tab = event.tab) }
                if (event.tab == ContentsTab.Contents) readOutline(password)
            }

            is ContentsEvent.ToggleBranch -> host.update {
                val updated = if (event.index in collapsed) collapsed - event.index else collapsed + event.index
                copy(collapsed = updated)
            }

            is ContentsEvent.Remove -> {
                val doc = document ?: return
                changeBookmark { bookmarks.remove(doc, event.pageIndex) }
            }
            ContentsEvent.Retry -> if (host.state.tab == ContentsTab.Contents) {
                readOutline(password)
            } else {
                observeBookmarks()
            }
        }
    }

    private fun observeBookmarks() {
        val doc = document ?: return
        if (observeJob?.isActive == true) return
        host.update { copy(bookmarkError = null) }
        observeJob = scope.launch {
            bookmarks.observe(doc).collect { result ->
                when (result) {
                    is AppResult.Success -> host.update { copy(bookmarks = result.value, bookmarkError = null) }
                    is AppResult.Failure -> host.update { copy(bookmarkError = result.error.toUiMessage()) }
                }
            }
        }
    }

    private fun readOutline(password: String?) {
        val doc = document ?: return
        if (outlineJob?.isActive == true || host.state.entries != null) return
        host.update { copy(outlineError = null) }
        outlineJob = scope.launch {
            when (val result = outlines.outline(doc, password)) {
                is AppResult.Success -> host.update { copy(entries = result.value) }
                is AppResult.Failure -> host.update { copy(outlineError = result.error.toUiMessage()) }
            }
        }
    }

    private fun changeBookmark(change: suspend () -> AppResult<Unit>) {
        scope.launch {
            writes.withLock {
                when (val result = change()) {
                    is AppResult.Success -> observeBookmarks()
                    is AppResult.Failure -> {
                        val message = result.error.toUiMessage()
                        host.message(
                            UiText.Resource(R.string.viewer_bookmark_error, listOf(message.body, message.codeLabel))
                        )
                    }
                }
            }
        }
    }
}

/** State access owned by the Viewer ViewModel. */
internal interface ViewerContentsHost {
    /** Current Contents portion of screen state. */
    val state: ViewerContentsState

    /** Updates the Contents portion of screen state through [transform]. */
    fun update(transform: ViewerContentsState.() -> ViewerContentsState)

    /** Shows a catalogue [text] message in the Viewer. */
    fun message(text: UiText)
}
