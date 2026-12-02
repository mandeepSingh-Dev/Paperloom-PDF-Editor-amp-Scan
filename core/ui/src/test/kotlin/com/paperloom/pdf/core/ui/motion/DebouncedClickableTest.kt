/**
 * Compose UI test for `debouncedClickable` and `rememberDebouncedOnClick` (`core:ui`, P3.1b):
 * a fast double tap runs the action once. Runs on the JVM with Robolectric.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DebouncedClickableTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun modifierRunsOnceForDoubleTap() {
        var clicks = 0
        composeRule.setContent {
            PaperloomTheme(reduceMotion = true) {
                Box(Modifier.size(48.dp).testTag(TAG).debouncedClickable { clicks++ })
            }
        }
        composeRule.onNodeWithTag(TAG).performClick().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun rememberedLambdaRunsOnceForDoubleTap() {
        var clicks = 0
        composeRule.setContent {
            PaperloomTheme(reduceMotion = true) {
                Button(onClick = rememberDebouncedOnClick { clicks++ }, modifier = Modifier.testTag(TAG)) {
                    Text("Go")
                }
            }
        }
        composeRule.onNodeWithTag(TAG).performClick().performClick()
        assertEquals(1, clicks)
    }

    private companion object {
        const val TAG = "target"
    }
}
