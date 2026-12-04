/**
 * Pieces of the Split screen (`feature:tools-pages`, P8.3, canvas `Split`).
 *
 * - [SplitModeGrid] / [SplitModeTile]: the 2 × 2 mode tiles; the selected one is filled with the
 *   tool group's gradient.
 * - [SplitPreviewStrip]: every page small, framed in its part's colour, with a gradient cut mark
 *   between parts. In "By ranges" each gap is a button that adds or removes a cut.
 * - [SplitHelperCard]: the one-line explanation for the other modes.
 * - The range rows of "By ranges" are in `SplitRangeList.kt`.
 *
 * Only used by this screen, so they stay here (ADR-009: shared pieces move to `core:ui` once a
 * second screen needs them).
 */
package com.paperloom.pdf.feature.tools.pages.split

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.paperloom.pdf.core.ui.component.PdfThumbnail
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/** Bitmap width of a strip page: small, but sharp at 34 dp on an xxhdpi phone. */
private const val STRIP_PAGE_WIDTH_PX = 120

/**
 * The four mode tiles, two per row.
 *
 * @param state the selected mode and the values shown in the tiles ("Every 4 pages", "Max 2 MB").
 * @param onEvent [SplitEvent.Choose].
 */
@Composable
internal fun SplitModeGrid(state: SplitUiState, onEvent: (SplitEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val gradient = state.tool.group.gradient
    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        SplitChoice.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                row.forEach { choice ->
                    SplitModeTile(
                        choice = choice,
                        state = state,
                        isSelected = state.choice == choice,
                        gradient = gradient,
                        onClick = { onEvent(SplitEvent.Choose(choice)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** One mode tile: icon, title and a short line; gradient-filled when selected. */
@Composable
private fun SplitModeTile(
    choice: SplitChoice,
    state: SplitUiState,
    isSelected: Boolean,
    gradient: GradientPair,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    val content = if (isSelected) colors.onGradient else colors.content
    val (title, subtitle) = tileTexts(choice, state)
    val surface = if (isSelected) {
        Modifier.background(gradient.linear(), shape)
    } else {
        Modifier
            .background(colors.surface, shape)
            .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
    }
    Row(
        modifier = modifier
            .heightIn(min = PaperloomTheme.sizes.splitModeTileHeight)
            .pressScale(interaction)
            .then(surface)
            .debouncedClickable(role = Role.RadioButton, interactionSource = interaction, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Icon(
            painter = painterResource(choice.iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
        )
        Column {
            Text(text = title, style = PaperloomTheme.typography.labelLarge, color = content)
            Text(
                text = subtitle,
                style = PaperloomTheme.typography.labelSmall,
                color = if (isSelected) colors.onGradient else colors.contentMuted
            )
        }
    }
}

/** Title and short line of a tile; "Every N pages" and "Max 2 MB each" show the current values. */
@Composable
private fun tileTexts(choice: SplitChoice, state: SplitUiState): Pair<String, String> = when (choice) {
    SplitChoice.Ranges -> stringResource(R.string.split_mode_ranges) to stringResource(R.string.split_mode_ranges_sub)
    SplitChoice.EveryN -> {
        val n = state.effectiveEveryN
        pluralStringResource(R.plurals.split_mode_every, n, n) to stringResource(R.string.split_mode_every_sub)
    }
    SplitChoice.Single -> stringResource(R.string.split_mode_single) to stringResource(R.string.split_mode_single_sub)
    SplitChoice.BySize -> {
        val limit = state.sizeLabel.asString()
        stringResource(R.string.split_mode_size) to stringResource(R.string.split_mode_size_sub, limit)
    }
}

/** Icon of each mode (canvas strokes). */
private val SplitChoice.iconRes: Int
    get() = when (this) {
        SplitChoice.Ranges -> R.drawable.ic_split_ranges
        SplitChoice.EveryN -> R.drawable.ic_split_every
        SplitChoice.Single -> R.drawable.ic_split_single
        SplitChoice.BySize -> R.drawable.ic_split_size
    }

/**
 * "Preview" with every page and the cuts between parts.
 *
 * @param state the parts and cut marks; in "By ranges" the gaps are buttons that add or remove a cut.
 * @param file the input (page images).
 * @param onEvent [SplitEvent.ToggleCut] with the page before the tapped gap.
 */
@Composable
internal fun SplitPreviewStrip(state: SplitUiState, file: PagesToolFile, onEvent: (SplitEvent) -> Unit) {
    // Derived lists are read once per composition, not once per page.
    val parts = state.parts
    val cutMarks = state.cutMarks
    val editable = state.choice == SplitChoice.Ranges
    val tints = PaperloomTheme.colors.pageTints
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.split_preview),
                style = PaperloomTheme.typography.titleSmall,
                color = colors.content,
                modifier = Modifier.weight(1f)
            )
            if (editable) {
                Text(
                    text = stringResource(R.string.split_preview_hint),
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.contentMuted
                )
            }
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, shape)
                .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape),
            contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm),
            verticalAlignment = Alignment.Bottom
        ) {
            items(items = List(file.pageCount) { it + 1 }, key = { it }) { page ->
                Row(verticalAlignment = Alignment.Bottom) {
                    StripPage(file = file, page = page, tint = partTint(parts, page, tints))
                    if (page < file.pageCount) {
                        StripGap(
                            afterPage = page,
                            cut = page in cutMarks,
                            editable = editable,
                            onClick = { onEvent(SplitEvent.ToggleCut(page)) }
                        )
                    }
                }
            }
        }
    }
}

/** The pastel of the part [page] belongs to (parts cycle through [tints]). */
private fun partTint(parts: List<IntRange>, page: Int, tints: List<Color>): Color {
    // Parts are in page order, so a binary search finds the page's part in O(log n).
    val index = parts.binarySearch { range ->
        when {
            range.last < page -> -1
            range.first > page -> 1
            else -> 0
        }
    }.coerceAtLeast(0)
    return tints[index % tints.size]
}

/** One small page framed in its part's colour, with its number under it. */
@Composable
private fun StripPage(file: PagesToolFile, page: Int, tint: Color) {
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm / 2)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        PdfThumbnail(
            model = file.page(page - 1, STRIP_PAGE_WIDTH_PX),
            tintKey = page,
            showPdfTag = false,
            modifier = Modifier
                .size(sizes.splitStripPageWidth, sizes.splitStripPageHeight)
                .border(sizes.borderSelected, tint, shape)
        )
        Text(
            text = page.toString(),
            style = PaperloomTheme.typography.labelSmall,
            color = PaperloomTheme.colors.contentMuted
        )
    }
}

/**
 * The space after [afterPage]: a gradient cut mark when a part ends there. In "By ranges" it is
 * a 48 dp tall button (narrower than 48 dp so a dozen pages still fit; TalkBack names the page).
 */
@Composable
private fun StripGap(afterPage: Int, cut: Boolean, editable: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val label = stringResource(if (cut) R.string.split_cd_remove_cut else R.string.split_cd_add_cut, afterPage)
    val clickable = if (editable) {
        Modifier.debouncedClickable(onClickLabel = label, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .width(if (editable) spacing.lg else spacing.xs)
            .height(spacing.minTouchTarget)
            .then(clickable),
        contentAlignment = Alignment.Center
    ) {
        when {
            cut -> Box(
                Modifier
                    .size(sizes.splitCutMarkWidth, sizes.splitCutMarkHeight)
                    .background(PaperloomTheme.gradients.brand.vertical(), RoundedCornerShape(sizes.splitCutMarkWidth))
            )
            // A faint line shows where a cut could go.
            editable -> Box(
                Modifier
                    .size(sizes.border, sizes.splitCutMarkHeight / 2)
                    .background(colors.outline)
            )
        }
    }
}

/**
 * The helper card ("12 pages → 3 files of 4 pages each.").
 *
 * @param text the line.
 */
@Composable
internal fun SplitHelperCard(text: String) {
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    Text(
        text = text,
        style = PaperloomTheme.typography.bodyMedium,
        color = colors.content,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
            .padding(PaperloomTheme.spacing.md)
    )
}
