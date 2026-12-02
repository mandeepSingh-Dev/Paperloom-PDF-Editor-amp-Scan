/**
 * What the user sees for an error (`core:ui`, P2.2, ADR-006 rules 3–5).
 *
 * Built from an `AppError` by `toUiMessage()` and rendered by one shared component per surface:
 * `ErrorView` (whole screen), snackbar (failed action) or `AppDialog` (blocking choice), all
 * added in Phase 3. Screens decide the surface; the message content is always the same.
 */
package com.paperloom.pdf.core.ui.error

import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R

/**
 * A ready-to-render error message.
 *
 * @property title short headline, e.g. "Not enough space".
 * @property body what happened and what to do next.
 * @property primaryAction main button, or null when the message only informs.
 * @property secondaryAction optional second button.
 * @property code catalogue code, shown small as "Code E03" for support.
 */
data class UiMessage(
    val title: UiText,
    val body: UiText,
    val primaryAction: UiAction? = null,
    val secondaryAction: UiAction? = null,
    val code: ErrorCode
) {
    /** "Code E03", ready to show under the body. */
    val codeLabel: UiText get() = UiText.Resource(R.string.error_code_label, listOf(code.id))
}

/**
 * A typed button on an error message. The screen's ViewModel decides what each action does
 * (e.g. [Retry] re-runs the failed operation); [label] is only the button text.
 */
enum class UiAction(val label: Int) {
    Retry(R.string.error_action_retry),
    ChooseAnotherFile(R.string.error_action_choose_file),
    OpenAgain(R.string.error_action_open_again),
    FreeUpSpace(R.string.error_action_free_space),
    ChooseFolder(R.string.error_action_choose_folder),
    KeepBoth(R.string.error_action_keep_both),
    Replace(R.string.error_action_replace),
    OpenSettings(R.string.error_action_open_settings),
    Report(R.string.error_action_report),
    EnterPassword(R.string.error_action_enter_password),
    OpenInViewer(R.string.error_action_open_viewer),
    SaveCopy(R.string.error_action_save_copy),
    Cancel(R.string.error_action_cancel),
    Ok(R.string.error_action_ok),
    RunOcr(R.string.error_action_run_ocr),
    ImagesToPdf(R.string.error_action_images_to_pdf),
    UseRecoveryCode(R.string.error_action_recovery_code),
    EnterPin(R.string.error_action_enter_pin)
}
