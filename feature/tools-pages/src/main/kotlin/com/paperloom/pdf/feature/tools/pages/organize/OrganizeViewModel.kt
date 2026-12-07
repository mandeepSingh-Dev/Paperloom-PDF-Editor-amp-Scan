/**
 * ViewModel of the Page organizer (`feature:tools-pages`, P8.2, session 8C).
 *
 * Reads the picked file's name and page count (IO inside the repositories), then keeps every
 * action in memory as a `PageOp` (rotate, delete, duplicate, extract = keep only the selection,
 * reverse, drag to reorder) with Undo / Redo. Nothing touches the file until Save: Save re-checks
 * access and hands the finished page order to Processing as `ToolOptions.Organize`; `core:pdf`
 * `OrganizeProcessor` writes it once. Leaving with unsaved changes asks first.
 *
 * The ops live in memory: after process death the screen starts again from the untouched file.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pages.PageOp
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.OrganizePages
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.pages.OrganizeRoute
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.loadPagesToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the organizer's ops and starts the Page organizer tool. */
@HiltViewModel
class OrganizeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository
) : BaseViewModel<OrganizeUiState, OrganizeEvent, OrganizeEffect>(initialState(savedStateHandle)) {

    /** Coordinates the insertion sheet and the transition to Processing. */
    private val inserts = InsertPagesFlow(files, viewModelScope, { currentState }, ::setState, ::sendEffect)

    init {
        load()
    }

    override fun onEvent(event: OrganizeEvent) {
        when (event) {
            is InsertPagesEvent -> inserts.onEvent(event)
            is OrganizeEvent.TogglePage -> toggle(event.key)
            is OrganizeEvent.Quick -> setState { copy(selected = keysFor(event.selection)) }
            is OrganizeEvent.Act -> act(event.action)
            OrganizeEvent.Undo -> undo()
            OrganizeEvent.Redo -> redo()
            is OrganizeEvent.DragStart, is OrganizeEvent.DragMove, is OrganizeEvent.DragEnd, is OrganizeEvent.MoveBy ->
                onMoveEvent(event)

            is OrganizeEvent.ShowMore -> setState { copy(showMore = event.show) }
            OrganizeEvent.Back, OrganizeEvent.ConfirmDiscard, OrganizeEvent.DismissDiscard -> onLeaveEvent(event)
            is OrganizeEvent.ErrorAction -> onErrorAction(event.action)
            OrganizeEvent.Save -> save()
        }
    }

    /** Drag-to-reorder and the TalkBack move actions. */
    private fun onMoveEvent(event: OrganizeEvent) {
        when (event) {
            is OrganizeEvent.DragStart -> dragStart(event.key)
            is OrganizeEvent.DragMove -> dragMove(event.from, event.to)
            is OrganizeEvent.DragEnd -> dragEnd(event.commit)
            is OrganizeEvent.MoveBy -> moveBy(event.key, event.delta)
            else -> Unit
        }
    }

    /** Back and the "Discard changes?" dialog. */
    private fun onLeaveEvent(event: OrganizeEvent) {
        when (event) {
            OrganizeEvent.Back -> back()
            OrganizeEvent.ConfirmDiscard -> {
                setState { copy(showDiscard = false) }
                sendEffect(OrganizeEffect.Back)
            }

            OrganizeEvent.DismissDiscard -> setState { copy(showDiscard = false) }
            else -> Unit
        }
    }

    /** Retry reads the file again; every other action (e.g. "Choose another file") goes back to the picker. */
    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.Retry) load() else sendEffect(OrganizeEffect.Back)
    }

    /** Name and page count; a failure becomes the screen's error (catalogue message). */
    private fun load() {
        setState { copy(file = null, loadError = null) }
        viewModelScope.launch {
            when (val loaded = loadPagesToolFile(files, pdf, currentState.ref)) {
                is AppResult.Success -> setState {
                    copy(
                        file = loaded.value,
                        pages = OrganizeEngine.initial(loaded.value.pageCount),
                        ops = emptyList(),
                        redo = emptyList(),
                        selected = emptySet()
                    )
                }

                is AppResult.Failure -> setState { copy(loadError = loaded.error.toUiMessage()) }
            }
        }
    }

    private fun toggle(key: Long) {
        val selected = currentState.selected
        setState { copy(selected = if (key in selected) selected - key else selected + key) }
    }

    /** Turns a toolbar action into an op on the selection; refuses ones that make no sense. */
    private fun act(action: OrganizeAction) {
        val state = currentState
        setState { copy(showMore = false) }
        if (state.file == null || state.drag != null) return
        val positions = state.selectedPositions
        if (action != OrganizeAction.Reverse && positions.isEmpty()) {
            message(R.string.organize_select_first)
            return
        }
        val op = when (action) {
            OrganizeAction.RotateRight -> PageOp.Rotate(positions, QUARTER_TURN)
            OrganizeAction.RotateLeft -> PageOp.Rotate(positions, -QUARTER_TURN)
            OrganizeAction.Rotate180 -> PageOp.Rotate(positions, HALF_TURN)
            OrganizeAction.Duplicate -> PageOp.Duplicate(positions)
            OrganizeAction.Extract -> if (positions.size == state.pages.size) null else PageOp.Keep(positions)
            OrganizeAction.Delete -> if (positions.size == state.pages.size) null else PageOp.Delete(positions)
            OrganizeAction.Reverse -> PageOp.Reverse
        }
        if (op == null) {
            // Deleting everything would leave an empty PDF; keeping everything changes nothing.
            message(
                if (action == OrganizeAction.Delete) R.string.organize_keep_one else R.string.organize_extract_all
            )
            return
        }
        // Delete and Extract remove pages from view: their selection has no meaning afterwards.
        val clearSelection = action == OrganizeAction.Delete || action == OrganizeAction.Extract
        push(op, clearSelection)
    }

    /** Records [op] (clearing redo) and replays; an op the engine refuses is dropped with E43's title. */
    private fun push(op: PageOp, clearSelection: Boolean = false) {
        val state = currentState
        val ops = state.ops + op
        val pages = OrganizeEngine.replay(state.pageCount, ops)
        if (pages == null) {
            sendEffect(OrganizeEffect.Message(AppError.InvalidRange(maxPage = state.pages.size).toUiMessage().title))
            return
        }
        setState {
            copy(
                ops = ops,
                redo = emptyList(),
                pages = pages,
                selected = if (clearSelection) emptySet() else selected.retainedIn(pages)
            )
        }
    }

    private fun undo() {
        val state = currentState
        if (!state.canUndo) return
        val ops = state.ops.dropLast(1)
        val pages = OrganizeEngine.replay(state.pageCount, ops) ?: return
        val undone = state.ops.last()
        setState { copy(ops = ops, redo = redo + undone, pages = pages, selected = selected.retainedIn(pages)) }
    }

    private fun redo() {
        val state = currentState
        if (!state.canRedo) return
        val ops = state.ops + state.redo.last()
        val pages = OrganizeEngine.replay(state.pageCount, ops) ?: return
        setState { copy(ops = ops, redo = redo.dropLast(1), pages = pages, selected = selected.retainedIn(pages)) }
    }

    private fun dragStart(key: Long) {
        val state = currentState
        if (state.isStarting) return
        val from = state.pages.indexOfFirst { it.key == key }
        if (from < 0) return
        setState { copy(drag = OrganizeDrag(key, from, from)) }
    }

    /** Only a move of the lifted tile from where it is now counts (stale callbacks are ignored). */
    private fun dragMove(from: Int, to: Int) {
        val drag = currentState.drag ?: return
        if (from != drag.to || to !in currentState.pages.indices) return
        setState { copy(drag = drag.copy(to = to)) }
    }

    /** One drag = one move op (so one undo step); a cancelled drag or a drop in place records nothing. */
    private fun dragEnd(commit: Boolean) {
        val drag = currentState.drag ?: return
        setState { copy(drag = null) }
        if (commit && drag.from != drag.to) push(PageOp.Move(drag.from, drag.to))
    }

    /** TalkBack move: one step earlier or later, clamped to the grid. */
    private fun moveBy(key: Long, delta: Int) {
        val state = currentState
        if (state.drag != null) return
        val from = state.pages.indexOfFirst { it.key == key }
        val to = (from + delta).coerceIn(0, state.pages.lastIndex)
        if (from < 0 || from == to) return
        push(PageOp.Move(from, to))
    }

    /** Back with unsaved changes asks first; otherwise leaves. */
    private fun back() {
        val state = currentState
        when {
            state.drag != null -> dragEnd(commit = false)
            state.showMore -> setState { copy(showMore = false) }
            state.hasChanges -> setState { copy(showDiscard = true) }
            else -> sendEffect(OrganizeEffect.Back)
        }
    }

    /** Re-checks access, then hands the finished order to Processing. */
    private fun save() {
        val state = currentState
        if (!state.canSave) return
        val text = OrganizePages.encode(state.pages.map { it.planned })
        if (text == null) {
            sendEffect(OrganizeEffect.Message(AppError.ToolFailed().toUiMessage().title))
            return
        }
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            when (val access = files.checkAccess(state.ref)) {
                is AppResult.Success -> {
                    setState { copy(isStarting = false) }
                    sendEffect(OrganizeEffect.Start(state.ref, ToolOptions.Organize(state.pageCount, text)))
                }

                is AppResult.Failure -> {
                    setState { copy(isStarting = false) }
                    sendEffect(OrganizeEffect.Message(access.error.toUiMessage().title))
                }
            }
        }
    }

    private fun message(@StringRes resId: Int) = sendEffect(OrganizeEffect.Message(UiText.Resource(resId)))

    private companion object {
        const val QUARTER_TURN = 90
        const val HALF_TURN = 180

        /** Keeps only keys still on the grid (after undo / redo a copy may be gone). */
        fun Set<Long>.retainedIn(pages: List<OrganizePage>): Set<Long> {
            if (isEmpty()) return this
            val present = pages.mapTo(HashSet()) { it.key }
            return filterTo(HashSet()) { it in present }
        }

        /** First state from the route: the file, details still loading. */
        fun initialState(handle: SavedStateHandle): OrganizeUiState {
            val route = handle.toRoute<OrganizeRoute>()
            return OrganizeUiState(tool = ToolRegistry[ToolId.Organize], ref = PdfDocumentRef(route.documentUri))
        }
    }
}
