/**
 * Pieces of the Page organizer screen (`feature:tools-pages`, P8.2, canvas `Organize`).
 *
 * - [OrganizeTopBar]: back arrow, "Organize pages" with "Report.pdf · 24 pages" under it, Undo,
 *   Redo and the gradient Save pill.
 * - [SelectionBar]: the white card with the count circle, "selected" and the All · Odd · Even ·
 *   Clear chips.
 * - [ActionDock]: the dark floating dock (Rotate · Duplicate · Extract · Delete · More).
 * - [MoreSheet]: kit `AppBottomSheet` with Rotate left, Turn upside down, Reverse page order.
 *
 * Only this screen uses them, so they stay here (ADR-009: shared pieces move to `core:ui` once a
 * second screen needs them). The canvas draws the organizer without the big tool header of
 * `ToolScaffold` (compact title row, Save at the top, no bottom CTA), so it has its own layout.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.ui.component.ActionListRow
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.extract.QuickSelection
import com.paperloom.pdf.core.ui.R as UiR

/**
 * The title row.
 *
 * @param subtitle "Report.pdf · 24 pages", or null while loading.
 * @param canUndo enables Undo.
 * @param canRedo enables Redo.
 * @param canSave enables the Save pill.
 * @param saving shows the pill as busy (the file is being checked).
 * @param gradient the tool group's gradient (Save fill).
 * @param onEvent back, undo, redo, save.
 * @param modifier position; the caller adds status-bar insets.
 */
@Composable
internal fun OrganizeTopBar(
    subtitle: String?,
    canUndo: Boolean,
    canRedo: Boolean,
    canSave: Boolean,
    saving: Boolean,
    gradient: GradientPair,
    onEvent: (OrganizeEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = spacing.xs, end = spacing.sm, top = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs / 2)
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_arrow_back),
            contentDescription = stringResource(UiR.string.cd_navigate_back),
            onClick = { onEvent(OrganizeEvent.Back) }
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.organize_title),
                // Canvas: 18 sp display font, semibold; the kit's section title style is the closest token.
                style = PaperloomTheme.textStyles.sectionTitle,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = PaperloomTheme.typography.labelSmall,
                    color = colors.contentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AppIconButton(
            icon = painterResource(R.drawable.ic_undo),
            contentDescription = stringResource(R.string.organize_undo),
            onClick = { onEvent(OrganizeEvent.Undo) },
            enabled = canUndo
        )
        AppIconButton(
            icon = painterResource(R.drawable.ic_redo),
            contentDescription = stringResource(R.string.organize_redo),
            onClick = { onEvent(OrganizeEvent.Redo) },
            enabled = canRedo
        )
        SavePill(enabled = canSave && !saving, gradient = gradient, onClick = { onEvent(OrganizeEvent.Save) })
    }
}

/** The small gradient "Save" pill (muted while there is nothing to save). */
@Composable
private fun SavePill(enabled: Boolean, gradient: GradientPair, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = PaperloomTheme.radii.pill
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .height(sizes.organizeSaveHeight)
            .background(if (enabled) gradient.horizontal() else SolidColor(colors.surfaceVariant), shape)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .padding(horizontal = sizes.organizeSavePadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.organize_save),
            style = PaperloomTheme.typography.labelLarge,
            color = if (enabled) colors.onGradient else colors.contentMuted
        )
    }
}

/**
 * The selection card: count circle, "selected" and the quick chips.
 *
 * @param count selected pages.
 * @param active the chip whose selection matches exactly, or null.
 * @param onQuick a chip was tapped.
 * @param modifier position.
 */
@Composable
internal fun SelectionBar(
    count: Int,
    active: QuickSelection?,
    onQuick: (QuickSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val countDescription = pluralStringResource(R.plurals.organize_selected_cd, count, count)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = sizes.organizeSelectionBarHeight)
            .background(colors.surface, shape)
            .border(sizes.border, colors.outlineSubtle, shape)
            .padding(start = spacing.sm + spacing.xxs / 2, end = spacing.xxs + spacing.xxs / 2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs + spacing.xxs / 2)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { contentDescription = countDescription },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(sizes.checkbox)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = count.toString(), style = PaperloomTheme.typography.labelSmall, color = colors.onPrimary)
            }
            Text(
                text = stringResource(R.string.organize_selected),
                style = PaperloomTheme.typography.titleSmall,
                color = colors.content,
                maxLines = 1
            )
        }
        QuickSelection.entries.forEach { quick ->
            QuickChip(quick = quick, active = quick == active, onClick = { onQuick(quick) })
        }
    }
}

/** One chip of the selection bar; Clear is a text button in the brand colour (canvas). */
@Composable
private fun QuickChip(quick: QuickSelection, active: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val interaction = remember { MutableInteractionSource() }
    val isClear = quick == QuickSelection.Clear
    val background = when {
        isClear -> Color.Transparent
        active -> colors.primary
        else -> colors.surfaceVariant
    }
    val content = when {
        isClear -> colors.primary
        active -> colors.onPrimary
        else -> colors.content
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .height(PaperloomTheme.sizes.organizeChipHeight)
            .background(background, shape)
            .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = spacing.sm - spacing.xxs / 2),
        contentAlignment = Alignment.Center
    ) {
        Text(text = stringResource(quick.label), style = PaperloomTheme.typography.labelMedium, color = content)
    }
}

/** The chip labels (shared with Extract's chips). */
private val QuickSelection.label: Int
    get() = when (this) {
        QuickSelection.All -> R.string.extract_quick_all
        QuickSelection.Odd -> R.string.extract_quick_odd
        QuickSelection.Even -> R.string.extract_quick_even
        QuickSelection.Clear -> R.string.extract_quick_clear
    }

/**
 * The dark floating dock.
 *
 * @param enabled false dims the four page actions (nothing selected); More always works.
 * @param onEvent an action, or opening the More sheet.
 * @param modifier position (bottom of the screen, above the navigation bar).
 */
@Composable
internal fun ActionDock(enabled: Boolean, onEvent: (OrganizeEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.hero)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PaperloomTheme.sizes.organizeDockHeight)
            .shadow(PaperloomTheme.elevation.modal, shape)
            .background(colors.inverseSurface.copy(alpha = DOCK_ALPHA), shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tint = colors.onInverseSurface
        DockButton(
            label = stringResource(R.string.organize_action_rotate),
            icon = painterResource(UiR.drawable.ic_tool_rotate),
            tint = tint,
            enabled = enabled,
            onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.RotateRight)) }
        )
        DockButton(
            label = stringResource(R.string.organize_action_duplicate),
            icon = painterResource(R.drawable.ic_duplicate),
            tint = tint,
            enabled = enabled,
            onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.Duplicate)) }
        )
        DockButton(
            label = stringResource(R.string.organize_action_extract),
            icon = painterResource(UiR.drawable.ic_tool_extract),
            tint = tint,
            enabled = enabled,
            onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.Extract)) }
        )
        DockButton(
            label = stringResource(R.string.organize_action_delete),
            icon = painterResource(R.drawable.ic_delete),
            // Canvas: the destructive action in a soft red on the dark dock.
            tint = colors.error,
            enabled = enabled,
            onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.Delete)) }
        )
        DockButton(
            label = stringResource(R.string.organize_action_more),
            icon = painterResource(R.drawable.ic_more_horiz),
            tint = tint,
            enabled = true,
            onClick = { onEvent(OrganizeEvent.ShowMore(true)) }
        )
    }
}

/** Dock background opacity (canvas: 92 %, over the grid). */
private const val DOCK_ALPHA = 0.92f

/** Disabled dock actions (canvas has no state; dimmed like the kit's disabled buttons). */
private const val DISABLED_ALPHA = 0.4f

/** One dock action: icon over a small label; a fifth of the dock wide, full height (≥ 48 dp). */
@Composable
private fun RowScope.DockButton(
    label: String,
    icon: Painter,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .pressScale(interaction)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            PaperloomTheme.spacing.xxs + PaperloomTheme.spacing.xxs / 2,
            Alignment.CenterVertically
        )
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(PaperloomTheme.sizes.organizeDockIcon)
        )
        Text(text = label, style = PaperloomTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

/**
 * The "More" sheet.
 *
 * @param hasSelection enables the rotate rows (Reverse works on all pages).
 * @param onEvent an action, or closing the sheet.
 */
@Composable
internal fun MoreSheet(hasSelection: Boolean, onEvent: (OrganizeEvent) -> Unit) {
    AppBottomSheet(
        onDismissRequest = { onEvent(OrganizeEvent.ShowMore(false)) },
        title = stringResource(R.string.organize_more_title)
    ) {
        if (hasSelection) {
            ActionListRow(
                label = stringResource(R.string.organize_rotate_left),
                icon = painterResource(R.drawable.ic_rotate_left),
                onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.RotateLeft)) },
                showChevron = false
            )
            ActionListRow(
                label = stringResource(R.string.organize_rotate_180),
                icon = painterResource(R.drawable.ic_rotate_180),
                onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.Rotate180)) },
                showChevron = false
            )
        }
        ActionListRow(
            label = stringResource(R.string.insert_pages_title),
            icon = painterResource(UiR.drawable.ic_add),
            onClick = { onEvent(InsertPagesEvent.Open) },
            showChevron = false
        )
        ActionListRow(
            label = stringResource(R.string.organize_reverse),
            icon = painterResource(R.drawable.ic_reverse),
            onClick = { onEvent(OrganizeEvent.Act(OrganizeAction.Reverse)) },
            showChevron = false
        )
    }
}
