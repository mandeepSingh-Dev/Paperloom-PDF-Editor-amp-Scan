/**
 * Sort, selection, batch action and file details surfaces for Files (feature:files, P15.8).
 */
package com.paperloom.pdf.feature.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.SettingsRow
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.text.asString
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

/** Controls for a selection of [state] files. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibrarySelectionBar(state: LibraryState, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
    val count = state.selected.size
    val tool = ToolRegistry[ToolId.Merge]
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        if (state.busy) Text(stringResource(R.string.library_working))
        else {
            AppTextButton(
                stringResource(R.string.files_action_share), { onEvent(LibraryEvent.Share) }, enabled = count > 0
            )
            AppTextButton(
                stringResource(R.string.library_merge),
                { onEvent(LibraryEvent.Merge) },
                enabled = count in tool.minFiles..tool.maxFiles
            )
            AppTextButton(
                stringResource(R.string.library_move), { onEvent(LibraryEvent.Panel(BulkPanel.Move)) },
                enabled = count > 0
            )
            AppTextButton(
                stringResource(R.string.files_action_delete), { onEvent(LibraryEvent.Panel(BulkPanel.Delete)) },
                enabled = count > 0
            )
            AppTextButton(
                stringResource(R.string.library_more), { onEvent(LibraryEvent.Panel(BulkPanel.More)) },
                enabled = count > 0
            )
        }
    }
}

/** Shows the active Files dialog or sheet for [state]. */
@Composable
internal fun LibraryPanels(state: LibraryState, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
    val dismiss = { onEvent(LibraryEvent.Dismiss) }
    val draft = state.draft
    val info = state.info
    val panel = state.panel
    when {
        draft != null -> AppBottomSheet(dismiss, modifier, stringResource(R.string.library_sort_filter)) {
            SortControls(draft, onEvent, Modifier.verticalScroll(rememberScrollState()))
        }
        info != null -> AppBottomSheet(dismiss, modifier, stringResource(R.string.files_action_info)) {
            InfoRows(info, onEvent, Modifier.verticalScroll(rememberScrollState()))
        }
        panel != null -> BulkSheet(state, panel, onEvent, modifier)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SortControls(options: LibraryOptions, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        SettingsGroup(title = stringResource(R.string.library_sort_by)) {
            LibrarySort.entries.forEach { sort ->
                SettingsRow(
                    title = stringResource(sort.label()),
                    value = if (sort == options.sort) stringResource(R.string.library_current) else null,
                    onClick = { onEvent(LibraryEvent.Draft(options.copy(sort = sort))) }
                )
            }
        }
        val orderA = when (options.sort) {
            LibrarySort.Name -> R.string.library_a_to_z
            LibrarySort.Size, LibrarySort.Pages -> R.string.library_largest
            else -> R.string.library_newest
        }
        val orderB = when (options.sort) {
            LibrarySort.Name -> R.string.library_z_to_a
            LibrarySort.Size, LibrarySort.Pages -> R.string.library_smallest
            else -> R.string.library_oldest
        }
        SegmentedControl(listOf(stringResource(orderA), stringResource(orderB)), if (options.reversed) 1 else 0,
            { onEvent(LibraryEvent.Draft(options.copy(reversed = it == 1))) })
        AppSwitch(options.showProtected, { onEvent(LibraryEvent.Draft(options.copy(showProtected = it))) },
            stringResource(R.string.library_show_protected))
        AppSwitch(options.showHidden, { onEvent(LibraryEvent.Draft(options.copy(showHidden = it))) },
            stringResource(R.string.library_show_hidden))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppTextButton(stringResource(R.string.library_reset), { onEvent(LibraryEvent.Draft(LibraryOptions())) })
            PrimaryButton(stringResource(R.string.library_apply), { onEvent(LibraryEvent.ApplySort) })
        }
    }
}

private fun LibrarySort.label(): Int = when (this) {
    LibrarySort.LastOpened -> R.string.library_last_opened
    LibrarySort.Modified -> R.string.library_modified
    LibrarySort.Name -> R.string.library_name
    LibrarySort.Size -> R.string.library_size
    LibrarySort.Pages -> R.string.library_page_count
}

@Composable
private fun BulkSheet(state: LibraryState, panel: BulkPanel, onEvent: (FilesEvent) -> Unit, modifier: Modifier) {
    val count = state.selected.size
    val title = when (panel) {
        BulkPanel.Move -> pluralStringResource(R.plurals.library_move_title, count, count)
        BulkPanel.Delete -> pluralStringResource(R.plurals.library_delete_title, count, count)
        BulkPanel.More -> stringResource(R.string.library_more)
    }
    AppBottomSheet({ onEvent(LibraryEvent.Dismiss) }, modifier, title) {
        when (panel) {
            BulkPanel.Delete -> {
                Text(stringResource(R.string.library_delete_explanation))
                PrimaryButton(stringResource(R.string.files_action_delete), { onEvent(LibraryEvent.ConfirmDelete) })
            }
            BulkPanel.Move -> {
                val destination = state.destination
                Text(destination?.label ?: stringResource(R.string.library_choose_explanation))
                AppTextButton(stringResource(R.string.library_choose_folder), { onEvent(LibraryEvent.PickDestination) })
                PrimaryButton(stringResource(R.string.library_move_here), { onEvent(LibraryEvent.ConfirmMove) },
                    enabled = destination != null)
            }
            BulkPanel.More -> {
                AppTextButton(stringResource(R.string.library_add_favorites), { onEvent(LibraryEvent.AddFavorites) })
                AppTextButton(
                    stringResource(R.string.library_clear_selection),
                    { onEvent(LibraryEvent.LeaveSelection) }
                )
            }
        }
    }
}

@Composable
private fun InfoRows(info: LibraryInfo, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
    val file = info.entry
    val pdf = info.pdf
    val unknown = stringResource(R.string.library_unknown)
    val none = stringResource(R.string.library_no)
    val yes = stringResource(R.string.library_yes)
    val modified = file.lastModifiedMillis.takeIf { it > 0 }?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
    val size = file.sizeBytes.takeIf { it >= 0 }?.let { UiText.FileSize(it).asString() }
    val page = pdf?.firstPageSize
    val protection = if (info.locked) yes else pdf?.let { if (it.isEncrypted) yes else none } ?: unknown
    val dimension = page?.let {
        stringResource(R.string.library_dimensions, (it.widthPt * MM_PER_POINT).roundToInt(),
            (it.heightPt * MM_PER_POINT).roundToInt())
    }
    Column(modifier.padding(bottom = PaperloomTheme.spacing.md)) {
        Text(file.displayName, style = PaperloomTheme.typography.titleLarge)
        SettingsGroup {
            InfoValue(R.string.library_location, file.folder?.trim('/') ?: unknown)
            InfoValue(R.string.library_size, size ?: unknown)
            InfoValue(R.string.library_page_count, pdf?.pageCount?.toString() ?: unknown)
            InfoValue(R.string.library_page_size, dimension ?: unknown)
            InfoValue(R.string.library_modified, modified ?: unknown)
            InfoValue(R.string.library_pdf_version, pdf?.version?.toString() ?: unknown)
            InfoValue(R.string.library_password, protection)
            InfoValue(R.string.library_form, pdf?.let { if (it.hasForm) yes else none } ?: unknown)
        }
        AppTextButton(stringResource(R.string.library_edit_details), { onEvent(LibraryEvent.EditInfo) })
    }
}

@Composable
private fun InfoValue(label: Int, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(PaperloomTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        Text(stringResource(label), Modifier.weight(1f), color = PaperloomTheme.colors.contentMuted)
        Text(value, Modifier.weight(1f), color = PaperloomTheme.colors.content)
    }
}

@PreviewLightDark
@Composable
private fun LibrarySortPreview(modifier: Modifier = Modifier) {
    PaperloomTheme { SortControls(LibraryOptions(), {}, modifier) }
}

private const val MM_PER_POINT = 25.4f / 72f
