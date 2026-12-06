/**
 * ViewModel of the Save as sheet (`feature:tools`, P7.7; canvas `SaveAs`).
 *
 * Lives on the Result screen's back-stack entry and is reset by [SaveAsEvent.Open] each time the
 * sheet opens. Saving a new copy validates the name (`FileNameValidator`, E06), looks for the same
 * name in `Download/Paperloom` (`FileRepository.findInDownloads`) and, on a clash, waits for Keep
 * both (Downloads picks "name (1).pdf") or Replace (overwrite that file). The folder row hands the
 * name to the system "Save to…" picker instead. "Replace original" writes over the tool's input.
 * Every write is `FileRepository.saveCopy` (IO inside the repository); failures show the
 * catalogue text under the field and shake it (ADR-006 / ADR-009). On Android 9 the storage
 * permission is asked for first, because Downloads is a plain folder there.
 */
package com.paperloom.pdf.feature.tools.saveas

import android.os.Build
import androidx.core.net.toUri
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.model.settings.SaveLocation as DefaultSaveLocation

/**
 * Saves one tool output.
 *
 * @param files looks up destinations and writes the copy.
 * @param settings provides the default destination for new copies.
 */
@HiltViewModel
class SaveAsViewModel @Inject constructor(
    private val files: FileRepository,
    private val settings: SettingsRepository
) : BaseViewModel<SaveAsUiState, SaveAsEvent, SaveAsEffect>(SaveAsUiState()) {

    /** Android 9: the validated name waiting for the storage permission answer. */
    private var pendingName: String? = null

    init {
        viewModelScope.launch {
            settings.settings.collect { preferences -> setState { copy(defaultLocation = preferences.saveLocation) } }
        }
    }

    /** Applies [event] to the active save sheet. */
    override fun onEvent(event: SaveAsEvent) {
        val state = currentState
        val allowedWhileSaving = event is SaveAsEvent.Open || event is SaveAsEvent.StoragePermissionResult ||
            event is SaveAsEvent.FolderChosen
        if (state.isSaving && !allowedWhileSaving) return
        when (event) {
            is SaveAsEvent.Open -> open(event.request)
            is SaveAsEvent.NameChanged -> setState { copy(name = event.name, conflict = null, error = null) }
            is SaveAsEvent.ModeChanged -> setState { copy(mode = event.mode, conflict = null, error = null) }
            SaveAsEvent.Save -> save()
            SaveAsEvent.KeepBoth -> keepBoth()
            SaveAsEvent.ReplaceExisting -> state.conflict?.let { existing ->
                write(SaveTarget.Document(existing), SaveLocation.Downloads, state.fileName)
            }

            SaveAsEvent.ChooseFolder -> {
                setState { copy(isSaving = true, error = null) }
                sendEffect(SaveAsEffect.CreateDocument(state.fileName))
            }

            is SaveAsEvent.FolderChosen -> if (event.uri == null) {
                setState { copy(isSaving = false) }
            } else {
                write(SaveTarget.Document(PdfDocumentRef(event.uri)), SaveLocation.ChosenPlace, state.fileName)
            }

            is SaveAsEvent.StoragePermissionResult -> onStoragePermission(event.granted)
        }
    }

    /** Fresh state for [request]; reads the original's name for the replace note. */
    private fun open(request: SaveAsRequest) {
        pendingName = null
        setState {
            SaveAsUiState(request = request, name = request.suggestedName, defaultLocation = defaultLocation)
        }
        val original = request.original ?: return
        viewModelScope.launch {
            val name = files.describe(original).getOrNull()?.displayName
            // The sheet may have been reopened for another output meanwhile.
            if (currentState.request == request) setState { copy(originalName = name) }
        }
    }

    /** Saves to the selected default or replaces the original when requested. */
    private fun save() {
        val state = currentState
        val original = state.request?.original
        if (state.mode == SaveMode.ReplaceOriginal && original != null) {
            write(SaveTarget.Document(original), SaveLocation.ReplacedOriginal, state.originalName)
            return
        }
        when (val valid = FileNameValidator.normalizePdfName(state.name)) {
            is AppResult.Failure -> fail(valid.error)
            is AppResult.Success -> {
                setState { copy(isSaving = true, error = null) }
                val name = valid.value
                viewModelScope.launch {
                    when {
                        settings.settings.first().saveLocation == DefaultSaveLocation.ASK ->
                            sendEffect(SaveAsEffect.CreateDocument(name))

                        Build.VERSION.SDK_INT <= Build.VERSION_CODES.P -> {
                            // Android 9 needs permission because Downloads is a plain folder.
                            pendingName = name
                            sendEffect(SaveAsEffect.RequestStoragePermission)
                        }

                        else -> checkThenSave(name)
                    }
                }
            }
        }
    }

    private fun onStoragePermission(granted: Boolean) {
        val name = pendingName
        pendingName = null
        when {
            name == null -> setState { copy(isSaving = false) }
            granted -> checkThenSave(name)
            else -> fail(AppError.PermissionLost())
        }
    }

    /** Shows the conflict when [name] is already in `Download/Paperloom`, else saves there. */
    private fun checkThenSave(name: String) {
        setState { copy(isSaving = true, error = null, conflict = null) }
        viewModelScope.launch {
            when (val existing = files.findInDownloads(name)) {
                is AppResult.Failure -> fail(existing.error)
                is AppResult.Success -> {
                    val conflict = existing.value
                    if (conflict == null) {
                        writeNow(SaveTarget.Downloads(name), SaveLocation.Downloads, name)
                    } else {
                        setState { copy(isSaving = false, conflict = conflict, shakeTrigger = shakeTrigger + 1) }
                    }
                }
            }
        }
    }

    /** "Keep both": Downloads itself picks a free name ("name (1).pdf"). */
    private fun keepBoth() {
        when (val valid = FileNameValidator.normalizePdfName(currentState.name)) {
            is AppResult.Failure -> fail(valid.error)
            is AppResult.Success -> write(SaveTarget.Downloads(valid.value), SaveLocation.Downloads, valid.value)
        }
    }

    private fun write(target: SaveTarget, location: SaveLocation, fallbackName: String?) {
        setState { copy(isSaving = true, error = null) }
        viewModelScope.launch { writeNow(target, location, fallbackName) }
    }

    /**
     * Copies the output to [target], then reports where it went. The saved name is read back
     * because Downloads or the system picker may have changed it.
     */
    private suspend fun writeNow(target: SaveTarget, location: SaveLocation, fallbackName: String?) {
        val request = currentState.request ?: return
        val source = request.source.localFile() ?: return fail(AppError.FileNotFound())
        when (val saved = files.saveCopy(source, target)) {
            is AppResult.Failure -> fail(saved.error)
            is AppResult.Success -> {
                val name = files.describe(saved.value).getOrNull()?.displayName ?: fallbackName.orEmpty()
                setState { copy(isSaving = false, conflict = null) }
                sendEffect(SaveAsEffect.Saved(request.source, saved.value, location, name))
            }
        }
    }

    private fun fail(error: AppError) {
        setState {
            copy(isSaving = false, error = error.toUiMessage().body, shakeTrigger = shakeTrigger + 1)
        }
    }

    /** The typed name with `.pdf`, for the system picker and as a fallback display name. */
    private val SaveAsUiState.fileName: String
        get() = FileNameValidator.normalizePdfName(name).getOrNull() ?: (name.trim() + FileNameValidator.PDF_EXTENSION)
}

/**
 * The `java.io.File` behind an app-private `file://` output, or null for any other ref. Only
 * parses the URI; reading and writing stays in the repository.
 */
private fun PdfDocumentRef.localFile(): File? =
    uri.toUri().takeIf { it.scheme == FILE_SCHEME }?.path?.let(::File)

private const val FILE_SCHEME = "file"
