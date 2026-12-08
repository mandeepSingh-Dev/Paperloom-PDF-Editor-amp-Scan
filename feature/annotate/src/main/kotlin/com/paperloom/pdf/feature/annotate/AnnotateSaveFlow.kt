/**
 * The save flow of Annotate (`feature:annotate`, P11.6, canvas `SaveOptions`).
 *
 * [AnnotateSaveFlow] reduces every [AnnotateSaveEvent] for `AnnotateViewModel` (kept out of the
 * ViewModel so it stays small):
 * - the Save pill (or the discard dialog's "Save") opens the save options sheet, with the copy's
 *   default name read from the original;
 * - "Save" (overwrite) replaces the original; "Save as copy" checks the name and writes to
 *   `Download/Paperloom` (on Android 9 after the storage permission, like the Save as sheet);
 * - the actual writing is [AnnotateSaver]'s (repositories on IO). After a save the annotations
 *   count as saved, the draft is cleared, and a snackbar says where the file went. The screen
 *   closes after a save started from the discard dialog, and after flattening over the original
 *   (the drawings are page content now; editing them on top would draw them twice).
 *
 * [AnnotateHost] is the ViewModel's side: state, updates, effects and its coroutine scope.
 */
package com.paperloom.pdf.feature.annotate

import android.os.Build
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.analytics.EditorSaveReporter
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the save flow and the draft keeper need from `AnnotateViewModel`. */
interface AnnotateHost {
    /** The current screen state. */
    val state: AnnotateUiState

    /** The ViewModel's scope (cancelled when the screen goes away). */
    val scope: CoroutineScope

    /**
     * Replaces the state.
     *
     * @param reducer builds the new state from the current one.
     */
    fun update(reducer: AnnotateUiState.() -> AnnotateUiState)

    /**
     * Sends a one-off effect to the screen.
     *
     * @param effect what the screen should do.
     */
    fun effect(effect: AnnotateEffect)
}

/**
 * Reduces the save events.
 *
 * @param saver writes the annotations.
 * @param drafts the draft keeper (restore events, clearing after a save, leaving).
 * @param saveReporter reports completed writes using the tool ID and catalogue error code.
 * @param host the ViewModel's state and effects.
 */
class AnnotateSaveFlow(
    private val saver: AnnotateSaver,
    private val drafts: AnnotateDrafts,
    private val host: AnnotateHost,
    private val saveReporter: EditorSaveReporter
) {
    /**
     * A copy waiting for Android 9's storage permission.
     *
     * @property name the checked file name.
     * @property stampLabels the stamp labels sent with the save button.
     */
    private class PendingCopy(val name: String, val stampLabels: Map<StampKind, String>)

    private var pendingCopy: PendingCopy? = null

    /**
     * Handles one save-flow event.
     *
     * @param event the event.
     */
    fun onEvent(event: AnnotateSaveEvent) {
        when (event) {
            AnnotateSaveEvent.SaveTapped -> openSheet(closeAfterSave = false)
            AnnotateSaveEvent.SaveFromDiscard -> openSheet(closeAfterSave = true)
            // Swiping the sheet away mid-save would hide the progress; it stays until the save ends.
            AnnotateSaveEvent.SheetDismissed -> host.update { if (isSaving) this else copy(saveSheet = null) }
            is AnnotateSaveEvent.ModeSelected -> editSheet { copy(mode = event.mode, nameError = null) }
            is AnnotateSaveEvent.NameChanged -> editSheet { copy(name = event.name, nameError = null) }
            is AnnotateSaveEvent.FlattenChanged -> editSheet { copy(flatten = event.flatten) }
            is AnnotateSaveEvent.SaveConfirmed -> confirm(event.stampLabels)
            is AnnotateSaveEvent.StoragePermissionResult -> onPermission(event.granted)
            AnnotateSaveEvent.RestoreDraft -> drafts.restore()
            AnnotateSaveEvent.DiscardDraft -> drafts.discard()
        }
    }

    /**
     * Opens the sheet (or says there is nothing to save) and fills in the copy's default name
     * once it has been read, unless the user typed one meanwhile.
     */
    private fun openSheet(closeAfterSave: Boolean) {
        if (host.state.editor.document.isEmpty) {
            host.update { copy(showDiscard = false) }
            host.effect(AnnotateEffect.ShowMessage(UiText.Resource(R.string.annotate_save_nothing)))
        } else {
            host.update { copy(showDiscard = false, saveSheet = SaveSheet(closeAfterSave = closeAfterSave)) }
            host.scope.launch {
                val suggested = saver.suggestedName()
                editSheet { if (name.isEmpty()) copy(name = suggested) else this }
            }
        }
    }

    /** Changes the open sheet; does nothing when it is closed. */
    private fun editSheet(change: SaveSheet.() -> SaveSheet) {
        host.update { saveSheet?.let { copy(saveSheet = it.change()) } ?: this }
    }

    /** The sheet's save button: overwrite at once, or check the copy's name first. */
    private fun confirm(stampLabels: Map<StampKind, String>) {
        val state = host.state
        val sheet = state.saveSheet
        when {
            sheet == null || state.isSaving -> Unit
            sheet.mode == SaveMode.Overwrite -> write(SaveTarget.Document(state.document), stampLabels)
            else -> when (val valid = FileNameValidator.normalizePdfName(sheet.name)) {
                is AppResult.Failure -> editSheet {
                    copy(nameError = valid.error.toUiMessage().body, shakeTrigger = shakeTrigger + 1)
                }

                is AppResult.Success -> if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    // Android 9 writes Downloads as a plain folder: WRITE_EXTERNAL_STORAGE first. The
                    // launcher answers at once, without a dialog, when it's already granted.
                    pendingCopy = PendingCopy(valid.value, stampLabels)
                    host.update { copy(isSaving = true) }
                    host.effect(AnnotateEffect.RequestStoragePermission)
                } else {
                    write(SaveTarget.Downloads(valid.value), stampLabels)
                }
            }
        }
    }

    /** Android 9's permission answer: save the waiting copy, or say why not. */
    private fun onPermission(granted: Boolean) {
        val pending = pendingCopy
        pendingCopy = null
        when {
            pending == null -> host.update { copy(isSaving = false) }
            granted -> write(SaveTarget.Downloads(pending.name), pending.stampLabels)
            else -> fail(AppError.PermissionLost())
        }
    }

    /** Writes the annotations to [target] in the background; the sheet shows progress meanwhile. */
    private fun write(target: SaveTarget, stampLabels: Map<StampKind, String>) {
        val state = host.state
        val sheet = state.saveSheet ?: SaveSheet()
        val job = SaveJob(state.editor.document.annotations, stampLabels, sheet.flatten, target)
        host.update { copy(isSaving = true) }
        host.scope.launch {
            when (val saved = saver.save(job)) {
                is AppResult.Failure -> {
                    saveReporter.recordSave(ToolId.Annotate, saved.error.code)
                    fail(saved.error)
                }
                is AppResult.Success -> onSaved(job, sheet, saved.value)
            }
        }
    }

    /** Marks the annotations saved, clears the draft, says where the file went; maybe leaves. */
    private fun onSaved(job: SaveJob, sheet: SaveSheet, outcome: SaveOutcome) {
        saveReporter.recordSave(ToolId.Annotate, error = null)
        host.update { copy(editor = editor.markSaved(), saveSheet = null, isSaving = false) }
        drafts.onSaved()
        host.effect(AnnotateEffect.ShowMessage(savedMessage(job, sheet, outcome)))
        if (sheet.closeAfterSave || (job.flatten && job.overwrites)) drafts.leave()
    }

    /**
     * A failed save: the sheet closes (a snackbar under the modal sheet would not be seen) and the
     * snackbar says why. The annotations stay unsaved; the pill saves again.
     */
    private fun fail(error: AppError) {
        host.update { copy(isSaving = false, saveSheet = null) }
        host.effect(AnnotateEffect.ShowMessage(error.toUiMessage().body))
    }
}

/**
 * The snackbar after a save: pictures left out, "Saved" (overwrite) or "Saved as <name>" (copy).
 */
private fun savedMessage(job: SaveJob, sheet: SaveSheet, outcome: SaveOutcome): UiText = when {
    outcome.skippedPictures > 0 -> UiText.Plural(
        R.plurals.annotate_saved_pictures_skipped,
        outcome.skippedPictures,
        listOf(outcome.skippedPictures)
    )

    job.overwrites -> UiText.Resource(R.string.annotate_saved)

    else -> UiText.Resource(
        R.string.annotate_saved_copy,
        listOf(outcome.displayName ?: (sheet.name.trim() + FileNameValidator.PDF_EXTENSION))
    )
}
