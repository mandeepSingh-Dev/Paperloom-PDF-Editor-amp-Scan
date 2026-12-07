/**
 * Every failure the app can report, as typed values (`core:common`, P2.2, ADR-006).
 *
 * Repositories return these inside `AppResult.Failure`; `core:ui` maps each one to a
 * plain-language `UiMessage`. One subtype per [ErrorCode]; subtypes carry only the data the
 * message needs (never file names or paths, ADR-007). [cause] is for logs and crash reports only
 * and is never shown to the user.
 */
package com.paperloom.pdf.core.common.error

/** A failure with a stable catalogue [code] and an optional underlying [cause]. */
sealed class AppError(val code: ErrorCode) {

    /** The exception behind this error, if any; for logging only. */
    abstract val cause: Throwable?

    // --- E01–E19 File & storage ---
    data class FileNotFound(override val cause: Throwable? = null) : AppError(ErrorCode.FILE_NOT_FOUND)
    data class PermissionLost(override val cause: Throwable? = null) : AppError(ErrorCode.PERMISSION_LOST)

    /** @property requiredBytes extra space needed, when known; shown as "Free up about 40 MB". */
    data class StorageFull(val requiredBytes: Long? = null, override val cause: Throwable? = null) :
        AppError(ErrorCode.STORAGE_FULL)

    data class ReadFailed(override val cause: Throwable? = null) : AppError(ErrorCode.READ_FAILED)
    data class WriteFailed(override val cause: Throwable? = null) : AppError(ErrorCode.WRITE_FAILED)
    data class NameInvalid(override val cause: Throwable? = null) : AppError(ErrorCode.NAME_INVALID)
    data class NameExists(override val cause: Throwable? = null) : AppError(ErrorCode.NAME_EXISTS)
    data class AccessDenied(override val cause: Throwable? = null) : AppError(ErrorCode.ACCESS_DENIED)
    data class FileTooLarge(override val cause: Throwable? = null) : AppError(ErrorCode.FILE_TOO_LARGE)
    data class NotAPdf(override val cause: Throwable? = null) : AppError(ErrorCode.NOT_A_PDF)

    // --- E20–E39 PDF content ---
    data class Corrupt(override val cause: Throwable? = null) : AppError(ErrorCode.CORRUPT)
    data class PasswordRequired(override val cause: Throwable? = null) : AppError(ErrorCode.PASSWORD_REQUIRED)
    data class WrongPassword(override val cause: Throwable? = null) : AppError(ErrorCode.WRONG_PASSWORD)
    data class UnsupportedXfa(override val cause: Throwable? = null) : AppError(ErrorCode.UNSUPPORTED_XFA)
    data class UnsupportedSigned(override val cause: Throwable? = null) : AppError(ErrorCode.UNSUPPORTED_SIGNED)
    data class UnsupportedRestricted(override val cause: Throwable? = null) :
        AppError(ErrorCode.UNSUPPORTED_RESTRICTED)
    data class NoText(override val cause: Throwable? = null) : AppError(ErrorCode.NO_TEXT)
    data class EmptyDocument(override val cause: Throwable? = null) : AppError(ErrorCode.EMPTY_DOCUMENT)
    data class UnsupportedScript(override val cause: Throwable? = null) : AppError(ErrorCode.UNSUPPORTED_SCRIPT)

    // --- E40–E59 Tools & processing ---
    data class OutOfMemory(override val cause: Throwable? = null) : AppError(ErrorCode.OUT_OF_MEMORY)
    data class ToolFailed(override val cause: Throwable? = null) : AppError(ErrorCode.TOOL_FAILED)
    data class NotSmaller(override val cause: Throwable? = null) : AppError(ErrorCode.NOT_SMALLER)

    /** @property maxPage last valid page number, shown as "Use pages between 1 and 24". */
    data class InvalidRange(val maxPage: Int, override val cause: Throwable? = null) :
        AppError(ErrorCode.INVALID_RANGE)

    data class TimedOut(override val cause: Throwable? = null) : AppError(ErrorCode.TIMED_OUT)

    /** The user cancelled; never shown. Not used for coroutine cancellation, which is rethrown. */
    data class Cancelled(override val cause: Throwable? = null) : AppError(ErrorCode.CANCELLED)

    // --- E60–E69 Scanner, OCR, ML ---
    data class ScannerUnavailable(override val cause: Throwable? = null) : AppError(ErrorCode.SCANNER_UNAVAILABLE)
    data class ModelDownloadFailed(override val cause: Throwable? = null) :
        AppError(ErrorCode.MODEL_DOWNLOAD_FAILED)
    data class OcrFailed(override val cause: Throwable? = null) : AppError(ErrorCode.OCR_FAILED)

    // --- E70–E79 Billing ---
    data class BillingUnavailable(override val cause: Throwable? = null) : AppError(ErrorCode.BILLING_UNAVAILABLE)
    data class PurchasePending(override val cause: Throwable? = null) : AppError(ErrorCode.PURCHASE_PENDING)
    data class PurchaseFailed(override val cause: Throwable? = null) : AppError(ErrorCode.PURCHASE_FAILED)
    data class NothingToRestore(override val cause: Throwable? = null) : AppError(ErrorCode.NOTHING_TO_RESTORE)

    // --- E80–E89 Security & vault ---

    /** @property attemptsLeft wrong tries allowed before a cooldown. */
    data class WrongPin(val attemptsLeft: Int, override val cause: Throwable? = null) : AppError(ErrorCode.WRONG_PIN)

    /** @property retryAfterSeconds how long the user must wait before trying again. */
    data class LockedOut(val retryAfterSeconds: Long, override val cause: Throwable? = null) :
        AppError(ErrorCode.LOCKED_OUT)

    data class KeyInvalidated(override val cause: Throwable? = null) : AppError(ErrorCode.KEY_INVALIDATED)

    /** The supplied high-entropy recovery code did not match. */
    data object InvalidRecoveryCode : AppError(ErrorCode.INVALID_RECOVERY_CODE) {
        override val cause: Throwable? = null
    }

    /** A private operation requires an active vault session. */
    data object VaultLocked : AppError(ErrorCode.VAULT_LOCKED) {
        override val cause: Throwable? = null
    }

    // --- E90–E99 Internal ---
    data class Network(override val cause: Throwable? = null) : AppError(ErrorCode.NETWORK)
    data class Unknown(override val cause: Throwable? = null) : AppError(ErrorCode.UNKNOWN)
}
