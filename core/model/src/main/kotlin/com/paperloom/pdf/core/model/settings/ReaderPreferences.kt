/**
 * Stored Viewer appearance and navigation preferences (core:model, P15.3).
 */
package com.paperloom.pdf.core.model.settings

/**
 * Viewer preferences shared by all documents on this installation.
 *
 * @property theme colour treatment of the PDF page and reading background.
 * @property layout page browsing direction and snapping.
 * @property brightness window brightness from 0 to 1, or null to follow the system.
 */
data class ReaderPreferences(
    val theme: ReaderTheme = ReaderTheme.DEFAULT,
    val layout: ReaderLayout = ReaderLayout.VERTICAL,
    val brightness: Float? = null
)

/** Reader colour treatments independent of the app's colour scheme. */
enum class ReaderTheme { DEFAULT, NIGHT, SEPIA, DARK_GREY }

/** Continuous vertical or horizontal scrolling, or a horizontal page that snaps into place. */
enum class ReaderLayout { VERTICAL, HORIZONTAL, SINGLE_PAGE }
