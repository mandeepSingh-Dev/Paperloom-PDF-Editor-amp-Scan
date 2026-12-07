/**
 * Crop's upright page preview, draggable crop frame and scope controls.
 */
package com.paperloom.pdf.feature.tools.pages.sizing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.model.tool.CropPageScope
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.CropFrame
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import kotlin.math.roundToInt

/**
 * Shows [state]'s preview and crop options.
 *
 * @param onEvent receives navigation, margin and frame events.
 * @param modifier controls the width and position.
 */
@Composable
internal fun CropControls(state: PageSizingState, onEvent: (SizingEvent) -> Unit, modifier: Modifier = Modifier) {
    val crop = state.crop
    val selected = CropPageScope.entries
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        CropPageNavigation(state, onEvent)
        CropPreviewPage(state, onEvent)
        Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
            SecondaryButton(
                text = stringResource(R.string.sizing_reset),
                onClick = { onEvent(SizingEvent.Reset) },
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.sizing_auto_detect),
                onClick = { onEvent(SizingEvent.Detect) },
                modifier = Modifier.weight(2f),
                enabled = !crop.detecting
            )
        }
        if (crop.auto) Text(stringResource(R.string.sizing_auto_active), style = PaperloomTheme.typography.bodySmall)
        Text(stringResource(R.string.sizing_apply_to), style = PaperloomTheme.typography.labelLarge)
        ChipRow(
            labels = listOf(
                stringResource(R.string.sizing_current),
                stringResource(R.string.sizing_all),
                stringResource(R.string.sizing_odd),
                stringResource(R.string.sizing_even)
            ),
            selectedIndex = crop.scope.ordinal,
            onSelect = { onEvent(SizingEvent.Scope(selected[it])) }
        )
    }
}

/** Selects the current PDF page and announces its one-based position. */
@Composable
private fun CropPageNavigation(state: PageSizingState, onEvent: (SizingEvent) -> Unit) {
    val page = state.crop.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SecondaryButton(
            text = stringResource(R.string.sizing_previous),
            onClick = { onEvent(SizingEvent.Page(page - 1)) },
            enabled = page > 0
        )
        Text(stringResource(R.string.sizing_page_of, page + 1, state.count))
        SecondaryButton(
            stringResource(R.string.sizing_next),
            { onEvent(SizingEvent.Page(page + 1)) },
            enabled = page + 1 < state.count
        )
    }
}

/** Fits the page and its frame to the same bounds so drag coordinates map directly to CropBox. */
@Composable
private fun CropPreviewPage(state: PageSizingState, onEvent: (SizingEvent) -> Unit) {
    val draft = state.crop
    val pageGeometry = state.geometries.getOrNull(draft.current) ?: return
    val ratio = (pageGeometry.displayedWidth / pageGeometry.displayedHeight).coerceIn(MIN_ASPECT, MAX_ASPECT)
    val maxWidth = PaperloomTheme.sizes.cropPreviewHeight * ratio
    val requestWidth = with(LocalDensity.current) { PaperloomTheme.sizes.cropPreviewHeight.roundToPx() }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxWidth()) {
            PdfPageImage(
                model = PdfPageRequest(state.ref, draft.current, requestWidth),
                aspectRatio = ratio,
                contentDescription = stringResource(R.string.sizing_page_of, draft.current + 1, state.count)
            )
            CropFrame(
                crop = draft.rect,
                contentDescription = stringResource(
                    R.string.sizing_crop_frame,
                    (draft.rect.width * PERCENT).roundToInt(),
                    (draft.rect.height * PERCENT).roundToInt()
                ),
                onCropChange = { onEvent(SizingEvent.Bounds(it)) },
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

private const val PERCENT = 100f

/** Matches the shared PDF preview's supported aspect ratio range. */
private const val MIN_ASPECT = 0.125f
private const val MAX_ASPECT = 8f
