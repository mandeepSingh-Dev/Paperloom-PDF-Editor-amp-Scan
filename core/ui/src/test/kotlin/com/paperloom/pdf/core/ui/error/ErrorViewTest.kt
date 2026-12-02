/**
 * Behaviour tests for `ErrorView` and `ErrorSamples` (`core:ui`, P3.4/P3.5): buttons report their
 * `UiAction`, the code label is shown, and every sample error (the gallery's error demo) renders
 * without crashing, i.e. every catalogue string has the format arguments it needs.
 */
package com.paperloom.pdf.core.ui.error

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ErrorViewTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun samplesCoverEveryErrorCodeOnce() {
        assertEquals(ErrorCode.entries, ErrorSamples.all.map { it.code })
    }

    @Test
    fun buttonsReportTheirActions() {
        val tapped = mutableListOf<UiAction>()
        composeRule.setContent {
            PaperloomTheme(reduceMotion = true) {
                ErrorView(message = AppError.StorageFull().toUiMessage(), onAction = { tapped += it })
            }
        }
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.onNodeWithText("Free up space").performClick()
        composeRule.onNodeWithText("Code E03").assertExists()
        assertEquals(listOf(UiAction.Retry, UiAction.FreeUpSpace), tapped)
    }

    @Test
    fun everySampleRenders() {
        var error: AppError by mutableStateOf(ErrorSamples.all.first())
        composeRule.setContent {
            PaperloomTheme(reduceMotion = true) { ErrorView(message = error.toUiMessage(), onAction = {}) }
        }
        ErrorSamples.all.forEach { sample ->
            error = sample
            composeRule.onNodeWithText("Code ${sample.code.id}").assertExists()
        }
    }
}
