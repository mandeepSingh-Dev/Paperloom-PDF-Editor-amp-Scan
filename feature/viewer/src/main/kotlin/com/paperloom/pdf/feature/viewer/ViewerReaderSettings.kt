/**
 * Viewer reader preferences and UI events (feature:viewer, P15.3).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.model.settings.AppSettings
import com.paperloom.pdf.core.model.settings.ReaderLayout
import com.paperloom.pdf.core.model.settings.ReaderTheme
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ReaderColors

/** Events sent by the Reader settings sheet. */
sealed interface ReaderSettingEvent : ViewerEvent {
    /** Closes the sheet. */
    data object Close : ReaderSettingEvent

    /** Changes the [theme] of the PDF page and reading surface. */
    data class Theme(val theme: ReaderTheme) : ReaderSettingEvent

    /** Changes the scrolling [layout]. */
    data class Layout(val layout: ReaderLayout) : ReaderSettingEvent

    /** Sets a [value] from 0 to 1, or null to use system brightness. */
    data class Brightness(val value: Float?) : ReaderSettingEvent

    /** Changes whether reading keeps the phone awake. */
    data class KeepAwake(val enabled: Boolean) : ReaderSettingEvent
}

/**
 * Applies one [event] to the current stored settings.
 * @return settings with only the selected preference updated.
 */
internal fun AppSettings.applyReaderSetting(event: ReaderSettingEvent): AppSettings = when (event) {
    ReaderSettingEvent.Close -> this
    is ReaderSettingEvent.Theme -> copy(reader = reader.copy(theme = event.theme))
    is ReaderSettingEvent.Layout -> copy(reader = reader.copy(layout = event.layout))
    is ReaderSettingEvent.Brightness -> copy(reader = reader.copy(brightness = event.value?.coerceIn(0f, 1f)))
    is ReaderSettingEvent.KeepAwake -> copy(keepScreenOn = event.enabled)
}

/** @return the palette for this Reader setting, including its optional PDF treatment. */
internal fun ReaderTheme.colors(): ReaderColors = with(PaperloomTheme.readerColors) {
    when (this@colors) {
        ReaderTheme.DEFAULT -> default
        ReaderTheme.NIGHT -> night
        ReaderTheme.SEPIA -> sepia
        ReaderTheme.DARK_GREY -> darkGrey
    }
}
