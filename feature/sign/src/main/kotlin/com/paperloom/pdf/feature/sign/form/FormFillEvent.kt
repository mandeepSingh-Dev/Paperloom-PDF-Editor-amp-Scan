/**
 * Events into and effects out of the form fill screen (`feature:sign`, P12.3 form fill).
 *
 * Grouped like Fill & Sign's: [FormEditEvent]s change the values and focus (pure reducers in `FormFillEdits.kt`),
 * [FormSaveEvent]s drive the save sheet (`FormSaveFlow`). Values typed by the user are never logged (ADR-007), so
 * every event carrying one hides it in `toString`.
 */
package com.paperloom.pdf.feature.sign.form

import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.feature.sign.SignSaveMode

/** User actions on the form fill screen. */
sealed interface FormFillEvent {
    /** ✕ / back: leave (asks first with unsaved values). */
    data object Close : FormFillEvent

    /**
     * A button of the error view.
     *
     * @property action the tapped button.
     */
    data class ErrorAction(val action: UiAction) : FormFillEvent
}

/** Editing the form. */
sealed interface FormEditEvent : FormFillEvent {
    /**
     * A field's box on the page was tapped: focus it; a tick box toggles, a radio option is chosen, a drop-down
     * opens its options.
     *
     * @property id the field.
     * @property onValue the tapped widget's "on" value (tick boxes and radio options), else null.
     */
    data class FieldTapped(val id: String, val onValue: String?) : FormEditEvent {
        /** Hides the field name and value (ADR-007). */
        override fun toString(): String = "FieldTapped(<redacted>)"
    }

    /**
     * The bar's text box changed (focused text or date field).
     *
     * @property text the whole new text.
     */
    data class TextChanged(val text: String) : FormEditEvent {
        /** Hides the text (ADR-007). */
        override fun toString(): String = "TextChanged(length=${text.length})"
    }

    /**
     * The bar's switch for the focused tick box.
     *
     * @property checked ticked or not.
     */
    data class CheckedChanged(val checked: Boolean) : FormEditEvent

    /** The bar's ↑: focus the previous field. */
    data object Previous : FormEditEvent

    /** The bar's ↓ (or the keyboard's Next): focus the next field. */
    data object Next : FormEditEvent

    /** Open the focused drop-down's options. */
    data object OpenChoices : FormEditEvent

    /**
     * An option of the drop-down sheet ("" = no selection).
     *
     * @property value the option's export value.
     */
    data class ChoiceSelected(val value: String) : FormEditEvent {
        /** Hides the option (ADR-007). */
        override fun toString(): String = "ChoiceSelected(<redacted>)"
    }

    /** Open the date picker for the focused date field. */
    data object OpenDatePicker : FormEditEvent

    /**
     * The date picker's OK.
     *
     * @property utcMillis the picked day at 00:00 UTC (what the Material date picker returns).
     */
    data class DateSelected(val utcMillis: Long) : FormEditEvent {
        /** Hides the date (ADR-007). */
        override fun toString(): String = "DateSelected(<redacted>)"
    }

    /** A sheet or dialog was dismissed (also "Keep editing" and Cancel). */
    data object OverlayDismissed : FormEditEvent

    /** The top bar's clear button: ask first. */
    data object ClearRequested : FormEditEvent

    /** "Clear all fields?" → Clear. */
    data object ClearConfirmed : FormEditEvent
}

/** The save flow (canvas `SaveOptions`). */
sealed interface FormSaveEvent : FormFillEvent {
    /** The bar's Done: check required fields, then open the save sheet. */
    data object DoneTapped : FormSaveEvent

    /** The save sheet was swiped away. */
    data object SheetDismissed : FormSaveEvent

    /**
     * Overwrite or copy.
     *
     * @property mode the chosen card.
     */
    data class ModeSelected(val mode: SignSaveMode) : FormSaveEvent

    /**
     * The copy's name changed.
     *
     * @property name the typed name.
     */
    data class NameChanged(val name: String) : FormSaveEvent {
        /** Hides the name (ADR-007). */
        override fun toString(): String = "NameChanged(<redacted>)"
    }

    /**
     * The "Flatten form" switch.
     *
     * @property flatten on or off.
     */
    data class FlattenChanged(val flatten: Boolean) : FormSaveEvent

    /** The sheet's Save / Save copy. */
    data object SaveConfirmed : FormSaveEvent

    /**
     * Android 9's storage permission answer (copy to Downloads).
     *
     * @property granted the user allowed it.
     */
    data class StoragePermissionResult(val granted: Boolean) : FormSaveEvent

    /** "Discard your entries?" → Discard. */
    data object DiscardConfirmed : FormSaveEvent
}

/** One-off effects for the screen. */
sealed interface FormFillEffect {
    /** Leave the screen. */
    data object Close : FormFillEffect

    /**
     * Show a snackbar.
     *
     * @property message the text.
     */
    data class ShowMessage(val message: UiText) : FormFillEffect

    /**
     * Share the error report for [code] (the error view's Report button).
     *
     * @property code the catalogue code.
     */
    data class ShareReport(val code: ErrorCode) : FormFillEffect

    /** Ask for WRITE_EXTERNAL_STORAGE (Android 9, copy to Downloads). */
    data object RequestStoragePermission : FormFillEffect
}
