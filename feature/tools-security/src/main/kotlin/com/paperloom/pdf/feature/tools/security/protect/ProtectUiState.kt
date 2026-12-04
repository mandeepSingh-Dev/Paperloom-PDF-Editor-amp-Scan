/**
 * State, events and effects of the Protect screen (`feature:tools-security`, P9.2, canvas
 * `Protect`).
 *
 * Password + confirmation with a strength meter, the "can't be recovered" warning and an
 * Advanced section (AES-256 by default, AES-128 for very old readers). The passwords live only in
 * this in-memory state (never in saved state or logs, ADR-007); Start hands the password to
 * `ToolSecretStore` and sends only its handle (ADR-010).
 */
package com.paperloom.pdf.feature.tools.security.protect

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile

/**
 * Everything the Protect screen shows.
 *
 * @property tool the Protect tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name and size once read; null while loading or after a failure.
 * @property loadError why the file can't be used, or null.
 * @property password what's typed in "Password". Never logged.
 * @property confirm what's typed in "Confirm password". Never logged.
 * @property confirmTouched the confirm field was submitted (Done / Start): a mismatch shows even
 *   if it's shorter than the password.
 * @property advancedOpen the Advanced section is expanded.
 * @property aes128 AES-128 chosen instead of AES-256.
 * @property validationError a problem shown above the button (catalogue title), or null.
 * @property shakeTrigger bumped on every failed Start.
 * @property isStarting the file is being checked before Processing.
 */
data class ProtectUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: SecurityToolFile? = null,
    val loadError: UiMessage? = null,
    val password: String = "",
    val confirm: String = "",
    val confirmTouched: Boolean = false,
    val advancedOpen: Boolean = false,
    val aes128: Boolean = false,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** The file is still being read. */
    val isLoading: Boolean get() = file == null && loadError == null

    /** The meter's reading (Too short while empty). */
    val strength: PasswordStrength get() = PasswordStrength.of(password)

    /** Both fields filled and equal ("Passwords match" with a tick). */
    val matches: Boolean get() = confirm.isNotEmpty() && confirm == password

    /**
     * "Passwords don't match" under the confirm field, once it can't be a half-typed match: after
     * Done / Start, or when it's at least as long as the password.
     */
    val confirmError: UiText?
        get() = if (confirm.isNotEmpty() && !matches && (confirmTouched || confirm.length >= password.length)) {
            UiText.Resource(R.string.protect_mismatch)
        } else {
            null
        }

    /** Why the button is off ("Enter a password", "Use at least 6 characters", "Type the same password twice"). */
    val disabledReason: UiText?
        get() = when {
            file == null -> null
            password.isEmpty() -> UiText.Resource(R.string.protect_enter_password)
            password.length < PasswordStrength.MIN_LENGTH ->
                UiText.Resource(R.string.protect_too_short, listOf(PasswordStrength.MIN_LENGTH))
            !matches -> UiText.Resource(R.string.protect_confirm_reason)
            else -> null
        }

    /** True when the button may be pressed. */
    val canStart: Boolean get() = file != null && disabledReason == null && !isStarting

    /** "1.9 MB" on the file card. */
    val cardDetails: UiText? get() = file?.size

    /** The Advanced row's summary line. */
    val advancedSummary: UiText
        get() = UiText.Resource(if (aes128) R.string.protect_advanced_aes128 else R.string.protect_advanced_aes256)

    /** Never prints the passwords or the file (ADR-007). */
    override fun toString(): String =
        "ProtectUiState(strength=$strength, matches=$matches, aes128=$aes128, error=${loadError?.code})"
}

/** User actions on the Protect screen. */
sealed interface ProtectEvent {
    /** Typing in "Password". */
    data class PasswordChanged(val text: String) : ProtectEvent {
        /** Never prints the password. */
        override fun toString(): String = "PasswordChanged"
    }

    /** Typing in "Confirm password". */
    data class ConfirmChanged(val text: String) : ProtectEvent {
        /** Never prints the password. */
        override fun toString(): String = "ConfirmChanged"
    }

    /** The keyboard's Done in "Confirm password". */
    data object ConfirmDone : ProtectEvent

    /** Tap on the Advanced row. */
    data object ToggleAdvanced : ProtectEvent

    /** AES-128 (true) or AES-256 (false). */
    data class SetAes128(val aes128: Boolean) : ProtectEvent

    /** A button on the load error. */
    data class ErrorAction(val action: UiAction) : ProtectEvent

    /** The bottom button. */
    data object Start : ProtectEvent
}

/** One-off effects of the Protect screen. */
sealed interface ProtectEffect {
    /** Hand the job to Processing (the options hold only a `ToolSecretStore` handle). */
    data class Start(val file: PdfDocumentRef, val options: ToolOptions.Protect) : ProtectEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start($options)"
    }

    /** Leave the screen (back to the picker) after a load error. */
    data object Back : ProtectEffect
}
