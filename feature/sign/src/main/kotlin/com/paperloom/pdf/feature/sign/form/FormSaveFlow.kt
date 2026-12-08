/**
 * Reduces form fill's save events (`feature:sign`, P12.3 form fill, canvas `SaveOptions`).
 *
 * The bar's Done runs the **required-field check** first: with required fields still empty, the first one is
 * focused and scrolled to and a snackbar says how many are left; tapping Done again saves anyway (a form may mark
 * fields required that don't apply to everyone). Then the save options sheet opens: overwrite, or a copy in
 * `Download/Paperloom` with a name; **"Flatten form" off by default**, so the saved form can be filled again (in
 * Paperloom or any app). Saving writes through [FormSaver]. A copy on Android 9 asks for WRITE_EXTERNAL_STORAGE first
 * (same rule as Fill & Sign). After an overwrite the screen closes; after a copy it stays with "Saved as …". A failure
 * closes the sheet and shows the catalogue body in the snackbar (ADR-006). Built like `SignSaveFlow` (same module,
 * different state).
 */
package com.paperloom.pdf.feature.sign.form

import android.os.Build
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.analytics.EditorSaveReporter
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.feature.sign.R
import com.paperloom.pdf.feature.sign.SignSaveMode
import com.paperloom.pdf.feature.sign.SignSaveSheet
import kotlinx.coroutines.launch

/**
 * Save events → required check, sheet state, writes and messages.
 *
 * @param saver writes the filled PDF.
 * @param saveReporter reports completed writes using the tool ID and catalogue error code.
 * @param host the ViewModel's state, effects and scope.
 */
class FormSaveFlow(
    private val saver: FormSaver,
    private val host: FormFillHost,
    private val saveReporter: EditorSaveReporter
) {

    /** A copy waiting for Android 9's storage permission: its checked file name. */
    private var pendingCopyName: String? = null

    /**
     * Handles one save event.
     *
     * @param event the event.
     */
    fun onEvent(event: FormSaveEvent) {
        when (event) {
            FormSaveEvent.DoneTapped -> done()
            // Swiping the sheet away mid-save would hide the progress; it stays until the save ends.
            FormSaveEvent.SheetDismissed -> host.update { if (isWriting) this else copy(saveSheet = null) }
            is FormSaveEvent.ModeSelected -> editSheet { copy(mode = event.mode, nameError = null) }
            is FormSaveEvent.NameChanged -> editSheet { copy(name = event.name, nameError = null) }
            is FormSaveEvent.FlattenChanged -> editSheet { copy(flatten = event.flatten) }
            FormSaveEvent.SaveConfirmed -> confirm()
            is FormSaveEvent.StoragePermissionResult -> onPermission(event.granted)
            FormSaveEvent.DiscardConfirmed -> {
                host.update { copy(overlay = FormOverlay.None) }
                host.effect(FormFillEffect.Close)
            }
        }
    }

    /** Done: nothing changed → say so; required fields empty (first time) → go there; else open the sheet. */
    private fun done() {
        val state = host.state
        val missing = state.missingRequired.size
        when {
            !state.hasUnsaved -> host.effect(FormFillEffect.ShowMessage(UiText.Resource(R.string.form_nothing_changed)))
            missing > 0 && !state.requiredWarned -> {
                host.update { focusFirstMissing().copy(requiredWarned = true) }
                val warning = UiText.Plural(R.plurals.form_required_warning, missing, listOf(missing))
                host.effect(FormFillEffect.ShowMessage(warning))
            }
            else -> openSheet()
        }
    }

    /** Opens the sheet (flatten off) and fills in the copy's default name once read, unless the user typed one. */
    private fun openSheet() {
        // The focus goes, so the keyboard closes under the sheet.
        host.update { copy(saveSheet = SignSaveSheet(flatten = false), focusedId = null) }
        host.scope.launch {
            val suggested = saver.suggestedName()
            editSheet { if (name.isEmpty()) copy(name = suggested) else this }
        }
    }

    /** Changes the open sheet; does nothing when it is closed. */
    private fun editSheet(change: SignSaveSheet.() -> SignSaveSheet) {
        host.update { saveSheet?.let { copy(saveSheet = it.change()) } ?: this }
    }

    /** The sheet's Save: overwrite at once, or check the copy's name first. */
    private fun confirm() {
        val state = host.state
        val sheet = state.saveSheet
        when {
            sheet == null || state.isWriting -> Unit
            sheet.mode == SignSaveMode.Overwrite -> write(SaveTarget.Document(state.document))
            else -> when (val valid = FileNameValidator.normalizePdfName(sheet.name)) {
                is AppResult.Failure -> editSheet {
                    copy(nameError = valid.error.toUiMessage().body, shakeTrigger = shakeTrigger + 1)
                }

                is AppResult.Success -> if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    // Android 9 writes Downloads as a plain folder: WRITE_EXTERNAL_STORAGE first. The launcher
                    // answers at once, without a dialog, when it's already granted.
                    pendingCopyName = valid.value
                    host.update { copy(isWriting = true) }
                    host.effect(FormFillEffect.RequestStoragePermission)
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
            name == null -> host.update { copy(isWriting = false) }
            granted -> write(SaveTarget.Downloads(name))
            else -> fail(AppError.PermissionLost())
        }
    }

    /** Writes the changed values to [target] in the background; the sheet shows progress meanwhile. */
    private fun write(target: SaveTarget) {
        val state = host.state
        val sheet = state.saveSheet ?: SignSaveSheet(flatten = false)
        val values = state.changes
        host.update { copy(isWriting = true) }
        host.scope.launch {
            when (val saved = saver.save(values, sheet.flatten, target)) {
                is AppResult.Failure -> {
                    saveReporter.recordSave(ToolId.FormFill, saved.error.code)
                    fail(saved.error)
                }
                is AppResult.Success -> onSaved(target, sheet, saved.value)
            }
        }
    }

    /** The saved values become the file's, the sheet closes, the snackbar says where; an overwrite leaves. */
    private fun onSaved(target: SaveTarget, sheet: SignSaveSheet, outcome: FormSaveOutcome) {
        saveReporter.recordSave(ToolId.FormFill, error = null)
        host.update { markSaved().copy(saveSheet = null, isWriting = false) }
        host.effect(FormFillEffect.ShowMessage(savedMessage(target, sheet, outcome)))
        if (target is SaveTarget.Document) host.effect(FormFillEffect.Close)
    }

    /**
     * A failed save: the sheet closes (a snackbar under the modal sheet would not be seen) and the snackbar says
     * why. The values stay; Done saves again.
     */
    private fun fail(error: AppError) {
        host.update { copy(isWriting = false, saveSheet = null) }
        host.effect(FormFillEffect.ShowMessage(error.toUiMessage().body))
    }
}

/** The snackbar after a save: values left out, "Form saved" or "Saved as <name>". */
private fun savedMessage(target: SaveTarget, sheet: SignSaveSheet, outcome: FormSaveOutcome): UiText = when {
    outcome.skipped > 0 -> UiText.Plural(R.plurals.form_saved_skipped, outcome.skipped, listOf(outcome.skipped))

    target is SaveTarget.Document -> UiText.Resource(R.string.form_saved_document)

    else -> UiText.Resource(
        R.string.form_saved_copy,
        listOf(outcome.displayName ?: (sheet.name.trim() + FileNameValidator.PDF_EXTENSION))
    )
}
