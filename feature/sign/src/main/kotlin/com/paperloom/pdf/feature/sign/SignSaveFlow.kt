/**
 * Reduces Fill & Sign's save events (`feature:sign`, P12.2 signature placement, canvas
 * `SaveOptions`).
 *
 * The dock's Done opens the save options sheet (overwrite, or a copy in `Download/Paperloom` with
 * a name; "Flatten signatures" on by default, so other apps can't move or remove them). Saving
 * writes through [SignSaver]. A copy on Android 9 asks for WRITE_EXTERNAL_STORAGE first (same rule
 * as Annotate's save flow). After an overwrite the screen closes (the original now holds the
 * signatures); after a copy it stays, empty, with "Saved as …". A failure closes the sheet and
 * shows the catalogue body in the snackbar (ADR-006). The discard dialog's buttons land here too.
 */
package com.paperloom.pdf.feature.sign

import android.os.Build
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.analytics.EditorSaveReporter
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.launch

/**
 * Save events → sheet state, writes and messages.
 *
 * @param saver writes the signed PDF.
 * @param saveReporter reports completed writes using the tool ID and catalogue error code.
 * @param host the ViewModel's state, effects and scope.
 */
class SignSaveFlow(
    private val saver: SignSaver,
    private val host: SignHost,
    private val saveReporter: EditorSaveReporter
) {

    /** A copy waiting for Android 9's storage permission: its checked file name. */
    private var pendingCopyName: String? = null

    /**
     * Handles one save event.
     *
     * @param event the event.
     */
    fun onEvent(event: SignSaveEvent) {
        when (event) {
            SignSaveEvent.DoneTapped -> openSheet()
            // Swiping the sheet away mid-save would hide the progress; it stays until the save ends.
            SignSaveEvent.SheetDismissed -> host.updateDoc { if (isWriting) this else copy(saveSheet = null) }
            is SignSaveEvent.ModeSelected -> editSheet { copy(mode = event.mode, nameError = null) }
            is SignSaveEvent.NameChanged -> editSheet { copy(name = event.name, nameError = null) }
            is SignSaveEvent.FlattenChanged -> editSheet { copy(flatten = event.flatten) }
            SignSaveEvent.SaveConfirmed -> confirm()
            is SignSaveEvent.StoragePermissionResult -> onPermission(event.granted)
            SignSaveEvent.DiscardConfirmed -> {
                host.updateDoc { copy(showDiscard = false) }
                host.effect(SignEffect.Close)
            }
            SignSaveEvent.DiscardDismissed -> host.updateDoc { copy(showDiscard = false) }
        }
    }

    /**
     * Opens the sheet (nothing placed: says so) and fills in the copy's default name once read,
     * unless the user typed one meanwhile.
     */
    private fun openSheet() {
        if (host.state.doc?.hasUnsaved != true) {
            host.effect(SignEffect.ShowMessage(UiText.Resource(R.string.sign_place_nothing)))
        } else {
            host.updateDoc { copy(saveSheet = SignSaveSheet(), selectedId = null) }
            host.scope.launch {
                val suggested = saver.suggestedName()
                editSheet { if (name.isEmpty()) copy(name = suggested) else this }
            }
        }
    }

    /** Changes the open sheet; does nothing when it is closed. */
    private fun editSheet(change: SignSaveSheet.() -> SignSaveSheet) {
        host.updateDoc { saveSheet?.let { copy(saveSheet = it.change()) } ?: this }
    }

    /** The sheet's Save: overwrite at once, or check the copy's name first. */
    private fun confirm() {
        val doc = host.state.doc
        val sheet = doc?.saveSheet
        when {
            doc == null || sheet == null || doc.isWriting -> Unit
            sheet.mode == SignSaveMode.Overwrite -> write(SaveTarget.Document(doc.document))
            else -> when (val valid = FileNameValidator.normalizePdfName(sheet.name)) {
                is AppResult.Failure -> editSheet {
                    copy(nameError = valid.error.toUiMessage().body, shakeTrigger = shakeTrigger + 1)
                }

                is AppResult.Success -> if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    // Android 9 writes Downloads as a plain folder: WRITE_EXTERNAL_STORAGE first. The
                    // launcher answers at once, without a dialog, when it's already granted.
                    pendingCopyName = valid.value
                    host.updateDoc { copy(isWriting = true) }
                    host.effect(SignEffect.RequestStoragePermission)
                } else {
                    write(SaveTarget.Downloads(valid.value))
                }
            }
        }
    }

    /** Android 9's permission answer: save the waiting copy, or say why not. */
    private fun onPermission(granted: Boolean) {
        val name = pendingCopyName
        pendingCopyName = null
        when {
            name == null -> host.updateDoc { copy(isWriting = false) }
            granted -> write(SaveTarget.Downloads(name))
            else -> fail(AppError.PermissionLost())
        }
    }

    /** Writes the placed signatures to [target] in the background; the sheet shows progress meanwhile. */
    private fun write(target: SaveTarget) {
        val doc = host.state.doc ?: return
        val sheet = doc.saveSheet ?: SignSaveSheet()
        val pictures = doc.toAnnotations()
        host.updateDoc { copy(isWriting = true) }
        host.scope.launch {
            when (val saved = saver.save(pictures, sheet.flatten, target)) {
                is AppResult.Failure -> {
                    saveReporter.recordSave(ToolId.FillSign, saved.error.code)
                    fail(saved.error)
                }
                is AppResult.Success -> onSaved(target, sheet, saved.value)
            }
        }
    }

    /** Clears the placed signatures, says where the file went, and leaves after an overwrite. */
    private fun onSaved(target: SaveTarget, sheet: SignSaveSheet, outcome: SignSaveOutcome) {
        saveReporter.recordSave(ToolId.FillSign, error = null)
        host.updateDoc { copy(placed = emptyList(), selectedId = null, saveSheet = null, isWriting = false) }
        host.effect(SignEffect.ShowMessage(savedMessage(target, sheet, outcome)))
        if (target is SaveTarget.Document) host.effect(SignEffect.Close)
    }

    /**
     * A failed save: the sheet closes (a snackbar under the modal sheet would not be seen) and the
     * snackbar says why. The signatures stay placed; Done saves again.
     */
    private fun fail(error: AppError) {
        host.updateDoc { copy(isWriting = false, saveSheet = null) }
        host.effect(SignEffect.ShowMessage(error.toUiMessage().body))
    }
}

/** The snackbar after a save: signatures left out, "Signed and saved" or "Saved as <name>". */
private fun savedMessage(target: SaveTarget, sheet: SignSaveSheet, outcome: SignSaveOutcome): UiText = when {
    outcome.skippedPictures > 0 -> UiText.Plural(
        R.plurals.sign_saved_skipped,
        outcome.skippedPictures,
        listOf(outcome.skippedPictures)
    )

    target is SaveTarget.Document -> UiText.Resource(R.string.sign_saved_document)

    else -> UiText.Resource(
        R.string.sign_saved_copy,
        listOf(outcome.displayName ?: (sheet.name.trim() + FileNameValidator.PDF_EXTENSION))
    )
}
