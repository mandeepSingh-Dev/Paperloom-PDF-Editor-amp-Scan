/**
 * One sample of every `AppError` subtype (`core:ui`, error, P3.5).
 *
 * Feeds the error demo in the debug component gallery (`:app`, debug builds) and the `ErrorView`
 * tests, so every catalogue message can be seen and checked in one place. Release builds never
 * reference it, so R8 removes it.
 */
package com.paperloom.pdf.core.ui.error

import com.paperloom.pdf.core.common.error.AppError

/** Sample errors with realistic arguments (sizes, page counts, attempts). */
object ErrorSamples {

    /** One instance per `ErrorCode`, in catalogue order. Adding an `AppError`? Add it here too. */
    val all: List<AppError> = listOf(
        AppError.FileNotFound(),
        AppError.PermissionLost(),
        AppError.StorageFull(requiredBytes = SAMPLE_REQUIRED_BYTES),
        AppError.ReadFailed(),
        AppError.WriteFailed(),
        AppError.NameInvalid(),
        AppError.NameExists(),
        AppError.AccessDenied(),
        AppError.FileTooLarge(),
        AppError.NotAPdf(),
        AppError.Corrupt(),
        AppError.PasswordRequired(),
        AppError.WrongPassword(),
        AppError.UnsupportedXfa(),
        AppError.UnsupportedSigned(),
        AppError.UnsupportedRestricted(),
        AppError.NoText(),
        AppError.EmptyDocument(),
        AppError.UnsupportedScript(),
        AppError.OutOfMemory(),
        AppError.ToolFailed(),
        AppError.NotSmaller(),
        AppError.InvalidRange(maxPage = SAMPLE_PAGE_COUNT),
        AppError.TimedOut(),
        AppError.Cancelled(),
        AppError.ScannerUnavailable(),
        AppError.ModelDownloadFailed(),
        AppError.OcrFailed(),
        AppError.BillingUnavailable(),
        AppError.PurchasePending(),
        AppError.PurchaseFailed(),
        AppError.NothingToRestore(),
        AppError.WrongPin(attemptsLeft = SAMPLE_ATTEMPTS_LEFT),
        AppError.LockedOut(retryAfterSeconds = SAMPLE_LOCKOUT_SECONDS),
        AppError.KeyInvalidated(),
        AppError.InvalidRecoveryCode,
        AppError.VaultLocked,
        AppError.Network(),
        AppError.Unknown()
    )

    private const val SAMPLE_REQUIRED_BYTES = 42_000_000L
    private const val SAMPLE_PAGE_COUNT = 24
    private const val SAMPLE_ATTEMPTS_LEFT = 2
    private const val SAMPLE_LOCKOUT_SECONDS = 30L
}
