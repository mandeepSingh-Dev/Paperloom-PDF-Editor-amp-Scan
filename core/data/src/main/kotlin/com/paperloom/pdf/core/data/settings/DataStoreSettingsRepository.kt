/**
 * Preferences DataStore implementation of [SettingsRepository] (`core:data`, P4.5).
 *
 * One preferences file (`settings.preferences_pb`). Enum values are stored by name, so reordering
 * enum constants never changes a user's setting; unknown names (e.g. after a downgrade) fall back
 * to the default. Bound by Hilt in `di/DataModule`.
 */
package com.paperloom.pdf.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.settings.AnnotationPresets
import com.paperloom.pdf.core.model.settings.AppSettings
import com.paperloom.pdf.core.model.settings.ReaderPreferences
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Settings stored in Preferences DataStore. */
internal class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        // DataStore reports an unreadable file as IOException; start with defaults rather than
        // crash at launch. Other exceptions are bugs and should surface.
        .catch { e ->
            if (e !is IOException) throw e
            logger.w(TAG) { "Settings read failed (${e.javaClass.simpleName}); using defaults" }
            emit(emptyPreferences())
        }
        .map { it.toSettings() }
        .distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingApp(WriteThrowableMapper) {
                dataStore.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
                Unit
            }
        }.onFailure { logger.w(TAG) { "Settings write failed: ${it.code}" } }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = enumOr(this[Keys.THEME], defaults.themeMode),
            saveLocation = enumOr(this[Keys.SAVE_LOCATION], defaults.saveLocation),
            libraryLayout = enumOr(this[Keys.LIBRARY_LAYOUT], defaults.libraryLayout),
            keepScreenOn = this[Keys.KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            onboardingCompleted = this[Keys.ONBOARDING_DONE] ?: defaults.onboardingCompleted,
            filesAccessPromptShown = this[Keys.FILES_PROMPT_SHOWN] ?: defaults.filesAccessPromptShown,
            reader = ReaderPreferences(
                theme = enumOr(this[Keys.READER_THEME], defaults.reader.theme),
                layout = enumOr(this[Keys.READER_LAYOUT], defaults.reader.layout),
                brightness = this[Keys.READER_BRIGHTNESS]?.takeIf { it in 0f..1f }
            ),
            annotationPresets = AnnotationPresets(
                stamps = this[Keys.ANNOTATION_STAMPS].orEmpty().lineSequence().filter(String::isNotBlank).toList(),
                recentColors = this[Keys.ANNOTATION_COLORS].orEmpty().split(',').mapNotNull(String::toIntOrNull)
            ),
            pinnedToolKeys = this[Keys.PINNED_TOOLS].orEmpty().split(',').filter(String::isNotBlank).distinct(),
            whatsNewSeenVersion = this[Keys.WHATS_NEW_SEEN] ?: defaults.whatsNewSeenVersion,
            playReviewAttempted = this[Keys.PLAY_REVIEW_ATTEMPTED] ?: defaults.playReviewAttempted,
            shareUsageData = this[Keys.SHARE_USAGE_DATA] ?: defaults.shareUsageData,
            receivePaperloomUpdates = this[Keys.RECEIVE_UPDATES] ?: defaults.receivePaperloomUpdates
        )
    }

    private fun MutablePreferences.write(settings: AppSettings) {
        this[Keys.THEME] = settings.themeMode.name
        this[Keys.SAVE_LOCATION] = settings.saveLocation.name
        this[Keys.LIBRARY_LAYOUT] = settings.libraryLayout.name
        this[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
        this[Keys.ONBOARDING_DONE] = settings.onboardingCompleted
        this[Keys.FILES_PROMPT_SHOWN] = settings.filesAccessPromptShown
        this[Keys.READER_THEME] = settings.reader.theme.name
        this[Keys.READER_LAYOUT] = settings.reader.layout.name
        this[Keys.ANNOTATION_STAMPS] = settings.annotationPresets.stamps.joinToString("\n")
        this[Keys.ANNOTATION_COLORS] = settings.annotationPresets.recentColors.joinToString(",")
        this[Keys.PINNED_TOOLS] = settings.pinnedToolKeys.distinct().joinToString(",")
        this[Keys.WHATS_NEW_SEEN] = settings.whatsNewSeenVersion
        this[Keys.PLAY_REVIEW_ATTEMPTED] = settings.playReviewAttempted
        this[Keys.SHARE_USAGE_DATA] = settings.shareUsageData
        this[Keys.RECEIVE_UPDATES] = settings.receivePaperloomUpdates
        val brightness = settings.reader.brightness
        if (brightness == null) remove(Keys.READER_BRIGHTNESS) else this[Keys.READER_BRIGHTNESS] = brightness
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        name?.let { stored -> enumValues<E>().firstOrNull { it.name == stored } } ?: default

    /** Preference keys. Never rename a key: existing users' values would be lost. */
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val SAVE_LOCATION = stringPreferencesKey("save_location")
        val LIBRARY_LAYOUT = stringPreferencesKey("library_layout")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val FILES_PROMPT_SHOWN = booleanPreferencesKey("files_access_prompt_shown")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_LAYOUT = stringPreferencesKey("reader_layout")
        val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
        val ANNOTATION_STAMPS = stringPreferencesKey("annotation_stamps")
        val ANNOTATION_COLORS = stringPreferencesKey("annotation_recent_colors")
        val PINNED_TOOLS = stringPreferencesKey("home_pinned_tools")
        val WHATS_NEW_SEEN = intPreferencesKey("whats_new_seen_version")
        val PLAY_REVIEW_ATTEMPTED = booleanPreferencesKey("play_review_attempted")
        val SHARE_USAGE_DATA = booleanPreferencesKey("share_usage_data")
        val RECEIVE_UPDATES = booleanPreferencesKey("receive_paperloom_updates")
    }

    private companion object {
        const val TAG = "Settings"
    }
}
