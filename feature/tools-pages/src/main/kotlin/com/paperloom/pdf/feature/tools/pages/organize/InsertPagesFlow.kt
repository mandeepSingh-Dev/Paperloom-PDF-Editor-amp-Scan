/**
 * Insert pages state and source selection within the Page organizer (P16.3).
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.InsertPageSource
import com.paperloom.pdf.core.model.tool.OrganizePages
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.feature.tools.pages.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Placement relative to the organizer's current page order. */
enum class InsertWhere { Before, After, End }

/** Source presented in the insert sheet. */
enum class InsertSource { Blank, Pdf, Images, Scan }

/**
 * Selection in the Insert pages sheet.
 *
 * @property page the anchor's one-based index in the current order.
 * @property where placement relative to that anchor.
 * @property source what to insert.
 * @property busy an external picker or access check is in progress.
 * @property error a catalogue or input message displayed inside the sheet.
 */
@Immutable
data class InsertPagesDraft(
    val page: Int = 1,
    val where: InsertWhere = InsertWhere.After,
    val source: InsertSource = InsertSource.Blank,
    val busy: Boolean = false,
    val error: UiText? = null
) {
    /** The zero-based insertion slot for an organizer order of [pageCount] pages. */
    internal fun slot(pageCount: Int): Int = when (where) {
        InsertWhere.Before -> page - 1
        InsertWhere.After -> page
        InsertWhere.End -> pageCount
    }
}

/** Actions dispatched by the sheet and its external pickers. */
internal sealed interface InsertPagesEvent : OrganizeEvent {
    /** Opens the sheet. */
    data object Open : InsertPagesEvent

    /** Closes the sheet. */
    data object Close : InsertPagesEvent

    /** Chooses [value] as the insertion position type. */
    data class Place(val value: InsertWhere) : InsertPagesEvent

    /** Sets the insertion anchor to one-based [page]. */
    data class Anchor(val page: Int) : InsertPagesEvent

    /** Selects [value] as the source type. */
    data class Source(val value: InsertSource) : InsertPagesEvent

    /** Inserts the blank or opens the selected external source. */
    data object Submit : InsertPagesEvent

    /**
     * Result from [source]. Empty [refs] means cancelled; null means unavailable.
     */
    data class Picked(val source: InsertSource, val refs: List<PdfDocumentRef>?) : InsertPagesEvent {
        /** Keeps file URIs out of diagnostics. */
        override fun toString(): String = "Picked($source)"
    }
}

/**
 * Applies insert-sheet choices and forwards a validated job to Processing.
 *
 * @param files checks and retains access to picked files.
 * @param scope the organiser ViewModel scope.
 * @param state snapshots the organizer state.
 * @param update applies a state change.
 * @param effect delivers picker and Processing effects.
 */
internal class InsertPagesFlow(
    private val files: FileRepository,
    private val scope: CoroutineScope,
    private val state: () -> OrganizeUiState,
    private val update: (OrganizeUiState.() -> OrganizeUiState) -> Unit,
    private val effect: (OrganizeEffect) -> Unit
) {
    /** Handles picker results and mutable sheet controls from [event]. */
    fun onEvent(event: InsertPagesEvent) {
        val current = state()
        val draft = current.insertion
        when {
            event == InsertPagesEvent.Open && current.pages.isNotEmpty() && !current.isStarting -> {
                val target = current.selectedPositions.firstOrNull()?.plus(1) ?: 1
                update { copy(showMore = false, insertion = InsertPagesDraft(page = target)) }
            }

            draft == null -> Unit
            event == InsertPagesEvent.Close -> update { copy(insertion = null) }
            event is InsertPagesEvent.Picked -> accept(draft, event)
            !draft.busy -> change(event, current.pages.size, draft)
        }
    }

    /** Applies [event] to a ready [draft] with [count] valid anchors. */
    private fun change(event: InsertPagesEvent, count: Int, draft: InsertPagesDraft) {
        when (event) {
            is InsertPagesEvent.Place -> update { copy(insertion = draft.copy(where = event.value, error = null)) }
            is InsertPagesEvent.Anchor -> update {
                copy(insertion = draft.copy(page = event.page.coerceIn(1, count), error = null))
            }

            is InsertPagesEvent.Source -> update { copy(insertion = draft.copy(source = event.value, error = null)) }
            InsertPagesEvent.Submit -> {
                update { copy(insertion = draft.copy(busy = true, error = null)) }
                if (draft.source == InsertSource.Blank) {
                    start(draft, emptyList())
                } else {
                    effect(OrganizeEffect.PickInsertSource(draft.source))
                }
            }

            else -> Unit
        }
    }

    /** Stale or cancelled picker results never start a job. */
    private fun accept(draft: InsertPagesDraft, result: InsertPagesEvent.Picked) {
        if (!draft.busy || draft.source != result.source) return
        val refs = result.refs
        when {
            refs == null -> fail(draft, AppError.ScannerUnavailable().toUiMessage().title)
            refs.isEmpty() -> update { copy(insertion = draft.copy(busy = false)) }
            refs.size > ImagePage.MAX_PAGES -> fail(
                draft,
                UiText.Resource(R.string.insert_images_limit, listOf(ImagePage.MAX_PAGES))
            )

            else -> start(draft, refs)
        }
    }

    /** Encodes the current order, keeps URI access and starts the existing organizer job. */
    private fun start(draft: InsertPagesDraft, refs: List<PdfDocumentRef>) {
        val current = state()
        val encoded = OrganizePages.encode(current.pages.map { it.planned })
        if (encoded == null) {
            fail(draft, AppError.ToolFailed().toUiMessage().title)
            return
        }
        val order = ToolOptions.Organize(current.pageCount, encoded)
        val source = when (draft.source) {
            InsertSource.Blank -> InsertPageSource.Blank
            InsertSource.Pdf -> InsertPageSource.Pdf
            InsertSource.Images, InsertSource.Scan -> InsertPageSource.Images
        }
        val options = ToolOptions.InsertPages(order, draft.slot(current.pages.size), source)
        val pending = current.insertion
        scope.launch {
            val access = files.checkAccess(current.ref)
            if (access is AppResult.Failure) {
                if (state().insertion === pending) fail(draft, access.error.toUiMessage().title)
                return@launch
            }
            refs.forEach { files.keepAccess(it) }
            if (state().insertion === pending) {
                update { copy(insertion = null) }
                effect(OrganizeEffect.Start(current.ref, options, additionalInputs = refs))
            }
        }
    }

    /** Makes the sheet retryable with [message] after a failure. */
    private fun fail(draft: InsertPagesDraft, message: UiText) {
        update { copy(insertion = draft.copy(busy = false, error = message)) }
    }
}
