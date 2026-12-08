/**
 * ViewModel of the Result screen (`feature:tools`, P7.6; canvas `Result`).
 *
 * Reads name, size and page count of each output (and the input's size for "24.6 MB → 7.9 MB"),
 * then handles the card buttons: Open and "Continue with" hand refs to `:app`; Share asks the
 * repository for a shareable URI; Print streams through `FileRepository.copyTo`; Rename and
 * Delete change the file the card shows (the saved copy once there is one, else the app-private
 * working copy). The user's original input is never deleted. "Save to" opens the Save as sheet
 * (P7.7, its own ViewModel), which reports back with [ResultEvent.Saved]. All file and PDF work
 * runs on IO inside the repositories; errors become catalogue texts (ADR-006).
 * A ZIP output (Split's "one ZIP", 8B) can only be shared (as `application/zip`) or deleted and
 * offers no "Continue with" chips.
 */
package com.paperloom.pdf.feature.tools.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.file.FileChange
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.core.ui.system.PDF_MIME_TYPE
import com.paperloom.pdf.core.ui.system.ZIP_MIME_TYPE
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import com.paperloom.pdf.feature.tools.ToolResultRoute
import com.paperloom.pdf.feature.tools.saveas.SaveAsRequest
import com.paperloom.pdf.feature.tools.saveas.SaveLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/** Shows a finished run and acts on its outputs. */
@HiltViewModel
class ResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val fileRepository: FileRepository,
    private val pdf: PdfRepository
) : BaseViewModel<ResultUiState, ResultEvent, ResultEffect>(initialState(savedStateHandle)) {

    init {
        load()
    }

    override fun onEvent(event: ResultEvent) {
        when (event) {
            ResultEvent.Close -> sendEffect(ResultEffect.Close)
            ResultEvent.BackToHome -> sendEffect(ResultEffect.BackToHome)
            is ResultEvent.OnFile -> onFile(event.index, event.action)
            is ResultEvent.RenameChanged -> setState {
                copy(renameDialog = renameDialog?.copy(name = event.name, error = null))
            }

            ResultEvent.RenameConfirmed -> rename()
            ResultEvent.RenameDismissed -> setState {
                if (renameDialog?.isRenaming == true) this else copy(renameDialog = null)
            }

            ResultEvent.DeleteConfirmed -> delete()
            ResultEvent.DeleteDismissed -> setState { copy(deleteIndex = null) }
            is ResultEvent.Saved -> onSaved(event)
            ResultEvent.SaveAsDismissed -> setState { copy(saveAs = null) }
            is ResultEvent.ContinueWith -> continueWith(event.tool)
        }
    }

    /**
     * Details of every output, plus the size line for a one-in, one-out run whose output is
     * smaller. An output that can't be described any more (e.g. gone after process death) is
     * dropped; with none left the screen closes. A page count that can't be read just leaves the
     * pages out.
     */
    private fun load() {
        viewModelScope.launch {
            val state = currentState
            val loaded = state.files.mapNotNull { file ->
                val entry = fileRepository.describe(file.ref).getOrNull() ?: return@mapNotNull null
                file.copy(
                    name = entry.displayName,
                    sizeBytes = entry.sizeBytes,
                    pageCount = pdf.inspect(file.ref).getOrNull()?.pageCount
                )
            }
            if (loaded.isEmpty()) {
                sendEffect(ResultEffect.NoOutputs)
                return@launch
            }
            val inputBytes = state.inputs.singleOrNull()?.let { fileRepository.describe(it).getOrNull()?.sizeBytes }
            val output = loaded.singleOrNull()
            // Only a smaller output earns the "24.6 MB → 7.9 MB" line (canvas: Compress); a copy or a
            // bigger file would just repeat or worry.
            val change = if (inputBytes != null && inputBytes > 0 && output != null && output.sizeBytes >= 0) {
                SizeChange(inputBytes, output.sizeBytes).takeIf { it.percentSmaller != null }
            } else {
                null
            }
            setState { copy(files = loaded, sizeChange = change) }
        }
    }

    /** A card button. Ignored until the card has loaded and while a delete runs. */
    private fun onFile(index: Int, action: FileAction) {
        val state = currentState
        val file = state.files.getOrNull(index)?.takeIf { it.name.isNotEmpty() && !state.isBusy } ?: return
        // A ZIP (Split, P8.3) can only be shared or deleted; its card hides the other buttons.
        if (file.isZip && action != FileAction.Share && action != FileAction.Delete) return
        when (action) {
            FileAction.Open -> sendEffect(ResultEffect.Open(file.current))
            FileAction.Share -> share(file)
            FileAction.SaveTo -> setState {
                copy(saveAs = SaveAsRequest(file.ref, file.name.withoutPdfExtension(), state.replaceableOriginal(file)))
            }

            FileAction.Print -> sendEffect(
                ResultEffect.Print(file.name) { output -> fileRepository.copyTo(file.current, output) }
            )
            FileAction.Rename -> setState { copy(renameDialog = RenameDialog(index, file.name.withoutPdfExtension())) }
            FileAction.Delete -> setState { copy(deleteIndex = index) }
        }
    }

    private fun share(file: ResultFile) {
        viewModelScope.launch {
            when (val uri = fileRepository.shareableUri(file.current)) {
                is AppResult.Success -> sendEffect(
                    ResultEffect.Share(uri.value, if (file.isZip) ZIP_MIME_TYPE else PDF_MIME_TYPE)
                )
                is AppResult.Failure -> sendEffect(ResultEffect.ShowMessage(uri.error.toUiMessage().title))
            }
        }
    }

    /** Renames the file the card shows; the name is validated by the repository (E06 / E07). */
    private fun rename() {
        val state = currentState
        val dialog = state.renameDialog?.takeIf { !it.isRenaming } ?: return
        val file = state.files.getOrNull(dialog.index) ?: return
        setState { copy(renameDialog = dialog.copy(isRenaming = true, error = null)) }
        viewModelScope.launch {
            val error = when (val result = fileRepository.rename(file.current, dialog.name)) {
                is AppResult.Failure -> result.error
                is AppResult.Success -> when (val change = result.value) {
                    is FileChange.Done -> {
                        renamed(file, change.value, dialog.name)
                        null
                    }
                    // Outputs and copies the app saved itself never need the system's consent;
                    // if a provider asks anyway, report it as a failed write.
                    is FileChange.NeedsConsent -> AppError.WriteFailed()
                }
            }
            if (error != null) {
                setState {
                    copy(
                        renameDialog = renameDialog?.copy(
                            isRenaming = false,
                            error = error.toUiMessage().body,
                            shakeTrigger = (renameDialog?.shakeTrigger ?: 0) + 1
                        )
                    )
                }
            }
        }
    }

    /** Updates the card after a rename; the ref can change (`file://` paths contain the name). */
    private suspend fun renamed(file: ResultFile, newRef: PdfDocumentRef, typed: String) {
        val name = fileRepository.describe(newRef).getOrNull()?.displayName
            ?: FileNameValidator.normalizePdfName(typed).getOrNull()
            ?: file.name
        val updated = file.saved?.let { saved -> file.copy(name = name, saved = saved.copy(ref = newRef)) }
            ?: file.copy(name = name, ref = newRef)
        setState { copy(files = files.replace(file, updated), renameDialog = null) }
    }

    /**
     * Deletes the output's working copy and any copy saved from this screen to a new place. A copy
     * written over the original stays: that is the user's own file.
     */
    private fun delete() {
        val state = currentState
        val index = state.deleteIndex ?: return
        val file = state.files.getOrNull(index) ?: return
        setState { copy(deleteIndex = null, isBusy = true) }
        viewModelScope.launch {
            val savedCopy = file.saved?.takeIf { it.location != SaveLocation.ReplacedOriginal }?.ref
            val error = listOfNotNull(file.ref, savedCopy).firstNotNullOfOrNull { ref ->
                when (val result = fileRepository.delete(ref)) {
                    is AppResult.Failure -> result.error
                    is AppResult.Success -> (result.value as? FileChange.NeedsConsent)?.let { AppError.WriteFailed() }
                }
            }
            val remaining = currentState.files - file
            when {
                error != null -> {
                    setState { copy(isBusy = false) }
                    sendEffect(ResultEffect.ShowMessage(error.toUiMessage().title))
                }

                remaining.isEmpty() -> sendEffect(ResultEffect.NoOutputs)
                else -> setState { copy(files = remaining, isBusy = false, sizeChange = null) }
            }
        }
    }

    /** The Save as sheet saved an output: show where, and act on the saved copy from now on. */
    private fun onSaved(event: ResultEvent.Saved) {
        setState {
            val updated = files.map { file ->
                if (file.ref == event.source) {
                    file.copy(saved = event.savedCopy, name = event.name.ifEmpty { file.name })
                } else {
                    file
                }
            }
            copy(files = updated, saveAs = null)
        }
        val message = when (event.savedCopy.location) {
            SaveLocation.Downloads -> R.string.result_saved_downloads
            SaveLocation.ChosenPlace -> R.string.result_saved_chosen
            SaveLocation.ReplacedOriginal -> R.string.result_saved_replaced
        }
        sendEffect(ResultEffect.ShowMessage(UiText.Resource(message)))
    }

    /**
     * Hands the outputs to the next tool: all of them (up to its limit) to a multi-select tool such
     * as Merge, the first one to the others. Unbuilt tools say "… comes in a later update".
     */
    private fun continueWith(id: ToolId) {
        val tool = ToolRegistry[id]
        if (!tool.isAvailable) {
            val name = UiText.Resource(tool.id.labelRes)
            sendEffect(ResultEffect.ShowMessage(UiText.Resource(UiR.string.tool_coming_soon_message, listOf(name))))
            return
        }
        val refs = currentState.files.filter { it.name.isNotEmpty() }.map { it.current }
        val handed = refs.take(if (tool.isMultiSelect) tool.maxFiles else 1)
        if (handed.isNotEmpty()) sendEffect(ResultEffect.ContinueWith(id, handed))
    }

    private companion object {
        /** First state from the route; an unknown tool key falls back like the picker does. */
        fun initialState(handle: SavedStateHandle): ResultUiState {
            val route = handle.toRoute<ToolResultRoute>()
            val tool = ToolRegistry.find(route.toolKey) ?: ToolRegistry[ToolId.Organize]
            return ResultUiState(
                tool = tool,
                inputs = route.inputUris.map(::PdfDocumentRef),
                files = route.outputUris.map { ResultFile(PdfDocumentRef(it)) },
                // A ZIP can't be handed to another tool (they all take PDFs), so it gets no chips.
                continueWith = if (route.outputUris.any(::isZipUri)) {
                    emptyList()
                } else {
                    continueWithFor(tool.id, route.outputUris.size)
                }
            )
        }
    }
}

/** Tools the canvas suggests after a run (Protect, Sign, Page numbers, Merge), plus Compress. */
private val ContinueCandidates = listOf(
    ToolId.Protect,
    ToolId.FillSign,
    ToolId.PageNumbers,
    ToolId.Merge,
    ToolId.Compress
)

/** Developer tools (debug menu only), which suggest Copy PDF so "Continue with" can be tried end to end. */
private val DevToolIds = setOf(ToolId.CopyPdf, ToolId.CopyPdfFails)

/** How many chips the row shows (canvas: 4). */
private const val MAX_CONTINUE_CHIPS = 4

/**
 * The "Continue with" chips for a run of [current] with [outputCount] outputs: never the tool that
 * just ran (except Copy PDF after a developer tool), and only multi-select tools after a run with
 * several outputs.
 */
internal fun continueWithFor(current: ToolId, outputCount: Int): List<ToolId> {
    val dev = if (current in DevToolIds) listOf(ToolId.CopyPdf) else emptyList()
    return (dev + ContinueCandidates.filter { it != current })
        .filter { outputCount == 1 || ToolRegistry[it].isMultiSelect }
        .take(MAX_CONTINUE_CHIPS)
}

/** "Offer.pdf" → "Offer" (any case of the extension). */
private fun String.withoutPdfExtension(): String {
    val extension = FileNameValidator.PDF_EXTENSION
    return if (endsWith(extension, ignoreCase = true)) dropLast(extension.length) else this
}

/**
 * The input "Replace original" may overwrite for [file]: only a one-in, one-out run on a
 * `content://` document (app-private and `file://` inputs can't be replaced from here).
 */
private fun ResultUiState.replaceableOriginal(file: ResultFile): PdfDocumentRef? =
    inputs.singleOrNull()?.takeIf { files.size == 1 && it.uri.startsWith(CONTENT_PREFIX) && file in files }

private const val CONTENT_PREFIX = "content://"

/** [old] swapped for [new], keeping the order. */
private fun List<ResultFile>.replace(old: ResultFile, new: ResultFile): List<ResultFile> =
    map { if (it == old) new else it }
