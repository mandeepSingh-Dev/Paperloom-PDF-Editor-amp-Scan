/**
 * Binds selection actions to one viewer session (feature:viewer, P15.2).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Loads glyphs on demand and keeps the selected source text out of screen state. */
internal class ViewerSelectionController(
    private val repository: DocumentSearchRepository,
    private val document: PdfDocumentRef,
    private val scope: CoroutineScope,
    private val update: (ViewerTextSelection?) -> Unit,
    private val effect: (ViewerEffect) -> Unit,
    private val stageTranslation: (String) -> String
) {
    private var selected: SelectedPdfWords? = null
    private var geometry: ViewerTextSelection? = null
    private var pending: Job? = null

    /** Dispatches [event] using [password] only for the PDF text read. */
    fun handle(event: TextSelectionEvent, password: String?) {
        when (event) {
            is TextSelectionEvent.Start -> start(event.pageIndex, password, event)
            is TextSelectionEvent.StartAtBeginning -> start(event.pageIndex, password, position = null)
            is TextSelectionEvent.Move -> selected?.move(event)?.let(::show)
            is TextSelectionEvent.Step -> selected?.step(event)?.let(::show)
            TextSelectionEvent.Clear -> clear()
            TextSelectionEvent.Copy -> deliver(share = false)
            TextSelectionEvent.Share -> deliver(share = true)
            TextSelectionEvent.Translate -> selected?.let {
                effect(ViewerEffect.TranslateSelection(stageTranslation(it.text())))
                clear()
            }
            TextSelectionEvent.Highlight -> geometry?.takeIf { it.canHighlight }?.let {
                effect(ViewerEffect.HighlightSelection(it))
                clear()
            }
        }
    }

    /** Cancels pending extraction and drops selection data. */
    fun clear() {
        pending?.cancel()
        pending = null
        selected = null
        geometry = null
        update(null)
    }

    private fun start(pageIndex: Int, password: String?, position: TextSelectionEvent.Start?) {
        clear()
        pending = scope.launch {
            when (val result = repository.readSelectablePage(document, pageIndex, password)) {
                is AppResult.Success -> {
                    val words = SelectedPdfWords(result.value, pageIndex)
                    words.select(position)?.let {
                        selected = words
                        show(it)
                    }
                    if (result.value.text.isBlank()) report(AppError.NoText())
                }

                is AppResult.Failure -> report(result.error)
            }
        }
    }

    private fun show(selection: ViewerTextSelection) {
        geometry = selection
        update(selection)
    }

    private fun deliver(share: Boolean) {
        selected?.let {
            effect(ViewerEffect.UseSelectedText(it.text(), share))
            clear()
        }
    }

    private fun report(error: AppError) {
        val message = error.toUiMessage()
        effect(
            ViewerEffect.ShowMessage(
                UiText.Resource(R.string.viewer_selection_error, listOf(message.body, message.codeLabel))
            )
        )
    }
}
