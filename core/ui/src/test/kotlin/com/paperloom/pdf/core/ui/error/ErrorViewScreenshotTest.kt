/**
 * Screenshot tests for `ErrorView` (`core:ui`, P3.4/P3.5). Replaces the P2.4 placeholder
 * `UiMessageScreenshotTest`: the same storage-full message, now rendered by the real component,
 * plus a message with two actions and an inline error without actions.
 */
package com.paperloom.pdf.core.ui.error

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.captureComponent
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ErrorViewScreenshotTest {

    @Test
    fun storageFullTwoActions() = captureComponent("error_view_storage_full") {
        ErrorView(message = AppError.StorageFull(requiredBytes = 42_000_000).toUiMessage(), onAction = {})
    }

    @Test
    fun corruptOneAction() = captureComponent("error_view_corrupt") {
        ErrorView(message = AppError.Corrupt().toUiMessage(), onAction = {})
    }

    @Test
    fun inlineErrorNoActions() = captureComponent("error_view_invalid_range") {
        ErrorView(message = AppError.InvalidRange(maxPage = 24).toUiMessage(), onAction = {})
    }
}
