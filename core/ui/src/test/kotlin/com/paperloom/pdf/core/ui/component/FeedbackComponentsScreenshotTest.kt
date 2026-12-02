/**
 * Screenshot tests for containers and feedback components (`core:ui`, P3.3). Sheets and dialogs
 * open their own windows, which Robolectric captures don't include, so their inner content
 * composables (`AppBottomSheetContent`, `AppDialogCard`, `AppSnackbar`) are captured instead.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FeedbackComponentsScreenshotTest {

    @Test
    fun bottomSheetContent() = captureComponent("app_bottom_sheet", padded = false) {
        Surface(color = PaperloomTheme.colors.surface) {
            AppBottomSheetContent(title = "Sort by", onClose = {}) {
                SegmentedControl(options = listOf("Name", "Date", "Size"), selectedIndex = 1, onSelect = {})
            }
        }
    }

    @Test
    fun dialog() = captureComponent("app_dialog") {
        AppDialogCard(
            title = "Delete 3 files?",
            body = "They'll be removed from this phone.",
            codeLabel = null,
            confirmText = "Delete",
            onConfirm = {},
            dismissText = "Cancel",
            onDismiss = {},
            destructive = true
        )
        AppMessageDialogCard(message = AppError.NameExists().toUiMessage(), onAction = {}, onDismiss = {})
    }

    @Test
    fun snackbar() = captureComponent("app_snackbar") {
        AppSnackbar(message = "3 files deleted", actionLabel = "Undo", onAction = {})
        AppSnackbar(message = "Saved to Downloads", actionLabel = null, onAction = {})
    }

    @Test
    fun stickyBottomCta() = captureComponent("sticky_bottom_cta", padded = false) {
        StickyBottomCta(text = "Merge 3 files", onClick = {})
        StickyBottomCta(text = "Merge", onClick = {}, enabled = false, disabledReason = "Select at least 2 files")
    }

    @Test
    fun progressRing() = captureComponent("progress_ring") {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ProgressRing(progress = 0f)
            ProgressRing(progress = 0.42f)
            ProgressRing(progress = null, modifier = Modifier)
        }
    }

    @Test
    fun skeletonLoader() = captureComponent("skeleton_loader", padded = false) {
        SkeletonLoader(rowCount = 3)
    }
}
