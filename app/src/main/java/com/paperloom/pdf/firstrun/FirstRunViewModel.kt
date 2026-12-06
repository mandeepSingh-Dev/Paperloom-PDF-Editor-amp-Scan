/**
 * Startup state and events (:app). Resolves the entry screen and records the user's first-run choices in DataStore.
 */
package com.paperloom.pdf.firstrun

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.file.FileAccessMode
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Startup surfaces before the main navigation shell. */
internal enum class FirstRunPage { Splash, Welcome, FilesAccess, Main }

/**
 * Startup presentation state.
 *
 * @property page visible startup surface.
 * @property busy true while recording completion or waiting for Android's permission UI.
 * @property error previous settings write failure (E03 or E05), if any.
 */
@Immutable
internal data class FirstRunState(
    val page: FirstRunPage = FirstRunPage.Splash,
    val busy: Boolean = false,
    val error: UiMessage? = null
)

/** User actions and the permission result, which can represent a grant or a refusal. */
internal enum class FirstRunEvent { Next, Skip, Allow, ContinueWithout, PermissionReturned, Back }

/** Platform action launched by the startup host. */
internal enum class FirstRunEffect { RequestFilesAccess }

/**
 * Drives the first-run flow. Existing installs with a completed flow go directly to Main.
 *
 * @param settings persistent first-run flags.
 * @param files checks the same access mode the Files tab uses.
 * @param savedState restores the rationale when Android recreates the process during the permission request.
 */
@HiltViewModel
internal class FirstRunViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val files: FileRepository,
    private val savedState: SavedStateHandle
) : BaseViewModel<FirstRunState, FirstRunEvent, FirstRunEffect>(FirstRunState()) {

    init {
        viewModelScope.launch {
            val page = when {
                settings.settings.first().onboardingCompleted -> FirstRunPage.Main
                savedState.get<Boolean>(SHOW_FILES_ACCESS) == true -> FirstRunPage.FilesAccess
                else -> FirstRunPage.Welcome
            }
            setState { copy(page = page) }
            if (page == FirstRunPage.FilesAccess && savedState.get<Boolean>(PERMISSION_RETURNED) == true) {
                complete()
            }
        }
    }

    /** Responds to [event] only when its originating surface is still active. */
    override fun onEvent(event: FirstRunEvent) {
        when (event) {
            FirstRunEvent.Next -> if (isIdle(FirstRunPage.Welcome)) showFilesAccess()
            FirstRunEvent.Skip -> if (isIdle(FirstRunPage.Welcome)) complete()
            FirstRunEvent.Allow -> if (isIdle(FirstRunPage.FilesAccess)) requestAccess()
            FirstRunEvent.ContinueWithout -> if (isIdle(FirstRunPage.FilesAccess)) complete()

            FirstRunEvent.PermissionReturned -> onPermissionReturned()
            FirstRunEvent.Back -> if (isIdle(FirstRunPage.FilesAccess)) showWelcome()
        }
    }

    private fun isIdle(page: FirstRunPage): Boolean = currentState.page == page && !currentState.busy

    private fun showFilesAccess() {
        if (files.accessMode() == FileAccessMode.ALL_FILES) {
            complete()
        } else {
            savedState[SHOW_FILES_ACCESS] = true
            savedState[SAW_FILES_ACCESS] = true
            setState { copy(page = FirstRunPage.FilesAccess, error = null) }
        }
    }

    private fun showWelcome() {
        savedState[SHOW_FILES_ACCESS] = false
        setState { copy(page = FirstRunPage.Welcome, error = null) }
    }

    private fun requestAccess() {
        if (files.accessMode() == FileAccessMode.ALL_FILES || savedState.get<Boolean>(PERMISSION_RETURNED) == true) {
            complete()
        } else {
            setState { copy(busy = true, error = null) }
            sendEffect(FirstRunEffect.RequestFilesAccess)
        }
    }

    private fun onPermissionReturned() {
        // The registry may deliver a pending result before the first DataStore read finishes.
        savedState[PERMISSION_RETURNED] = true
        if (currentState.page == FirstRunPage.FilesAccess) complete()
    }

    private fun complete() {
        setState { copy(busy = true, error = null) }
        val sawRationale = savedState.get<Boolean>(SAW_FILES_ACCESS) == true
        viewModelScope.launch {
            when (val result = settings.update {
                it.copy(
                    onboardingCompleted = true,
                    filesAccessPromptShown = it.filesAccessPromptShown || sawRationale
                )
            }) {
                is AppResult.Success -> setState { FirstRunState(page = FirstRunPage.Main) }
                is AppResult.Failure -> setState { copy(busy = false, error = result.error.toUiMessage()) }
            }
        }
    }

    private companion object {
        const val SHOW_FILES_ACCESS = "firstRun.showFilesAccess"
        const val PERMISSION_RETURNED = "firstRun.permissionReturned"
        const val SAW_FILES_ACCESS = "firstRun.sawFilesAccess"
    }
}
