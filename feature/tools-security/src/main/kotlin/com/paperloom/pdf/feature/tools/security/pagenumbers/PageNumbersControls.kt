/**
 * Page Numbers controls in feature:tools-security, based on the format and position grids in the canvas.
 */
package com.paperloom.pdf.feature.tools.security.pagenumbers

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.paperloom.pdf.core.model.tool.PageNumberFormat
import com.paperloom.pdf.core.model.tool.PageNumberPosition
import com.paperloom.pdf.core.model.tool.PageNumbering
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.security.R

private const val GRID_COLUMNS = 3

/**
 * Shows the format choices, position map, start number and cover toggle for [state].
 *
 * @param state settings and PDF page count.
 * @param onEvent forwards user changes to the ViewModel.
 * @param modifier positions the controls.
 */
@Composable
internal fun PageNumbersControls(
    state: PageNumbersUiState,
    onEvent: (PageNumbersEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        FormatGrid(state.options.format, onEvent)
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            PositionGrid(state.options.position, onEvent)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                StartNumber(state.options, onEvent)
                AppSwitch(
                    checked = state.pages.size > 1 && state.options.skipCover,
                    onCheckedChange = { onEvent(PageNumbersEvent.SkipCover(it)) },
                    label = stringResource(R.string.page_numbers_skip),
                    modifier = Modifier.background(
                        PaperloomTheme.colors.surface,
                        RoundedCornerShape(PaperloomTheme.radii.md)
                    ),
                    enabled = state.pages.size > 1
                )
            }
        }
    }
}

@Composable
private fun FormatGrid(
    format: PageNumberFormat,
    onEvent: (PageNumbersEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        Text(stringResource(R.string.page_numbers_format), style = PaperloomTheme.typography.labelMedium)
        PageNumberFormat.entries.chunked(GRID_COLUMNS).forEach { formats ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs), modifier = Modifier.fillMaxWidth()) {
                formats.forEach { option ->
                    NumberChoice(
                        label = stringResource(option.labelRes()),
                        picked = option == format,
                        onClick = { onEvent(PageNumbersEvent.Format(option)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PositionGrid(
    position: PageNumberPosition,
    onEvent: (PageNumbersEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        Text(stringResource(R.string.page_numbers_position), style = PaperloomTheme.typography.labelMedium)
        Column(
            modifier = Modifier
                .background(PaperloomTheme.colors.surface, RoundedCornerShape(PaperloomTheme.radii.md))
                .padding(vertical = spacing.xxs),
            verticalArrangement = Arrangement.spacedBy(spacing.xl)
        ) {
            PageNumberPosition.entries.chunked(GRID_COLUMNS).forEach { row ->
                Row {
                    row.forEach { option ->
                        NumberChoice(
                            label = stringResource(option.labelRes()),
                            picked = option == position,
                            onClick = { onEvent(PageNumbersEvent.Position(option)) },
                            dot = true,
                            modifier = Modifier.size(spacing.minTouchTarget)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartNumber(
    options: ToolOptions.PageNumbers,
    onEvent: (PageNumbersEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        Text(stringResource(R.string.page_numbers_start), style = PaperloomTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperloomTheme.colors.surface, RoundedCornerShape(PaperloomTheme.radii.md)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberChoice(
                label = stringResource(R.string.page_numbers_decrease),
                visibleText = stringResource(R.string.page_numbers_minus),
                onClick = { onEvent(PageNumbersEvent.Step(increase = false)) },
                enabled = options.start > 1,
                modifier = Modifier.size(spacing.minTouchTarget)
            )
            Text(
                text = options.start.toString(),
                textAlign = TextAlign.Center,
                style = PaperloomTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            NumberChoice(
                label = stringResource(R.string.page_numbers_increase),
                visibleText = stringResource(R.string.page_numbers_plus),
                onClick = { onEvent(PageNumbersEvent.Step(increase = true)) },
                enabled = options.start < PageNumbering.MAX_START,
                modifier = Modifier.size(spacing.minTouchTarget)
            )
        }
    }
}

@Composable
private fun NumberChoice(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picked: Boolean? = null,
    dot: Boolean = false,
    visibleText: String = label,
    enabled: Boolean = true
) {
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val interaction = remember { MutableInteractionSource() }
    val isPicked = picked == true
    val content = if (isPicked) colors.onPrimary else colors.content
    val fill = if (isPicked) {
        Modifier.background(PaperloomTheme.gradients.pageNumbers.linear())
    } else {
        Modifier.background(colors.surface).border(PaperloomTheme.sizes.border, colors.outline, shape)
    }
    Box(
        modifier = modifier
            .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
            .pressScale(interaction)
            .clip(shape)
            .then(fill)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics {
                if (picked != null) selected = picked
                if (dot || visibleText != label) contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        if (dot) {
            Box(Modifier.size(PaperloomTheme.spacing.xs).background(content, CircleShape))
        } else {
            Text(
                visibleText,
                textAlign = TextAlign.Center,
                style = PaperloomTheme.typography.labelMedium,
                color = if (enabled) content else colors.contentMuted
            )
        }
    }
}

private fun PageNumberFormat.labelRes(): Int = when (this) {
    PageNumberFormat.Number -> R.string.page_numbers_format_number
    PageNumberFormat.Page -> R.string.page_numbers_format_page
    PageNumberFormat.OfTotal -> R.string.page_numbers_format_of_total
    PageNumberFormat.PageOfTotal -> R.string.page_numbers_format_page_of_total
    PageNumberFormat.Dashes -> R.string.page_numbers_format_dashes
    PageNumberFormat.Roman -> R.string.page_numbers_roman
}

private fun PageNumberPosition.labelRes(): Int = when (this) {
    PageNumberPosition.TopLeft -> R.string.page_numbers_top_left
    PageNumberPosition.TopCentre -> R.string.page_numbers_top_centre
    PageNumberPosition.TopRight -> R.string.page_numbers_top_right
    PageNumberPosition.BottomLeft -> R.string.page_numbers_bottom_left
    PageNumberPosition.BottomCentre -> R.string.page_numbers_bottom_centre
    PageNumberPosition.BottomRight -> R.string.page_numbers_bottom_right
}
