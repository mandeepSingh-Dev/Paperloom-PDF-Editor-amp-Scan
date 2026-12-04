/**
 * ViewModel of the Protect screen (`feature:tools-security`, P9.2).
 *
 * Reads the picked file's name and size, keeps the two password fields and the encryption
 * choice, and on Start re-checks the file's access, puts the password into the in-memory
 * `ToolSecretStore` and hands Processing a `ToolOptions.Protect` with only the returned handle
 * (ADR-010: nothing secret reaches the route, saved state or WorkManager's database). The
 * passwords are kept only in memory and never logged; after process death the fields are empty.
 */
package com.paperloom.pdf.feature.tools.security.protect

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.security.ProtectRoute
import com.paperloom.pdf.feature.tools.security.common.loadSecurityToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the new password and starts the Protect tool. */
@HiltViewModel
class ProtectViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val secrets: ToolSecretStore
) : BaseViewModel<ProtectUiState, ProtectEvent, ProtectEffect>(initialState(savedStateHandle)) {

    init {
        load()
    }

    override fun onEvent(event: ProtectEvent) {
        when (event) {
            is ProtectEvent.PasswordChanged -> setState { copy(password = event.text, validationError = null) }
            is ProtectEvent.ConfirmChanged -> setState { copy(confirm = event.text, validationError = null) }
            ProtectEvent.ConfirmDone -> confirmDone()
            ProtectEvent.ToggleAdvanced -> setState { copy(advancedOpen = !advancedOpen) }
            is ProtectEvent.SetAes128 -> setState { copy(aes128 = event.aes128) }
            is ProtectEvent.ErrorAction -> onErrorAction(event.action)
            ProtectEvent.Start -> start()
        }
    }

    /** Name and size; a failure becomes the screen's error. */
    private fun load() {
        setState { copy(file = null, loadError = null) }
        viewModelScope.launch {
            when (val loaded = loadSecurityToolFile(files, currentState.ref)) {
                is AppResult.Success -> setState { copy(file = loaded.value) }
                is AppResult.Failure -> setState { copy(loadError = loaded.error.toUiMessage()) }
            }
        }
    }

    /** Done in the confirm field: shows a mismatch now, or starts when everything is ready. */
    private fun confirmDone() {
        setState { copy(confirmTouched = true) }
        if (currentState.canStart) start()
    }

    /** Retry reads the file again; every other action goes back to the picker. */
    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.Retry) load() else sendEffect(ProtectEffect.Back)
    }

    /** Re-checks access, stores the password in memory and hands over to Processing. */
    private fun start() {
        val state = currentState
        if (!state.canStart) {
            setState { copy(confirmTouched = true, shakeTrigger = shakeTrigger + 1) }
            return
        }
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            when (val access = files.checkAccess(state.ref)) {
                is AppResult.Success -> {
                    val secretId = secrets.put(state.password)
                    setState { copy(isStarting = false, validationError = null) }
                    sendEffect(ProtectEffect.Start(state.ref, ToolOptions.Protect(secretId, aes128 = state.aes128)))
                }

                is AppResult.Failure -> setState {
                    copy(
                        isStarting = false,
                        validationError = access.error.toUiMessage().title,
                        shakeTrigger = shakeTrigger + 1
                    )
                }
            }
        }
    }

    private companion object {
        /** First state from the route: the file, details still loading. */
        fun initialState(handle: SavedStateHandle): ProtectUiState {
            val route = handle.toRoute<ProtectRoute>()
            return ProtectUiState(tool = ToolRegistry[ToolId.Protect], ref = PdfDocumentRef(route.documentUri))
        }
    }
}
