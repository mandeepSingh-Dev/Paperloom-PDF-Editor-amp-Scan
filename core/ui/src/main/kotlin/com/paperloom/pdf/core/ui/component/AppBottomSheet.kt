/**
 * Modal bottom sheet (`core:ui`, component, P3.3, ADR-009 §3).
 *
 * File actions, sort options, pickers. Material 3's sheet supplies the slide/scrim transitions
 * and handles system back (closes the sheet before the screen, see `PaperloomNavHost`); this
 * component adds the theme colours, the rounded top, an optional title row with a close button,
 * and screen-edge padding.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Bottom sheet shown while it is in the composition; remove it (state flag in the ViewModel)
 * when [onDismissRequest] is called.
 *
 * @param onDismissRequest called after the user swipes down, taps the scrim, presses back or
 *   taps the close button.
 * @param modifier applied to the sheet.
 * @param title optional heading; when set, a close button is shown next to it.
 * @param content sheet body, laid out in a column with screen-edge padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PaperloomTheme.colors
    val scope = rememberCoroutineScope()
    // Created here rather than taken as a parameter so callers don't need to opt in to the
    // experimental SheetState API. Fully expanded: our sheets are short.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = PaperloomTheme.radii.xl, topEnd = PaperloomTheme.radii.xl),
        containerColor = colors.surface,
        contentColor = colors.content,
        scrimColor = colors.scrim,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                width = PaperloomTheme.sizes.sheetHandleWidth,
                height = PaperloomTheme.sizes.sheetHandleHeight,
                color = colors.outline
            )
        }
    ) {
        AppBottomSheetContent(
            title = title,
            // Animate the sheet away first, then tell the caller, so it doesn't vanish abruptly.
            onClose = {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) onDismissRequest()
                }
            },
            content = content
        )
    }
}

/**
 * The sheet's inner layout, separate so screenshot tests can render it without a window
 * (Robolectric captures don't include the sheet's popup window).
 */
@Composable
internal fun AppBottomSheetContent(
    title: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, bottom = spacing.lg)
    ) {
        if (title != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = PaperloomTheme.typography.titleLarge,
                    color = PaperloomTheme.colors.content
                )
                AppIconButton(
                    icon = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.cd_close),
                    onClick = onClose
                )
            }
        }
        content()
    }
}

@PreviewLightDark
@Composable
private fun AppBottomSheetPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            AppBottomSheetContent(title = "Sort by", onClose = {}) {
                SegmentedControl(options = listOf("Name", "Date", "Size"), selectedIndex = 1, onSelect = {})
            }
        }
    }
}
