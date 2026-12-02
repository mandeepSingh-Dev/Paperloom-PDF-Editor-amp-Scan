/**
 * Behaviour tests for the logic inside basic and feedback components (`core:ui`, P3.2/P3.3):
 * debouncing, loading/disabled blocking, toggles, selection callbacks, password visibility and
 * the disabled-reason line. Robolectric Compose tests on the JVM.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BasicComponentsBehaviorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setThemed(content: @androidx.compose.runtime.Composable () -> Unit) =
        composeRule.setContent { PaperloomTheme(reduceMotion = true) { content() } }

    @Test
    fun primaryButtonDebouncesDoubleTap() {
        var clicks = 0
        setThemed { PrimaryButton(text = "Go", onClick = { clicks++ }) }
        composeRule.onNodeWithText("Go").performClick().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun primaryButtonIgnoresClicksWhileLoading() {
        var clicks = 0
        setThemed { PrimaryButton(text = "Go", onClick = { clicks++ }, loading = true) }
        composeRule.onNodeWithText("Go").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("Go")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading"))
        assertEquals(0, clicks)
    }

    @Test
    fun disabledSecondaryButtonIgnoresClicks() {
        var clicks = 0
        setThemed { SecondaryButton(text = "Cancel", onClick = { clicks++ }, enabled = false) }
        composeRule.onNodeWithText("Cancel").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun switchRowTogglesAndReportsState() {
        setThemed {
            var checked by remember { mutableStateOf(false) }
            AppSwitch(checked = checked, onCheckedChange = { checked = it }, label = "Keep screen on")
        }
        composeRule.onNodeWithText("Keep screen on").assertIsOff().performClick()
        composeRule.onNodeWithText("Keep screen on").assertIsOn()
    }

    @Test
    fun chipRowReportsTappedIndexAndSelection() {
        var selected = -1
        setThemed { ChipRow(labels = listOf("All", "Recent"), selectedIndex = 0, onSelect = { selected = it }) }
        composeRule.onNodeWithText("All").assertIsSelected()
        composeRule.onNodeWithText("Recent").performClick()
        assertEquals(1, selected)
    }

    @Test
    fun segmentedControlReportsTappedIndex() {
        var selected = -1
        setThemed {
            SegmentedControl(options = listOf("Low", "High"), selectedIndex = 0, onSelect = { selected = it })
        }
        composeRule.onNodeWithText("High").performClick()
        assertEquals(1, selected)
    }

    @Test
    fun passwordEyeTogglesVisibility() {
        setThemed { PasswordField(value = "secret", onValueChange = {}) }
        composeRule.onNodeWithContentDescription("Show password").performClick()
        composeRule.onNodeWithContentDescription("Hide password").assertExists()
    }

    @Test
    fun stickyCtaShowsReasonOnlyWhenDisabled() {
        var enabled by mutableStateOf(false)
        setThemed {
            StickyBottomCta(text = "Merge", onClick = {}, enabled = enabled, disabledReason = "Select at least 2 files")
        }
        composeRule.onNodeWithText("Select at least 2 files").assertExists()
        enabled = true
        composeRule.onNodeWithText("Select at least 2 files").assertDoesNotExist()
    }
}
