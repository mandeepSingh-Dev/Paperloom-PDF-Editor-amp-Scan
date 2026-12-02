/**
 * First screenshot test (`core:ui`, P2.4): proves Robolectric + Roborazzi render real pixels,
 * resolve `core:ui` strings and produce all four variants. Replaced by the `ErrorView` screenshot
 * test once that component exists (P3.4).
 */
package com.paperloom.pdf.core.ui.error

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.testing.screenshot.captureVariants
import com.paperloom.pdf.core.ui.text.asString
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UiMessageScreenshotTest {

    @Test
    fun storageFullMessage() = captureVariants("ui_message_storage_full") {
        val message = AppError.StorageFull(requiredBytes = 42_000_000).toUiMessage()
        MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
            Surface {
                Column(Modifier.padding(16.dp)) {
                    Text(message.title.asString(), style = MaterialTheme.typography.titleMedium)
                    Text(message.body.asString())
                    Text(message.codeLabel.asString(), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
