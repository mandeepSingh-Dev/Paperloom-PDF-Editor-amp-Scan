/**
 * Canvas InsertPages sheet for selecting an insertion point and a page source.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Shows the Insert pages modal for [draft] with [pageCount] anchors.
 *
 * @param onEvent receives organizer events.
 */
@Composable
internal fun InsertPagesSheet(draft: InsertPagesDraft, pageCount: Int, onEvent: (OrganizeEvent) -> Unit) {
    AppBottomSheet(
        onDismissRequest = { onEvent(InsertPagesEvent.Close) },
        title = stringResource(R.string.insert_pages_title)
    ) {
        InsertPagesFields(draft, pageCount, onEvent)
    }
}

/** The scrollable controls and primary action shared with the design preview. */
@Composable
private fun InsertPagesFields(
    draft: InsertPagesDraft,
    pageCount: Int,
    onEvent: (InsertPagesEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        Text(stringResource(R.string.insert_where), style = PaperloomTheme.typography.labelLarge)
        val positions = InsertWhere.entries
        ChipRow(
            labels = listOf(
                stringResource(R.string.insert_before),
                stringResource(R.string.insert_after),
                stringResource(R.string.insert_end)
            ),
            selectedIndex = draft.where.ordinal,
            enabled = !draft.busy,
            onSelect = { onEvent(InsertPagesEvent.Place(positions[it])) }
        )
        if (draft.where != InsertWhere.End) PageStepper(draft, pageCount, onEvent)
        Text(stringResource(R.string.insert_what), style = PaperloomTheme.typography.labelLarge)
        InsertSources(draft) { onEvent(InsertPagesEvent.Source(it)) }
        draft.error?.let { Text(text = it.asString(), color = PaperloomTheme.colors.error) }
        PrimaryButton(
            text = stringResource(draft.source.action()),
            onClick = { onEvent(InsertPagesEvent.Submit) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !draft.busy,
            loading = draft.busy
        )
    }
}

/** The Canvas source tiles, arranged in two rows of two. */
@Composable
private fun InsertSources(draft: InsertPagesDraft, onSelect: (InsertSource) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        InsertSource.entries.chunked(SOURCE_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                row.forEach { source ->
                    SourceTile(source, draft.source == source, !draft.busy, Modifier.weight(1f)) {
                        onSelect(source)
                    }
                }
            }
        }
    }
}

/** A source tile with radio semantics and the theme's selected outline. */
@Composable
private fun SourceTile(
    source: InsertSource,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    val tint = if (selected) colors.primary else colors.contentMuted
    val (label, icon) = when (source) {
        InsertSource.Blank -> R.string.insert_blank to UiR.drawable.ic_description
        InsertSource.Pdf -> R.string.insert_pdf to UiR.drawable.ic_folder_open
        InsertSource.Images -> R.string.insert_images to UiR.drawable.ic_tool_image
        InsertSource.Scan -> R.string.insert_scan to UiR.drawable.ic_tool_scan
    }
    Column(
        modifier = modifier
            .heightIn(min = sizes.sheetActionTile)
            .pressScale(interaction)
            .clip(shape)
            .background(if (selected) colors.surfaceVariant else colors.surface)
            .border(
                if (selected) sizes.borderSelected else sizes.border,
                if (selected) colors.primary else colors.outlineSubtle,
                shape
            )
            .debouncedClickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .padding(spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xxs, Alignment.CenterVertically)
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(sizes.icon))
        Text(
            text = stringResource(label),
            color = tint,
            style = PaperloomTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
    }
}

/** Source tiles per row, as in the Canvas. */
private const val SOURCE_COLUMNS = 2

/** Moves the anchor between the first and last pages of the current order. */
@Composable
private fun PageStepper(draft: InsertPagesDraft, pageCount: Int, onEvent: (InsertPagesEvent) -> Unit) {
    val prev = stringResource(R.string.insert_prev_page)
    val next = stringResource(R.string.insert_next_page)
    Row(
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.insert_page), Modifier.weight(1f), style = PaperloomTheme.typography.labelLarge)
        SecondaryButton(
            text = stringResource(R.string.insert_decrease),
            modifier = Modifier.semantics { contentDescription = prev },
            onClick = { onEvent(InsertPagesEvent.Anchor(draft.page - 1)) },
            enabled = draft.page > 1 && !draft.busy
        )
        Text(stringResource(R.string.insert_page_number, draft.page))
        SecondaryButton(
            text = stringResource(R.string.insert_increase),
            modifier = Modifier.semantics { contentDescription = next },
            onClick = { onEvent(InsertPagesEvent.Anchor(draft.page + 1)) },
            enabled = draft.page < pageCount && !draft.busy
        )
    }
}

/** The action label for opening or inserting this source. */
private fun InsertSource.action(): Int = when (this) {
    InsertSource.Blank -> R.string.insert_blank_action
    InsertSource.Pdf -> R.string.insert_pdf_action
    InsertSource.Images -> R.string.insert_images_action
    InsertSource.Scan -> R.string.insert_scan
}

/** Insert page controls in both themes. */
@PreviewLightDark
@Composable
private fun InsertPagesPreview() {
    PaperloomTheme { InsertPagesFields(InsertPagesDraft(page = 4), 8, {}) }
}
