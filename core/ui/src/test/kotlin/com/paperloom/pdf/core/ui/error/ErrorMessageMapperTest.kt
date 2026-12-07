/**
 * Unit tests for `AppError.toUiMessage()` (`core:ui`, P2.2): every catalogue code has a message,
 * codes carry through, and inline errors have no buttons.
 */
package com.paperloom.pdf.core.ui.error

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ErrorMessageMapperTest {

    /** One instance of every AppError subtype. Adding a subtype? Add it here too. */
    private val allErrors: List<AppError> = listOf(
        AppError.FileNotFound(), AppError.PermissionLost(), AppError.StorageFull(), AppError.ReadFailed(),
        AppError.WriteFailed(), AppError.NameInvalid(), AppError.NameExists(), AppError.AccessDenied(),
        AppError.FileTooLarge(), AppError.NotAPdf(), AppError.Corrupt(), AppError.PasswordRequired(),
        AppError.WrongPassword(), AppError.UnsupportedXfa(), AppError.UnsupportedSigned(),
        AppError.UnsupportedRestricted(), AppError.NoText(), AppError.EmptyDocument(), AppError.UnsupportedScript(),
        AppError.OutOfMemory(), AppError.ToolFailed(), AppError.NotSmaller(), AppError.InvalidRange(maxPage = 24),
        AppError.TimedOut(), AppError.Cancelled(), AppError.ScannerUnavailable(), AppError.ModelDownloadFailed(),
        AppError.OcrFailed(), AppError.BillingUnavailable(), AppError.PurchasePending(), AppError.PurchaseFailed(),
        AppError.NothingToRestore(), AppError.WrongPin(attemptsLeft = 2), AppError.LockedOut(retryAfterSeconds = 30),
        AppError.KeyInvalidated(), AppError.InvalidRecoveryCode, AppError.VaultLocked,
        AppError.Network(), AppError.Unknown()
    )

    @Test
    fun everyErrorCodeHasExactlyOneSample() {
        assertEquals(ErrorCode.entries.toSet(), allErrors.map { it.code }.toSet())
        assertEquals(ErrorCode.entries.size, allErrors.size)
    }

    @Test
    fun messageCarriesTheErrorCode() {
        allErrors.forEach { assertEquals(it.code, it.toUiMessage().code) }
    }

    @Test
    fun inlineErrorsHaveNoActions() {
        listOf(AppError.NameInvalid(), AppError.WrongPassword(), AppError.InvalidRange(5), AppError.WrongPin(1))
            .map { it.toUiMessage() }
            .forEach {
                assertNull(it.primaryAction)
                assertNull(it.secondaryAction)
            }
    }

    @Test
    fun storageFullShowsSizeOnlyWhenKnown() {
        assertEquals(UiText.Resource(R.string.error_e03_body), AppError.StorageFull().toUiMessage().body)
        assertEquals(
            UiText.Resource(R.string.error_e03_body_size, listOf(UiText.FileSize(1024))),
            AppError.StorageFull(requiredBytes = 1024).toUiMessage().body
        )
    }

    @Test
    fun codeLabelUsesCodeId() {
        val label = AppError.Corrupt().toUiMessage().codeLabel
        assertEquals(UiText.Resource(R.string.error_code_label, listOf("E20")), label)
    }
}
