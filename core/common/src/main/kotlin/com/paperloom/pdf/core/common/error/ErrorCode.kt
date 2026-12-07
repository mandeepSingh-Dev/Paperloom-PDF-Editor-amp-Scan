/**
 * Stable error codes from the catalogue in `docs/decisions/ADR-006-error-handling.md`
 * (`core:common`, P2.2).
 *
 * The code (e.g. "E03") is shown small under error messages and sent to crash reporting, so
 * support can identify a problem without seeing the user's file. Codes are permanent: never
 * renumber or reuse one; add new codes in the matching range.
 */
package com.paperloom.pdf.core.common.error

/**
 * One catalogue entry.
 *
 * @property id the code shown to users and logged, e.g. "E03".
 * @property userVisible false for codes that are never shown (only [CANCELLED]).
 */
enum class ErrorCode(val id: String, val userVisible: Boolean = true) {
    // E01–E19 File & storage
    FILE_NOT_FOUND("E01"),
    PERMISSION_LOST("E02"),
    STORAGE_FULL("E03"),
    READ_FAILED("E04"),
    WRITE_FAILED("E05"),
    NAME_INVALID("E06"),
    NAME_EXISTS("E07"),
    ACCESS_DENIED("E08"),
    FILE_TOO_LARGE("E09"),
    NOT_A_PDF("E10"),

    // E20–E39 PDF content
    CORRUPT("E20"),
    PASSWORD_REQUIRED("E21"),
    WRONG_PASSWORD("E22"),
    UNSUPPORTED_XFA("E23"),
    UNSUPPORTED_SIGNED("E24"),
    UNSUPPORTED_RESTRICTED("E25"),
    NO_TEXT("E26"),
    EMPTY_DOCUMENT("E27"),
    UNSUPPORTED_SCRIPT("E28"),

    // E40–E59 Tools & processing
    OUT_OF_MEMORY("E40"),
    TOOL_FAILED("E41"),
    NOT_SMALLER("E42"),
    INVALID_RANGE("E43"),
    TIMED_OUT("E44"),
    CANCELLED("E45", userVisible = false),

    // E60–E69 Scanner, OCR, ML
    SCANNER_UNAVAILABLE("E60"),
    MODEL_DOWNLOAD_FAILED("E61"),
    OCR_FAILED("E62"),

    // E70–E79 Billing
    BILLING_UNAVAILABLE("E70"),
    PURCHASE_PENDING("E71"),
    PURCHASE_FAILED("E72"),
    NOTHING_TO_RESTORE("E73"),

    // E80–E89 Security & vault
    WRONG_PIN("E80"),
    LOCKED_OUT("E81"),
    KEY_INVALIDATED("E82"),
    INVALID_RECOVERY_CODE("E83"),
    VAULT_LOCKED("E84"),

    // E90–E99 Internal
    NETWORK("E90"),
    UNKNOWN("E99")
}
