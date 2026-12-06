/**
 * State and actions for the Settings tab (:app). Persists choices and delegates cache work.
 */
package com.paperloom.pdf.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.settings.AppSettings
import com.paperloom.pdf.core.model.settings.SaveLocation
import com.paperloom.pdf.core.model.settings.ThemeMode
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Settings dialogs for current preferences and staged features. */
internal enum class SettingsPanel { Appearance, Language, SaveLocation, AppLock, Vault, Cache, Help, Pro }

/**
 * Current Settings presentation.
 *
 * @property settings persisted choices, null during initial loading.
 * @property panel active choice or confirmation dialog.
 * @property cacheBytes size of the thumbnail cache when known.
 * @property busy a change or cache operation is underway.
 * @property error catalogue message for the last failed operation.
 */
@Immutable
internal data class SettingsState(
    val settings: AppSettings? = null,
    val panel: SettingsPanel? = null,
    val cacheBytes: Long? = null,
    val busy: Boolean = false,
    val error: UiMessage? = null
)

/** Events from the Settings tab and dialogs. */
internal sealed interface SettingsEvent {
    /** Opens [panel]. */
    data class Open(val panel: SettingsPanel) : SettingsEvent

    /** Saves the selected [mode]. */
    data class Theme(val mode: ThemeMode) : SettingsEvent

    /** Saves the selected [location]. */
    data class Destination(val location: SaveLocation) : SettingsEvent

    /** Refreshes the displayed size when Settings returns to the foreground. */
    data object RefreshCache : SettingsEvent

    /** Confirms clearing rendered previews. */
    data object ClearCache : SettingsEvent
    /** Dismisses the active panel or message. */
    data object Dismiss : SettingsEvent
}

/** Brief confirmations emitted by the Settings tab. */
internal enum class SettingsEffect { CacheCleared }

/**
 * Reads and updates Settings and delegates safe preview cache maintenance.
 *
 * @param repository application preferences.
 * @param cache rebuildable preview storage.
 */
@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val cache: SettingsCache
) : BaseViewModel<SettingsState, SettingsEvent, SettingsEffect>(SettingsState()) {

    private var cacheRefresh: Job? = null

    init {
        viewModelScope.launch {
            repository.settings.collect { value -> setState { copy(settings = value) } }
        }
    }

    /** Applies a settings [event]. Ignores new actions while a write or cache clear is in flight. */
    override fun onEvent(event: SettingsEvent) {
        if (currentState.busy) return
        when (event) {
            is SettingsEvent.Open -> setState { copy(panel = event.panel, error = null) }
            is SettingsEvent.Theme -> update { it.copy(themeMode = event.mode) }
            is SettingsEvent.Destination -> update { it.copy(saveLocation = event.location) }
            SettingsEvent.RefreshCache -> {
                cacheRefresh?.cancel()
                cacheRefresh = viewModelScope.launch { readCacheSize() }
            }
            SettingsEvent.ClearCache -> clearCache()
            SettingsEvent.Dismiss -> setState { copy(panel = null, error = null) }
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        setState { copy(panel = null, busy = true) }
        viewModelScope.launch { finish(repository.update(transform)) }
    }

    private fun clearCache() {
        cacheRefresh?.cancel()
        setState { copy(panel = null, busy = true) }
        viewModelScope.launch {
            val result = cache.clear()
            readCacheSize()
            finish(result)
            if (result is AppResult.Success) sendEffect(SettingsEffect.CacheCleared)
        }
    }

    private suspend fun readCacheSize() {
        val size = cache.size().getOrNull()
        setState { copy(cacheBytes = size) }
    }

    private fun finish(result: AppResult<Unit>) {
        val message = (result as? AppResult.Failure)?.error?.toUiMessage()
            ?.copy(primaryAction = null, secondaryAction = null)
        setState { copy(busy = false, error = message) }
    }
}
