/**
 * `@Preview`s of the Files tab (`feature:files`, P5.1): list, grid, loading, favourites empty
 * state and the file-access prompt, light and dark. Sample data only.
 */
package com.paperloom.pdf.feature.files

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.file.FileAccessMode
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.settings.LibraryLayout
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FileCard
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

// --- Previews (sample data only) ---

private fun previewItems(count: Int) = List(count) { index ->
    FileItem(
        ref = PdfDocumentRef("file:///preview/$index.pdf"),
        name = "Document_${index + 1}.pdf",
        details = UiText.Raw("1.2 MB · Today"),
        thumbnail = PdfThumbnailRequest(PdfDocumentRef("file:///preview/$index.pdf"))
    )
}

@PreviewLightDark
@Composable
private fun FilesListPreview() {
    PaperloomTheme {
        Surface {
            FilesContent(
                state = FilesUiState(
                    isLoading = false,
                    items = previewItems(6),
                    summary = UiText.Raw("6 PDFs · 7.2 MB")
                ),
                onEvent = {}
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FilesGridPreview() {
    PaperloomTheme {
        Surface {
            FilesContent(
                state = FilesUiState(
                    isLoading = false,
                    layout = LibraryLayout.GRID,
                    items = previewItems(6),
                    summary = UiText.Raw("6 PDFs · 7.2 MB")
                ),
                onEvent = {}
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FilesLoadingPreview() {
    PaperloomTheme { Surface { FilesContent(state = FilesUiState(), onEvent = {}) } }
}

@PreviewLightDark
@Composable
private fun FilesEmptyFavouritesPreview() {
    PaperloomTheme {
        Surface {
            FilesContent(state = FilesUiState(isLoading = false, filter = LibraryFilter.Favourites), onEvent = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun FilesNeedsAccessPreview() {
    PaperloomTheme {
        Surface {
            FilesContent(state = FilesUiState(isLoading = false, accessMode = FileAccessMode.SCOPED), onEvent = {})
        }
    }
}
