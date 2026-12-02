/**
 * Contract for user preferences (`core:domain`, P4.5).
 *
 * Implemented in `core:data` with Preferences DataStore. If the settings file can't be read, the
 * flow emits defaults instead of failing, so the app always starts.
 */
package com.paperloom.pdf.core.domain.settings

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.settings.AppSettings
import kotlinx.coroutines.flow.Flow

/** Settings. All functions are main-safe. */
interface SettingsRepository {

    /** The current settings and every change. */
    val settings: Flow<AppSettings>

    /**
     * Atomically changes settings, e.g. `update { it.copy(themeMode = ThemeMode.DARK) }`.
     *
     * @param transform receives the stored settings and returns the new ones.
     * @return success, or E05 `WriteFailed` / E03 `StorageFull`.
     */
    suspend fun update(transform: (AppSettings) -> AppSettings): AppResult<Unit>
}
