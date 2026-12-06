/**
 * Previews for the Contents and My bookmarks overlay (feature:viewer, P15.5).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfOutlineEntry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

@PreviewLightDark
@Composable
private fun ContentsReadyPreview(modifier: Modifier = Modifier) {
    ContentsPreview(
        ViewerContentsState(
            tab = ContentsTab.Contents,
            entries = listOf(PdfOutlineEntry("Overview", 0, 0), PdfOutlineEntry("Scope", 1, 1)),
            bookmarks = setOf(1)
        ),
        modifier
    )
}

@PreviewLightDark
@Composable
private fun ContentsLoadingPreview(modifier: Modifier = Modifier) {
    ContentsPreview(ViewerContentsState(tab = ContentsTab.Contents), modifier)
}

@PreviewLightDark
@Composable
private fun BookmarksEmptyPreview(modifier: Modifier = Modifier) {
    ContentsPreview(ViewerContentsState(tab = ContentsTab.Bookmarks, bookmarks = emptySet()), modifier)
}

@PreviewLightDark
@Composable
private fun ContentsErrorPreview(modifier: Modifier = Modifier) {
    ContentsPreview(
        ViewerContentsState(tab = ContentsTab.Contents, outlineError = AppError.ReadFailed().toUiMessage()),
        modifier
    )
}

@Composable
private fun ContentsPreview(contents: ViewerContentsState, modifier: Modifier = Modifier) {
    PaperloomTheme {
        ViewerContents(
            state = ViewerUiState(
                document = PdfDocumentRef("content://preview/contents"),
                title = "Example.pdf",
                pages = PreviewPages,
                contents = contents
            ),
            onEvent = {},
            modifier = modifier
        )
    }
}

private val PreviewPages = listOf(PageSize(595f, 842f), PageSize(595f, 842f))
