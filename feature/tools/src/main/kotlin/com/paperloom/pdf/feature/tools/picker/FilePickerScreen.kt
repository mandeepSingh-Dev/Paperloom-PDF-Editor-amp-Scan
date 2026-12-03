/**
 * The file picker screen (`feature:tools`, P7.3; canvas `FilePicker`).
 *
 * [FilePickerScreen] is the NavHost entry: it owns the ViewModel, the system document picker
 * launchers, effects (snackbar, leaving with the picked files) and system back (closes an open
 * Browse folder first). [FilePickerContent] is stateless: ✕ + title bar, Recent / All PDFs /
 * Browse segmented control, the list, and in multi select the "Next · N selected" button in the
 * tool group's gradient. Draws edge to edge (pads for the system bars itself).
 */
package com.paperloom.pdf.feature.tools.picker

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.StickyBottomCta
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/** MIME filter for the system document picker. */
private val PdfMimeTypes = arrayOf("application/pdf")

/**
 * File picker destination.
 *
 * @param onClose leaves the picker (✕ or back from the folder list / a tab).
 * @param onFilesPicked the picked files, in order, for the tool.
 * @param viewModel injected by Hilt; reads the tool from the route.
 */
@Composable
fun FilePickerScreen(
    onClose: () -> Unit,
    onFilesPicked: (ToolId, List<PdfDocumentRef>) -> Unit,
    viewModel: FilePickerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val onStorage: (List<String>) -> Unit = { uris -> viewModel.onEvent(FilePickerEvent.StorageFilesPicked(uris)) }
    val pickOne = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        onStorage(listOfNotNull(uri?.toString()))
    }
    val pickMany = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        onStorage(uris.map { it.toString() })
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is FilePickerEffect.FilesPicked -> onFilesPicked(effect.tool, effect.files)
            is FilePickerEffect.LaunchStoragePicker ->
                if (effect.multiple) pickMany.launch(PdfMimeTypes) else pickOne.launch(PdfMimeTypes)
            is FilePickerEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }
    // Back closes an open Browse folder before leaving the picker.
    BackHandler(enabled = state.openFolder != null) { viewModel.onEvent(FilePickerEvent.FolderClosed) }
    FilePickerContent(
        state = state,
        onEvent = viewModel::onEvent,
        onClose = onClose,
        snackbarHostState = snackbarHostState
    )
}

/**
 * Stateless picker layout.
 *
 * @param state what to show.
 * @param onEvent user actions.
 * @param onClose the ✕ button.
 * @param snackbarHostState host for messages.
 * @param modifier position; fills the screen.
 */
@Composable
fun FilePickerContent(
    state: FilePickerUiState,
    onEvent: (FilePickerEvent) -> Unit,
    onClose: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperloomTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = { PickerTopBar(state = state, onClose = onClose) },
        bottomBar = { if (state.tool.isMultiSelect) PickerNextBar(state = state, onEvent = onEvent) },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            val tabs = PickerTab.entries
            SegmentedControl(
                options = tabs.map { stringResource(it.labelRes) },
                selectedIndex = tabs.indexOf(state.tab),
                onSelect = { onEvent(FilePickerEvent.TabSelected(tabs[it])) },
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
            )
            PaperloomCrossfade(targetState = state.body, modifier = Modifier.weight(1f), label = "pickerBody") {
                PickerBodyContent(body = it, state = state, onEvent = onEvent, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/** ✕ button and the title ("Select PDFs for Merge"), under the status bar. */
@Composable
private fun PickerTopBar(state: FilePickerUiState, onClose: () -> Unit) {
    val spacing = PaperloomTheme.spacing
    val toolName = stringResource(state.tool.id.labelRes)
    val title = if (state.tool.isMultiSelect) {
        stringResource(R.string.picker_title_multi, toolName)
    } else {
        stringResource(R.string.picker_title_single, toolName)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = spacing.xs, end = spacing.screenHorizontal, top = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs)
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(UiR.string.cd_close),
            onClick = onClose
        )
        Text(
            text = title,
            style = PaperloomTheme.textStyles.sectionTitle,
            color = PaperloomTheme.colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** Multi select: the order hint and "Next · N selected" in the tool group's gradient. */
@Composable
private fun PickerNextBar(state: FilePickerUiState, onEvent: (FilePickerEvent) -> Unit) {
    Column {
        if (state.selectedCount > 1) {
            Text(
                text = stringResource(R.string.picker_order_hint),
                style = PaperloomTheme.typography.bodySmall,
                color = PaperloomTheme.colors.contentMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = PaperloomTheme.spacing.xs)
            )
        }
        StickyBottomCta(
            text = pluralStringResource(R.plurals.picker_next, state.selectedCount, state.selectedCount),
            onClick = { onEvent(FilePickerEvent.Next) },
            enabled = state.canContinue,
            disabledReason = pluralStringResource(R.plurals.picker_need_more, state.missingCount, state.missingCount),
            gradient = state.tool.group.gradient
        )
    }
}

/** Tab label. */
private val PickerTab.labelRes: Int
    get() = when (this) {
        PickerTab.Recent -> R.string.picker_tab_recent
        PickerTab.AllPdfs -> R.string.picker_tab_all
        PickerTab.Browse -> R.string.picker_tab_browse
    }
