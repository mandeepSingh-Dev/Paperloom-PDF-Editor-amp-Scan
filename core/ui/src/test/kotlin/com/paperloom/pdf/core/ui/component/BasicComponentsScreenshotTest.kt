/**
 * Screenshot tests for the basic components (`core:ui`, P3.2): one test per component, each in
 * light/dark at font scale 1.0 and 2.0, covering the enabled, disabled, loading and error states.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.res.painterResource
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.error.toUiMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BasicComponentsScreenshotTest {

    @Test
    fun topBar() = captureComponent("app_top_bar", padded = false) {
        AppTopBar(title = "Merge PDFs", onBack = {}) {
            AppIconButton(icon = painterResource(R.drawable.ic_more_vert), contentDescription = "More", onClick = {})
        }
        AppTopBar(title = "Files")
    }

    @Test
    fun primaryButton() = captureComponent("primary_button") {
        PrimaryButton(text = "Merge PDFs", onClick = {})
        PrimaryButton(text = "Merge PDFs", onClick = {}, loading = true)
        PrimaryButton(text = "Merge PDFs", onClick = {}, enabled = false)
    }

    @Test
    fun secondaryButton() = captureComponent("secondary_button") {
        SecondaryButton(text = "Choose another file", onClick = {})
        SecondaryButton(text = "Choose another file", onClick = {}, enabled = false)
    }

    @Test
    fun textButton() = captureComponent("app_text_button") {
        Row {
            AppTextButton(text = "Cancel", onClick = {})
            AppTextButton(text = "Skip", onClick = {}, enabled = false)
        }
    }

    @Test
    fun iconButton() = captureComponent("app_icon_button") {
        Row {
            AppIconButton(icon = painterResource(R.drawable.ic_arrow_back), contentDescription = "Back", onClick = {})
            AppIconButton(
                icon = painterResource(R.drawable.ic_close),
                contentDescription = "Close",
                onClick = {},
                enabled = false
            )
        }
    }

    @Test
    fun switch() = captureComponent("app_switch", padded = false) {
        AppSwitch(checked = true, onCheckedChange = {}, label = "Keep screen on")
        AppSwitch(checked = false, onCheckedChange = {}, label = "Dark mode", description = "Follow the system")
        AppSwitch(checked = false, onCheckedChange = {}, label = "Disabled", enabled = false)
    }

    @Test
    fun chipRow() = captureComponent("chip_row") {
        ChipRow(labels = listOf("All", "Recent", "Favourites", "Shared"), selectedIndex = 1, onSelect = {})
    }

    @Test
    fun segmentedControl() = captureComponent("segmented_control") {
        SegmentedControl(options = listOf("Low", "Medium", "High"), selectedIndex = 1, onSelect = {})
        SegmentedControl(options = listOf("List", "Grid"), selectedIndex = 0, onSelect = {}, enabled = false)
    }

    @Test
    fun slider() = captureComponent("slider_with_value") {
        SliderWithValue(label = "Image quality", value = 0.8f, valueText = "80 %", onValueChange = {})
    }

    @Test
    fun passwordField() = captureComponent("password_field") {
        PasswordField(value = "secret", onValueChange = {})
        PasswordField(value = "wrong", onValueChange = {}, error = AppError.WrongPassword().toUiMessage().body)
    }

    @Test
    fun pageRangeField() = captureComponent("page_range_field") {
        PageRangeField(value = "1-3, 7", onValueChange = {}, pageCount = 24)
        PageRangeField(
            value = "1-30",
            onValueChange = {},
            pageCount = 24,
            error = AppError.InvalidRange(maxPage = 24).toUiMessage().body
        )
    }
}
