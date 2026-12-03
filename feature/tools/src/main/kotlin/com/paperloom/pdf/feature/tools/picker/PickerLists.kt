/**
 * The list area of the file picker (`feature:tools`, P7.3; canvas `FilePicker`): file rows, the
 * Browse folder list, and the loading / empty / error states. Stateless; everything comes from
 * `FilePickerUiState`.
 */
package com.paperloom.pdf.feature.tools.picker

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FolderRow
import com.paperloom.pdf.core.ui.component.PickerFileRow
import com.paperloom.pdf.core.ui.component.SectionHeader
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R

/**
 * Draws one [PickerBody].
 *
 * @param body which state to draw (crossfaded by the caller).
 * @param state rows, folders, error.
 * @param onEvent row, folder and button taps.
 * @param modifier fills the list area.
 */
@Composable
internal fun PickerBodyContent(
    body: PickerBody,
    state: FilePickerUiState,
    onEvent: (FilePickerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    when (body) {
        PickerBody.Loading -> Box(modifier) { SkeletonLoader() }

        PickerBody.Error -> Box(modifier.verticalScroll(rememberScrollState())) {
            state.error?.let { message ->
                ErrorView(message = message, onAction = { onEvent(FilePickerEvent.ErrorAction(it)) })
            }
        }

        PickerBody.Empty -> Box(modifier.verticalScroll(rememberScrollState())) { PickerEmpty(state, onEvent) }

        PickerBody.Files, PickerBody.Folders -> LazyColumn(modifier = modifier) {
            if (body == PickerBody.Folders) folderList(state, onEvent) else fileList(state, onEvent)
        }
    }
}

/** Rows of the current tab; inside an open Browse folder, an "All folders" link first. */
private fun LazyListScope.fileList(state: FilePickerUiState, onEvent: (FilePickerEvent) -> Unit) {
    state.openFolder?.let { folder ->
        item(key = "folder-back") {
            AppTextButton(
                text = stringResource(R.string.picker_all_folders),
                onClick = { onEvent(FilePickerEvent.FolderClosed) },
                modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.xs)
            )
        }
        item(key = "folder-title") { PickerHeader(folder.name) }
    }
    fileRows(rows = state.rows, state = state, onEvent = onEvent, keyPrefix = "row")
}

/** Browse tab: system picker row, files picked from it, then the phone's folders. */
private fun LazyListScope.folderList(state: FilePickerUiState, onEvent: (FilePickerEvent) -> Unit) {
    item(key = "storage") {
        FolderRow(
            name = stringResource(R.string.picker_storage),
            details = stringResource(R.string.picker_storage_details),
            onClick = { onEvent(FilePickerEvent.BrowseStorage) }
        )
    }
    if (state.pickedRows.isNotEmpty()) {
        item(key = "picked-header") { PickerHeader(stringResource(R.string.picker_picked_header)) }
        fileRows(rows = state.pickedRows, state = state, onEvent = onEvent, keyPrefix = "picked")
    }
    if (state.folders.isNotEmpty()) {
        item(key = "folders-header") { PickerHeader(stringResource(R.string.picker_folders_header)) }
        items(state.folders, key = { "folder-${it.path}" }) { folder ->
            FolderRow(
                name = folder.name,
                details = pluralStringResource(R.plurals.picker_folder_count, folder.count, folder.count),
                onClick = { onEvent(FilePickerEvent.FolderOpened(folder)) }
            )
        }
    }
}

/** File rows with dividers; badges and disabled reasons are already in each [PickerRow]. */
private fun LazyListScope.fileRows(
    rows: List<PickerRow>,
    state: FilePickerUiState,
    onEvent: (FilePickerEvent) -> Unit,
    keyPrefix: String
) {
    items(rows, key = { "$keyPrefix-${it.ref.uri}" }) { row ->
        val multi = state.tool.isMultiSelect
        PickerFileRow(
            name = row.name,
            details = row.details.asString(),
            onClick = { onEvent(FilePickerEvent.RowTapped(row.ref)) },
            thumbnail = row.thumbnail,
            showOrderBadge = multi,
            order = row.order,
            disabledReason = row.rejection?.let { stringResource(it.labelRes) },
            badgeGradient = state.tool.group.gradient,
            stateLabel = if (multi) orderLabel(row.order) else null
        )
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.screenHorizontal),
            color = PaperloomTheme.colors.divider
        )
    }
}

/** Section title inside the list, with screen-edge padding. */
@Composable
private fun PickerHeader(title: String) {
    val spacing = PaperloomTheme.spacing
    SectionHeader(
        title = title,
        modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs)
    )
}

/** TalkBack state of a multi-select row. */
@Composable
private fun orderLabel(order: Int?): String =
    order?.let { stringResource(R.string.picker_cd_order, it) } ?: stringResource(R.string.picker_cd_not_selected)

/** Empty Recent tab → "See all PDFs"; empty listing or folder → "Browse". */
@Composable
private fun PickerEmpty(state: FilePickerUiState, onEvent: (FilePickerEvent) -> Unit) {
    val recent = state.tab == PickerTab.Recent
    EmptyView(
        title = stringResource(if (recent) R.string.picker_empty_recent_title else R.string.picker_empty_all_title),
        body = stringResource(if (recent) R.string.picker_empty_recent_body else R.string.picker_empty_all_body),
        actionText = stringResource(
            if (recent) R.string.picker_empty_recent_action else R.string.picker_empty_all_action
        ),
        onAction = {
            onEvent(FilePickerEvent.TabSelected(if (recent) PickerTab.AllPdfs else PickerTab.Browse))
        },
        modifier = Modifier.fillMaxWidth()
    )
}
