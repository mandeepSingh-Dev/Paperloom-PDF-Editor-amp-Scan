/**
 * ViewModel of the Unlock / Remove password screen (`feature:tools-security`, P9.3).
 *
 * Reads the picked file's name and size, then opens it without a password to learn its lock
 * ([UnlockKind]): E21 → needs an open password; opens with limits → needs the owner password;
 * opens without limits → nothing to type. On Start the typed password is checked with
 * `PdfRepository.inspect` (wrong → E22 under the field with a shake; for files with limits only a
 * password that grants every permission counts), then it goes into the in-memory
 * `ToolSecretStore` and Processing gets a `ToolOptions.Unlock` with only the handle (ADR-010).
 * The password stays in memory only and is never logged.
 */
package com.paperloom.pdf.feature.tools.security.unlock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPermissions
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.security.UnlockRoute
import com.paperloom.pdf.feature.tools.security.common.loadSecurityToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Checks the lock and the password, then starts the Unlock tool. */
@HiltViewModel
class UnlockViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val secrets: ToolSecretStore
) : BaseViewModel<UnlockUiState, UnlockEvent, UnlockEffect>(initialState(savedStateHandle)) {

    init {
        load()
    }

    override fun onEvent(event: UnlockEvent) {
        when (event) {
            is UnlockEvent.PasswordChanged -> setState {
                copy(password = event.text, passwordError = null, validationError = null)
            }
            is UnlockEvent.ErrorAction -> onErrorAction(event.action)
            UnlockEvent.Start -> start()
        }
    }

    /** Name and size, then the lock kind; failures (other than "needs a password") become the error. */
    private fun load() {
        setState { copy(file = null, kind = null, loadError = null) }
        viewModelScope.launch {
            val ref = currentState.ref
            when (val loaded = loadSecurityToolFile(files, ref)) {
                is AppResult.Success -> setState { copy(file = loaded.value) }
                is AppResult.Failure -> {
                    setState { copy(loadError = loaded.error.toUiMessage()) }
                    return@launch
                }
            }
            when (val opened = pdf.inspect(ref)) {
                is AppResult.Success -> setState { copy(kind = kindOf(opened.value)) }
                is AppResult.Failure -> if (opened.error is AppError.PasswordRequired) {
                    setState { copy(kind = UnlockKind.OpenPassword) }
                } else {
                    setState { copy(loadError = opened.error.toUiMessage()) }
                }
            }
        }
    }

    /** Retry reads the file again; every other action goes back to the picker. */
    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.Retry) load() else sendEffect(UnlockEffect.Back)
    }

    /** Checks the password (when one is needed), stores it in memory and hands over to Processing. */
    private fun start() {
        val state = currentState
        if (!state.canStart) return
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            val error = if (state.needsPassword) checkPassword(state) else files.checkAccess(state.ref).errorOrNull()
            when {
                error == null -> {
                    val secretId = secrets.put(if (state.needsPassword) state.password else "")
                    setState { copy(isStarting = false, passwordError = null, validationError = null) }
                    sendEffect(UnlockEffect.Start(state.ref, ToolOptions.Unlock(secretId)))
                }

                error is AppError.WrongPassword || error is AppError.PasswordRequired -> setState {
                    copy(
                        isStarting = false,
                        passwordError = AppError.WrongPassword().toUiMessage().body,
                        shakeTrigger = shakeTrigger + 1
                    )
                }

                else -> setState {
                    copy(
                        isStarting = false,
                        validationError = error.toUiMessage().title,
                        shakeTrigger = shakeTrigger + 1
                    )
                }
            }
        }
    }

    /**
     * Opens the file with the typed password.
     *
     * @return null if it's right; E22 if it's wrong, or if the file has limits and the password
     *   doesn't lift them (it isn't the owner password); other errors as `inspect` reports them.
     */
    private suspend fun checkPassword(state: UnlockUiState): AppError? =
        when (val opened = pdf.inspect(state.ref, state.password)) {
            is AppResult.Success ->
                if (state.kind == UnlockKind.Limits && opened.value.permissions != PdfPermissions.All) {
                    AppError.WrongPassword()
                } else {
                    null
                }

            is AppResult.Failure -> opened.error
        }

    private companion object {
        /** First state from the route: the file, details still loading. */
        fun initialState(handle: SavedStateHandle): UnlockUiState {
            val route = handle.toRoute<UnlockRoute>()
            return UnlockUiState(tool = ToolRegistry[ToolId.Unlock], ref = PdfDocumentRef(route.documentUri))
        }

        /** The lock of a file that opened without a password. */
        fun kindOf(info: PdfDocumentInfo): UnlockKind = when {
            !info.isEncrypted -> UnlockKind.NotProtected
            info.permissions == PdfPermissions.All -> UnlockKind.NoPassword
            else -> UnlockKind.Limits
        }
    }
}
