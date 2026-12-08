/**
 * User preferences (`core:model`, P4.5).
 *
 * Stored with DataStore by `core:data` (`SettingsRepository`); read by the theme, Settings
 * (P13.2), the library and the viewer. Defaults are the values a fresh install starts with.
 */
package com.paperloom.pdf.core.model.settings

/**
 * All settings in one immutable value.
 *
 * @property themeMode light, dark or follow the system.
 * @property saveLocation where outputs go by default (P7.7).
 * @property libraryLayout list or grid in Files (P5.1).
 * @property keepScreenOn keep the screen awake while reading (P15.3).
 * @property onboardingCompleted true once the first-run flow finished (P13.1).
 * @property filesAccessPromptShown true once the All files access rationale was shown (P13.1),
 *   so the app doesn't nag on every start.
 * @property reader Viewer colour, scroll and brightness preferences.
 * @property annotationPresets custom stamps and recent annotation colours.
 * @property pinnedToolKeys ordered, stable tool identities selected for Home.
 * @property whatsNewSeenVersion last app version code already acknowledged.
 * @property playReviewAttempted whether the native review launch was already claimed.
 * @property shareUsageData allows optional Firebase Analytics collection.
 * @property receivePaperloomUpdates opts in to the public announcements topic.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val saveLocation: SaveLocation = SaveLocation.DOWNLOADS,
    val libraryLayout: LibraryLayout = LibraryLayout.LIST,
    val keepScreenOn: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val filesAccessPromptShown: Boolean = false,
    val reader: ReaderPreferences = ReaderPreferences(),
    val annotationPresets: AnnotationPresets = AnnotationPresets(),
    val pinnedToolKeys: List<String> = emptyList(),
    val whatsNewSeenVersion: Int = 0,
    val playReviewAttempted: Boolean = false,
    val shareUsageData: Boolean = false,
    val receivePaperloomUpdates: Boolean = false
)

/** App colour scheme choice. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Default destination for tool outputs. */
enum class SaveLocation {
    /** `Download/Paperloom` without asking. */
    DOWNLOADS,

    /** Ask every time with the system "Save to…" picker. */
    ASK
}

/** How the Files screen lays out documents. */
enum class LibraryLayout { LIST, GRID }
