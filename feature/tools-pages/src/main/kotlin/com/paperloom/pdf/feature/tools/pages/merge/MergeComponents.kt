/**
 * Pieces of the Merge screen (`feature:tools-pages`, P8.1, canvas `Merge`).
 *
 * - [MergeFileCard]: one file: drag handle, thumbnail with its number badge (group gradient),
 *   name, "24 pages" (or the file's error), the range chip ("All pages" / "Pages 1–3") and ✕.
 *   Tapping it opens the page picker; TalkBack gets "File 2 of 3" and Move up / Move down.
 * - [MergeOptionsCard]: the three switches in a kit `SettingsGroup`.
 * - [AddFilesButton]: the "+ Add files" pill in the header.
 * - [PageRangeSheet]: kit `AppBottomSheet` with `PageRangeField`, "Use all pages" and Done.
 *
 * Only used by this screen, so they stay here (ADR-009: shared pieces move to `core:ui` once a
 * second screen needs them).
 */
package com.paperloom.pdf.feature.tools.pages.merge

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.PageRangeField
import com.paperloom.pdf.core.ui.component.PdfThumbnail
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.CategoryTint
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * One file card.
 *
 * @param item the file.
 * @param position 1-based place in the merge order (the badge number).
 * @param count number of files (for "File 2 of 3" and the move actions).
 * @param lifted true while being dragged: raised shadow.
 * @param gradient the tool group's gradient, for the number badge.
 * @param tint the tool group's pale tint, for the range chip.
 * @param handleModifier the drag gesture for the handle (`reorderHandle`).
 * @param onEvent pick pages, remove, move.
 * @param modifier position and drag offset (`reorderItem`).
 */
@Composable
internal fun MergeFileCard(
    item: MergeItem,
    position: Int,
    count: Int,
    lifted: Boolean,
    gradient: GradientPair,
    tint: CategoryTint,
    handleModifier: Modifier,
    onEvent: (MergeEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    val interaction = remember { MutableInteractionSource() }
    val name = item.name.orEmpty()
    val positionText = stringResource(R.string.merge_position, position, count)
    val moveUp = stringResource(R.string.merge_move_up)
    val moveDown = stringResource(R.string.merge_move_down)
    val index = position - 1
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (lifted) PaperloomTheme.elevation.floating else PaperloomTheme.elevation.none, shape)
            .background(colors.surface, shape)
            .border(sizes.border, colors.outlineSubtle, shape)
            .clip(shape)
            .pressScale(interaction)
            .debouncedClickable(
                enabled = item.canPickPages,
                onClickLabel = stringResource(R.string.merge_pick_pages),
                role = Role.Button,
                interactionSource = interaction
            ) { onEvent(MergeEvent.PickPages(item.key)) }
            .semantics {
                stateDescription = positionText
                customActions = listOfNotNull(
                    CustomAccessibilityAction(moveUp) {
                        onEvent(MergeEvent.Move(index, index - 1))
                        true
                    }.takeIf { index > 0 },
                    CustomAccessibilityAction(moveDown) {
                        onEvent(MergeEvent.Move(index, index + 1))
                        true
                    }.takeIf { index < count - 1 }
                )
            }
            .heightIn(min = sizes.mergeRowHeight)
            .padding(end = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Box(modifier = handleModifier.size(spacing.minTouchTarget), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle),
                contentDescription = stringResource(R.string.merge_drag_handle),
                tint = colors.contentSubtle,
                modifier = Modifier.size(sizes.iconSm)
            )
        }
        Box {
            PdfThumbnail(
                model = item.thumbnail,
                tintKey = item.key,
                showPdfTag = false,
                modifier = Modifier.size(sizes.sheetThumbnailWidth, sizes.sheetThumbnailHeight)
            )
            OrderBadge(
                number = position,
                gradient = gradient,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = -spacing.xs, y = -spacing.xs)
            )
        }
        CardTexts(item = item, name = name, tint = tint, modifier = Modifier.weight(1f))
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.merge_remove_file, name),
            onClick = { onEvent(MergeEvent.Remove(item.key)) },
            tint = colors.contentSubtle
        )
    }
}

/** Name over "24 pages" (or the error) and the range chip. */
@Composable
private fun CardTexts(item: MergeItem, name: String, tint: CategoryTint, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
        Text(
            text = name,
            style = PaperloomTheme.typography.titleSmall,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            val details = item.details.asString()
            if (details.isNotEmpty()) {
                Text(
                    text = details,
                    style = PaperloomTheme.typography.bodySmall,
                    color = if (item.error != null) colors.error else colors.contentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (item.canPickPages) {
                Text(
                    text = item.rangeLabel.asString(),
                    style = PaperloomTheme.typography.labelSmall,
                    color = tint.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .background(tint.container.start, RoundedCornerShape(PaperloomTheme.radii.sm))
                        .padding(horizontal = spacing.xs, vertical = spacing.xxs / 2)
                )
            }
        }
    }
}

/** Gradient circle with the file's number and a surface-coloured ring (canvas: 22 dp, 2 dp ring). */
@Composable
private fun OrderBadge(number: Int, gradient: GradientPair, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(PaperloomTheme.sizes.mergeOrderBadge)
            .background(gradient.linear(), CircleShape)
            .border(PaperloomTheme.sizes.borderSelected, PaperloomTheme.colors.surface, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = PaperloomTheme.typography.labelSmall,
            color = PaperloomTheme.colors.onGradient
        )
    }
}

/**
 * The three Merge switches.
 *
 * @param state current switch values.
 * @param onEvent the toggles.
 * @param modifier position; fills the width.
 */
@Composable
internal fun MergeOptionsCard(state: MergeUiState, onEvent: (MergeEvent) -> Unit, modifier: Modifier = Modifier) {
    // The switch rows pad themselves, so the card adds no inset of its own.
    SettingsGroup(modifier = modifier, contentPadding = 0.dp) {
        AppSwitch(
            checked = state.bookmarkEachFile,
            onCheckedChange = { onEvent(MergeEvent.SetBookmarks(it)) },
            label = stringResource(R.string.merge_option_bookmarks)
        )
        AppSwitch(
            checked = state.blankPageBetween,
            onCheckedChange = { onEvent(MergeEvent.SetBlankPage(it)) },
            label = stringResource(R.string.merge_option_blank_page)
        )
        AppSwitch(
            checked = state.makeA4,
            onCheckedChange = { onEvent(MergeEvent.SetA4(it)) },
            label = stringResource(R.string.merge_option_a4)
        )
    }
}

/**
 * The "+ Add files" pill in the header.
 *
 * @param enabled false at the tool's file limit (greyed, not clickable).
 * @param onClick opens the picker.
 * @param modifier position.
 */
@Composable
internal fun AddFilesButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = PaperloomTheme.radii.pill
    val interaction = remember { MutableInteractionSource() }
    val content = if (enabled) colors.content else colors.contentMuted
    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .clip(shape)
            .pressScale(interaction)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .padding(vertical = spacing.xxs)
            .background(colors.surface, shape)
            .border(PaperloomTheme.sizes.border, colors.outline, shape)
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs - spacing.xxs / 2)
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_add),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
        )
        Text(
            text = stringResource(R.string.merge_add_files),
            style = PaperloomTheme.typography.labelLarge,
            color = content
        )
    }
}

/**
 * Page picker for one file.
 *
 * @param editor the sheet's state.
 * @param onEvent typing, "Use all pages", Done, dismiss.
 */
@Composable
internal fun PageRangeSheet(editor: PageRangeEditor, onEvent: (MergeEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    AppBottomSheet(
        onDismissRequest = { onEvent(MergeEvent.DismissPages) },
        title = stringResource(R.string.merge_pages_sheet_title, editor.name)
    ) {
        PageRangeField(
            value = editor.text,
            onValueChange = { onEvent(MergeEvent.PagesChanged(it)) },
            pageCount = editor.pageCount,
            error = editor.error,
            shakeTrigger = editor.shakeTrigger,
            onImeAction = { onEvent(MergeEvent.ConfirmPages) }
        )
        AppTextButton(
            text = stringResource(R.string.merge_pages_use_all),
            onClick = { onEvent(MergeEvent.UseAllPages) },
            modifier = Modifier.padding(vertical = spacing.xxs)
        )
        PrimaryButton(
            text = stringResource(R.string.merge_pages_done),
            onClick = { onEvent(MergeEvent.ConfirmPages) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
