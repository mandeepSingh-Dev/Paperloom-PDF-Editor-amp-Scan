/**
 * Light/dark previews of the file picker (`feature:tools`, P7.3): multi select with order badges,
 * Unlock's disabled rows, the Browse folder list, loading, empty and error. Sample data only.
 */
package com.paperloom.pdf.feature.tools.picker

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.FileRejection
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** A sample row for previews. */
private fun sampleRow(index: Int, order: Int? = null, rejection: FileRejection? = null): PickerRow {
    val ref = PdfDocumentRef("content://preview/$index")
    return PickerRow(
        ref = ref,
        name = "Document_$index.pdf",
        details = UiText.Raw("1.$index MB · Today"),
        thumbnail = PdfThumbnailRequest(ref),
        order = order,
        selected = order != null,
        rejection = rejection
    )
}

/** Wraps the picker layout in the theme. */
@Composable
private fun PickerPreview(state: FilePickerUiState) {
    PaperloomTheme {
        FilePickerContent(
            state = state,
            onEvent = {},
            onClose = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@PreviewLightDark
@Composable
private fun PickerMultiSelectPreview() {
    val rows = listOf(sampleRow(1, order = 1), sampleRow(2), sampleRow(3, order = 2), sampleRow(4))
    PickerPreview(
        FilePickerUiState(
            tool = ToolRegistry[ToolId.Merge],
            rows = rows,
            isLoading = false,
            selection = rows.filter { it.order != null }.map { it.ref }
        )
    )
}

@PreviewLightDark
@Composable
private fun PickerRulesPreview() {
    PickerPreview(
        FilePickerUiState(
            tool = ToolRegistry[ToolId.Unlock],
            tab = PickerTab.AllPdfs,
            rows = listOf(sampleRow(1), sampleRow(2, rejection = FileRejection.NotProtected), sampleRow(3)),
            isLoading = false
        )
    )
}

@PreviewLightDark
@Composable
private fun PickerBrowsePreview() {
    PickerPreview(
        FilePickerUiState(
            tool = ToolRegistry[ToolId.Compress],
            tab = PickerTab.Browse,
            folders = listOf(PickerFolder("Download/", "Download", 12), PickerFolder("Documents/", "Documents", 3)),
            isLoading = false
        )
    )
}

@PreviewLightDark
@Composable
private fun PickerLoadingPreview() {
    PickerPreview(FilePickerUiState(tool = ToolRegistry[ToolId.Merge], tab = PickerTab.AllPdfs))
}

@PreviewLightDark
@Composable
private fun PickerEmptyPreview() {
    PickerPreview(FilePickerUiState(tool = ToolRegistry[ToolId.Split], isLoading = false))
}

@PreviewLightDark
@Composable
private fun PickerErrorPreview() {
    PickerPreview(
        FilePickerUiState(
            tool = ToolRegistry[ToolId.Split],
            tab = PickerTab.AllPdfs,
            isLoading = false,
            error = AppError.PermissionLost().toUiMessage()
        )
    )
}
