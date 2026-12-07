/**
 * The single `AppError → UiMessage` mapping (`core:ui`, P2.2, ADR-006 rule 3).
 *
 * Every user-visible error in the app goes through [toUiMessage]; screens never write their own
 * error text. The `when` is exhaustive over the sealed `AppError`, so adding a new error type
 * fails compilation here until it has a message.
 */
package com.paperloom.pdf.core.ui.error

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R

/** Builds the user-facing message for this error. Inline errors (E06, E22, E43, E80) have no actions. */
@Suppress("CyclomaticComplexMethod", "LongMethod") // One flat branch per catalogue entry; splitting hurts readability.
fun AppError.toUiMessage(): UiMessage = when (this) {
    is AppError.FileNotFound -> msg(R.string.error_e01_title, R.string.error_e01_body, UiAction.ChooseAnotherFile)

    is AppError.PermissionLost -> msg(R.string.error_e02_title, R.string.error_e02_body, UiAction.OpenAgain)

    is AppError.StorageFull -> {
        // Show the exact amount when the repository knew it; otherwise a generic hint.
        val body = requiredBytes?.let { UiText.Resource(R.string.error_e03_body_size, listOf(UiText.FileSize(it))) }
            ?: UiText.Resource(R.string.error_e03_body)
        msg(R.string.error_e03_title, body, UiAction.Retry, UiAction.FreeUpSpace)
    }

    is AppError.ReadFailed -> msg(R.string.error_e04_title, R.string.error_e04_body, UiAction.Retry)

    is AppError.WriteFailed ->
        msg(R.string.error_e05_title, R.string.error_e05_body, UiAction.ChooseFolder, UiAction.Retry)

    is AppError.NameInvalid -> msg(R.string.error_e06_title, R.string.error_e06_body)

    is AppError.NameExists -> msg(
        R.string.error_e07_title,
        R.string.error_e07_body,
        UiAction.KeepBoth,
        UiAction.Replace
    )

    is AppError.AccessDenied -> msg(R.string.error_e08_title, R.string.error_e08_body, UiAction.OpenSettings)

    is AppError.FileTooLarge -> msg(R.string.error_e09_title, R.string.error_e09_body, UiAction.ChooseAnotherFile)

    is AppError.NotAPdf -> msg(R.string.error_e10_title, R.string.error_e10_body, UiAction.ChooseAnotherFile)

    is AppError.Corrupt ->
        msg(R.string.error_e20_title, R.string.error_e20_body, UiAction.ChooseAnotherFile, UiAction.Report)

    is AppError.PasswordRequired -> msg(R.string.error_e21_title, R.string.error_e21_body, UiAction.EnterPassword)

    is AppError.WrongPassword -> msg(R.string.error_e22_title, R.string.error_e22_body)

    is AppError.UnsupportedXfa -> msg(R.string.error_e23_title, R.string.error_e23_body, UiAction.OpenInViewer)

    is AppError.UnsupportedSigned ->
        msg(R.string.error_e24_title, R.string.error_e24_body, UiAction.SaveCopy, UiAction.Cancel)

    is AppError.UnsupportedRestricted -> msg(R.string.error_e25_title, R.string.error_e25_body, UiAction.Ok)

    is AppError.NoText -> msg(R.string.error_e26_title, R.string.error_e26_body, UiAction.RunOcr)

    is AppError.EmptyDocument -> msg(R.string.error_e27_title, R.string.error_e27_body, UiAction.ChooseAnotherFile)

    is AppError.UnsupportedScript -> msg(R.string.error_e28_title, R.string.error_e28_body, UiAction.Ok)

    is AppError.OutOfMemory -> msg(R.string.error_e40_title, R.string.error_e40_body, UiAction.Retry, UiAction.Report)

    is AppError.ToolFailed -> msg(R.string.error_e41_title, R.string.error_e41_body, UiAction.Retry, UiAction.Report)

    is AppError.NotSmaller -> msg(R.string.error_e42_title, R.string.error_e42_body, UiAction.Ok)

    is AppError.InvalidRange ->
        msg(R.string.error_e43_title, UiText.Resource(R.string.error_e43_body, listOf(maxPage)))

    is AppError.TimedOut -> msg(R.string.error_e44_title, R.string.error_e44_body, UiAction.Retry)

    is AppError.Cancelled -> msg(R.string.error_e45_title, R.string.error_e45_body)

    is AppError.ScannerUnavailable -> msg(R.string.error_e60_title, R.string.error_e60_body, UiAction.ImagesToPdf)

    is AppError.ModelDownloadFailed -> msg(R.string.error_e61_title, R.string.error_e61_body, UiAction.Retry)

    is AppError.OcrFailed -> msg(R.string.error_e62_title, R.string.error_e62_body, UiAction.Retry, UiAction.Report)

    is AppError.BillingUnavailable -> msg(R.string.error_e70_title, R.string.error_e70_body, UiAction.Retry)

    is AppError.PurchasePending -> msg(R.string.error_e71_title, R.string.error_e71_body, UiAction.Ok)

    is AppError.PurchaseFailed -> msg(R.string.error_e72_title, R.string.error_e72_body, UiAction.Retry)

    is AppError.NothingToRestore -> msg(R.string.error_e73_title, R.string.error_e73_body, UiAction.Ok)

    is AppError.WrongPin -> msg(
        R.string.error_e80_title,
        UiText.Plural(R.plurals.error_e80_body, attemptsLeft, listOf(attemptsLeft))
    )

    is AppError.LockedOut -> {
        val seconds = retryAfterSeconds.toInt()
        msg(
            R.string.error_e81_title,
            UiText.Plural(R.plurals.error_e81_body, seconds, listOf(seconds)),
            UiAction.UseRecoveryCode
        )
    }

    is AppError.KeyInvalidated -> msg(R.string.error_e82_title, R.string.error_e82_body, UiAction.EnterPin)
    AppError.InvalidRecoveryCode -> msg(R.string.error_e83_title, R.string.error_e83_body)
    AppError.VaultLocked -> msg(R.string.error_e84_title, R.string.error_e84_body, UiAction.EnterPin)

    is AppError.Network -> msg(R.string.error_e90_title, R.string.error_e90_body, UiAction.Retry)

    is AppError.Unknown -> msg(R.string.error_e99_title, R.string.error_e99_body, UiAction.Retry, UiAction.Report)
}

/** Shorthand for a message whose body is a plain string resource. */
private fun AppError.msg(title: Int, body: Int, primary: UiAction? = null, secondary: UiAction? = null) =
    msg(title, UiText.Resource(body), primary, secondary)

/** Shorthand for a message with a prepared body. */
private fun AppError.msg(title: Int, body: UiText, primary: UiAction? = null, secondary: UiAction? = null) =
    UiMessage(UiText.Resource(title), body, primary, secondary, code)
