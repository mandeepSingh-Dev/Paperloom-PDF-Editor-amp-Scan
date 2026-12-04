/**
 * The range rows of Split's "By ranges" mode (`feature:tools-pages`, P8.3, canvas `Split`).
 *
 * [SplitRangeList]: one "● File 2   Pages [4] to [8]   ✕" row per part, in the part's colour from
 * the preview strip, plus "+ Add range". The page numbers are shown, not typed: cuts are made in
 * the strip, "+ Add range" halves the longest part and ✕ joins a part to its neighbour.
 */
package com.paperloom.pdf.feature.tools.pages.split

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * "By ranges": one row per part and "+ Add range".
 *
 * @param state the parts and whether rows can be added / removed.
 * @param onEvent [SplitEvent.RemoveRange], [SplitEvent.AddRange].
 */
@Composable
internal fun SplitRangeList(state: SplitUiState, onEvent: (SplitEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val tints = PaperloomTheme.colors.pageTints
    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        state.rangeRows.forEach { row ->
            SplitRangeRowView(
                row = row,
                tint = tints[row.index % tints.size],
                canRemove = state.canRemoveRange,
                onRemove = { onEvent(SplitEvent.RemoveRange(row.index)) }
            )
        }
        SecondaryButton(
            text = stringResource(R.string.split_add_range),
            onClick = { onEvent(SplitEvent.AddRange) },
            enabled = state.canAddRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** "● File 2   Pages [4] to [8]   ✕". */
@Composable
private fun SplitRangeRowView(row: SplitRangeRow, tint: Color, canRemove: Boolean, onRemove: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val name = row.name.asString()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = sizes.actionRowHeight)
            .background(colors.surface, shape)
            .border(sizes.border, colors.outlineSubtle, shape)
            .padding(start = spacing.sm, end = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Box(
            Modifier
                .size(sizes.splitRangeDot)
                .background(tint, RoundedCornerShape(PaperloomTheme.radii.sm / 2))
        )
        Text(
            text = name,
            style = PaperloomTheme.typography.labelLarge,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.weight(1f))
        RangeWord(stringResource(R.string.split_range_pages))
        PageBox(row.from)
        RangeWord(stringResource(R.string.split_range_to))
        PageBox(row.to)
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.split_cd_remove_range, name),
            onClick = onRemove,
            enabled = canRemove,
            tint = colors.contentSubtle
        )
    }
}

/** "Pages" / "to" in a range row. */
@Composable
private fun RangeWord(text: String) {
    Text(text = text, style = PaperloomTheme.typography.bodySmall, color = PaperloomTheme.colors.contentMuted)
}

/** A page number in its grey box. */
@Composable
private fun PageBox(page: Int) {
    val sizes = PaperloomTheme.sizes
    Box(
        modifier = Modifier
            .widthIn(min = sizes.splitRangeBoxWidth)
            .height(sizes.splitRangeBoxHeight)
            .background(PaperloomTheme.colors.surfaceVariant, RoundedCornerShape(PaperloomTheme.radii.sm))
            .padding(horizontal = PaperloomTheme.spacing.xxs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = page.toString(),
            style = PaperloomTheme.typography.labelLarge,
            color = PaperloomTheme.colors.content
        )
    }
}
