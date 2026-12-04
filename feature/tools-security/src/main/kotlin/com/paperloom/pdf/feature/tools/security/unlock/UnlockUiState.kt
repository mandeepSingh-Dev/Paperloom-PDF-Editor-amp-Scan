/**
 * State, events and effects of the Unlock / Remove password screen (`feature:tools-security`,
 * P9.3, canvas `Unlock`).
 *
 * The screen first finds out what kind of lock the file has ([UnlockKind]); the password field,
 * its label, the note and the button follow from that. The typed password is checked before the
 * job starts (wrong → E22 under the field, shaking), lives only in memory and is never logged;
 * Start hands it to `ToolSecretStore` and sends only its handle (ADR-010).
 */
package com.paperloom.pdf.feature.tools.security.unlock

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile
import com.paperloom.pdf.feature.tools.security.common.joinDetails

/** What protects the picked file. */
enum class UnlockKind {
    /** Needs a password to open ("Locked"): the user types it, the copy opens without one. */
    OpenPassword,

    /** Opens freely but limits printing / copying / editing: only the owner password lifts that. */
    Limits,

    /** Encrypted without a password or limits: nothing to type, the copy is saved unencrypted. */
    NoPassword,

    /** Not encrypted at all (the picker normally prevents this): nothing to do. */
    NotProtected
}

/**
 * Everything the Unlock screen shows.
 *
 * @property tool the Unlock tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name and size once read; null while loading or after a failure.
 * @property kind the lock, once checked; null while checking.
 * @property loadError why the file can't be used, or null.
 * @property password what's typed. Never logged.
 * @property passwordError E22 body under the field after a wrong password, or null.
 * @property validationError a problem shown above the button (catalogue title), or null.
 * @property shakeTrigger bumped on every wrong password or failed Start.
 * @property isStarting the password / file is being checked before Processing.
 */
data class UnlockUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: SecurityToolFile? = null,
    val kind: UnlockKind? = null,
    val loadError: UiMessage? = null,
    val password: String = "",
    val passwordError: UiText? = null,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** File details or lock check still running. */
    val isLoading: Boolean get() = (file == null || kind == null) && loadError == null

    /** The password field is shown (open password or owner password). */
    val needsPassword: Boolean get() = kind == UnlockKind.OpenPassword || kind == UnlockKind.Limits

    /** "Current password" or "Owner password". */
    val fieldLabel: UiText
        get() = UiText.Resource(
            if (kind == UnlockKind.Limits) R.string.unlock_owner_password else R.string.unlock_current_password
        )

    /** The note under the field, by lock kind; null when there's nothing to say. */
    val note: UiText?
        get() = when (kind) {
            UnlockKind.OpenPassword -> UiText.Resource(R.string.unlock_note_open)
            UnlockKind.Limits -> UiText.Resource(R.string.unlock_note_limits)
            UnlockKind.NoPassword -> UiText.Resource(R.string.unlock_note_none)
            UnlockKind.NotProtected, null -> null
        }

    /** "Locked · 1.9 MB" / "Has limits · 1.9 MB" on the file card. */
    val cardDetails: UiText?
        get() {
            val state = when (kind) {
                UnlockKind.OpenPassword -> UiText.Resource(R.string.unlock_locked)
                UnlockKind.Limits -> UiText.Resource(R.string.unlock_limited)
                else -> null
            }
            return joinDetails(state, file?.size)
        }

    /** Why the button is off ("Enter the password", "This file isn't password-protected"). */
    val disabledReason: UiText?
        get() = when {
            isLoading || loadError != null -> null
            kind == UnlockKind.NotProtected -> UiText.Resource(R.string.unlock_not_protected)
            needsPassword && password.isEmpty() -> UiText.Resource(R.string.unlock_enter_password)
            else -> null
        }

    /** True when the button may be pressed. */
    val canStart: Boolean get() = !isLoading && loadError == null && disabledReason == null && !isStarting

    /** Never prints the password or the file (ADR-007). */
    override fun toString(): String =
        "UnlockUiState(kind=$kind, typed=${password.isNotEmpty()}, error=${loadError?.code})"
}

/** User actions on the Unlock screen. */
sealed interface UnlockEvent {
    /** Typing in the password field. */
    data class PasswordChanged(val text: String) : UnlockEvent {
        /** Never prints the password. */
        override fun toString(): String = "PasswordChanged"
    }

    /** A button on the load error. */
    data class ErrorAction(val action: UiAction) : UnlockEvent

    /** The bottom button, or Done on the keyboard. */
    data object Start : UnlockEvent
}

/** One-off effects of the Unlock screen. */
sealed interface UnlockEffect {
    /** Hand the job to Processing (the options hold only a `ToolSecretStore` handle). */
    data class Start(val file: PdfDocumentRef, val options: ToolOptions.Unlock) : UnlockEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start"
    }

    /** Leave the screen (back to the picker): load error action or the card's "Change". */
    data object Back : UnlockEffect
}
