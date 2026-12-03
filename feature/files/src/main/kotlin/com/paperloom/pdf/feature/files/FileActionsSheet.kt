/**
 * The file actions sheet (`feature:files`, P5.2, canvas `Files` actions sheet).
 *
 * Opened from a file's ⋮ button. Header (thumbnail, name, details), the quick row (Share,
 * Favourite, Rename, Delete) and the tool rows, all kit components: `AppBottomSheet`,
 * `PdfThumbnail`, `SheetQuickActions`, `ActionListRow`. Stateless: every tap goes out as a
 * [FileAction]; the sheet closes when the ViewModel clears `FilesUiState.actions`.
 */
package com.paperloom.pdf.feature.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.ui.component.ActionListRow
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PdfThumbnail
import com.paperloom.pdf.core.ui.component.SheetQuickAction
import com.paperloom.pdf.core.ui.component.SheetQuickActions
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.Tone

/**
 * Bottom sheet with the actions for [item].
 *
 * @param item the file the sheet is for.
 * @param onAction called with the tapped action.
 * @param onDismissRequest swipe down, scrim tap or back.
 * @param modifier applied to the sheet.
 */
@Composable
fun FileActionsSheet(
    item: FileItem,
    onAction: (FileAction) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomSheet(onDismissRequest = onDismissRequest, modifier = modifier) {
        FileActionsSheetBody(item = item, onAction = onAction)
    }
}

/** Sheet content, separate so previews can render it without the sheet's window. */
@Composable
private fun ColumnScope.FileActionsSheetBody(item: FileItem, onAction: (FileAction) -> Unit) {
    val spacing = PaperloomTheme.spacing
    SheetHeader(item)
    Spacer(modifier = Modifier.height(spacing.md))
    SheetQuickActions(
        actions = FileAction.quick.map { action ->
            val favourite = action == FileAction.Favourite && item.isFavourite
            SheetQuickAction(
                label = stringResource(if (favourite) R.string.files_action_unfavourite else action.label),
                icon = painterResource(if (favourite) R.drawable.ic_star_filled else action.icon),
                tone = action.tone(),
                onClick = { onAction(action) }
            )
        }
    )
    Spacer(modifier = Modifier.height(spacing.xs))
    FileAction.rows.forEach { action ->
        ActionListRow(
            label = stringResource(action.label),
            icon = painterResource(action.icon),
            onClick = { onAction(action) },
            pro = action.pro
        )
    }
}

/** Thumbnail, name and "size · date" at the top of the sheet. */
@Composable
private fun SheetHeader(item: FileItem) {
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    Row(verticalAlignment = Alignment.CenterVertically) {
        PdfThumbnail(
            model = item.thumbnail,
            tintKey = item.name,
            modifier = Modifier.size(sizes.sheetThumbnailWidth, sizes.sheetThumbnailHeight)
        )
        Column(
            modifier = Modifier.padding(start = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs / 2)
        ) {
            Text(
                text = item.name,
                style = PaperloomTheme.typography.titleMedium,
                color = PaperloomTheme.colors.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.details.asString(),
                style = PaperloomTheme.typography.bodySmall,
                color = PaperloomTheme.colors.contentMuted
            )
        }
    }
}

/** Tile colours from the canvas: Share indigo, Favourite amber, Rename green, Delete rose. */
private fun FileAction.tone(): Tone = when (this) {
    FileAction.Favourite -> Tone.Amber
    FileAction.Rename -> Tone.Green
    FileAction.Delete -> Tone.Rose
    else -> Tone.Indigo
}

@PreviewLightDark
@Composable
private fun FileActionsSheetPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            Column(modifier = Modifier.padding(PaperloomTheme.spacing.screenHorizontal)) {
                FileActionsSheetBody(
                    item = FileItem(
                        ref = PdfDocumentRef("content://preview/1"),
                        name = "Invoice_March_2026.pdf",
                        details = UiText.Raw("2.4 MB · Today"),
                        thumbnail = PdfThumbnailRequest(PdfDocumentRef("content://preview/1")),
                        isFavourite = true
                    ),
                    onAction = {}
                )
            }
        }
    }
}
