/**
 * Empty states of the Files tab (`feature:files`, P5.1, canvas `EmptyState`).
 *
 * Used by `FilesContent` when [FilesUiState.empty] is set: no PDFs at all, file access needed
 * (scoped mode, nothing chosen yet), or a filter chip with no matches.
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

/** The empty states: no PDFs, access needed, or an empty chip (canvas `EmptyState`). */
@Composable
internal fun FilesEmptyState(state: FilesUiState, onEvent: (FilesEvent) -> Unit) {
    when (state.empty) {
        FilesEmpty.NeedsAccess -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyView(
                title = stringResource(R.string.files_empty_access_title),
                body = stringResource(R.string.files_empty_access_body),
                actionText = stringResource(R.string.files_access_allow),
                onAction = { onEvent(FilesEvent.AllowAllFilesAccess) }
            )
            AppTextButton(
                text = stringResource(R.string.files_access_choose),
                onClick = { onEvent(FilesEvent.ChooseFiles) }
            )
        }

        FilesEmpty.NoMatches -> {
            val texts = emptyTexts(state.filter)
            EmptyView(
                title = stringResource(texts.title),
                body = stringResource(texts.body),
                icon = painterResource(texts.icon),
                actionText = stringResource(R.string.files_browse_all),
                onAction = { onEvent(FilesEvent.ShowAll) }
            )
        }

        FilesEmpty.NoFiles, null -> EmptyView(
            title = stringResource(R.string.files_empty_none_title),
            body = stringResource(R.string.files_empty_none_body)
        )
    }
}

/** Title, body and icon of a chip's empty state. */
private data class EmptyTexts(val title: Int, val body: Int, val icon: Int)

private fun emptyTexts(filter: LibraryFilter): EmptyTexts = when (filter) {
    LibraryFilter.Favourites -> EmptyTexts(
        R.string.files_empty_favourites_title,
        R.string.files_empty_favourites_body,
        R.drawable.ic_star
    )

    LibraryFilter.Scans -> EmptyTexts(
        R.string.files_empty_scans_title,
        R.string.files_empty_scans_body,
        R.drawable.ic_scan
    )

    LibraryFilter.Downloads -> EmptyTexts(
        R.string.files_empty_downloads_title,
        R.string.files_empty_downloads_body,
        R.drawable.ic_download
    )

    // All never reaches here (an empty All list is NoFiles / NeedsAccess); grouped for exhaustiveness.
    LibraryFilter.WhatsApp, LibraryFilter.All -> EmptyTexts(
        R.string.files_empty_whatsapp_title,
        R.string.files_empty_whatsapp_body,
        R.drawable.ic_chat
    )
}
