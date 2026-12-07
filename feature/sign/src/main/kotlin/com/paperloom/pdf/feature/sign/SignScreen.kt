/**
 * The Fill & Sign screen (`feature:sign`, P12.1 signature pad, canvas `Sign`).
 *
 * In P12.1 the screen has no document yet: the top bar ("Fill & Sign", back), a short explanation
 * with an "Open signatures" button behind, and the canvas "Your signatures" sheet, which opens
 * with the screen. Signature placement (P12.2) will put the document's pages behind the sheet and
 * use the selected signature. [SignScreen] wires the ViewModel; [SignContent] is the stateless
 * layout used by previews.
 *
 * P12.2: with a document in the route the screen is the canvas `SignPlacement` layout instead
 * (`SignPlacementContent`: pages, placed signatures, the dock), with the same sheet on top, the
 * save options sheet and the discard dialog. The empty view stays for the signatures-only mode.
 */
package com.paperloom.pdf.feature.sign

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.error.shareErrorReport
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Fill & Sign destination.
 *
 * @param onClose leaves the screen (pops it).
 * @param modifier position; fills the screen, edge to edge.
 * @param viewModel injected by Hilt.
 */
@Composable
fun SignScreen(onClose: () -> Unit, modifier: Modifier = Modifier, viewModel: SignViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so they never block the effect collector.
    val scope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    // Android 9 only (P12.2): saving a copy to Downloads needs WRITE_EXTERNAL_STORAGE there.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(SignSaveEvent.StoragePermissionResult(it))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SignEffect.Close -> currentOnClose()
            is SignEffect.ShowMessage -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message.asString(context))
            }
            is SignEffect.ShareReport -> if (!shareErrorReport(context, effect.code)) {
                val message = context.getString(R.string.sign_report_none)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
            SignEffect.RequestStoragePermission -> storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    // P12.2: with placed signatures, back asks first (the ViewModel shows the discard dialog).
    BackHandler(enabled = state.doc?.let { it.hasUnsaved && !it.showDiscard } == true) {
        viewModel.onEvent(SignEvent.Close)
    }
    BackHandler(enabled = state.typedDraft != null) { viewModel.onEvent(TypedSignatureEvent.Close) }
    SignContent(state = state, onEvent = viewModel::onEvent, modifier = modifier, snackbarHostState = snackbarHostState)
}

/**
 * Stateless Fill & Sign layout.
 *
 * @param state what to show.
 * @param onEvent every tap and finished stroke.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for the screen's messages, or null (previews).
 */
@Composable
fun SignContent(
    state: SignUiState,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    val doc = state.doc
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.background)
    ) {
        val typedDraft = state.typedDraft
        if (typedDraft != null) {
            TypedSignatureScreen(draft = typedDraft, saving = state.isSaving, onEvent = onEvent)
        } else if (doc != null) {
            // P12.2: the placement layout; its snackbar floats above the dock.
            SignPlacementContent(state = state, doc = doc, onEvent = onEvent, snackbarHostState = snackbarHostState)
        } else {
            SignaturesOnly(onEvent = onEvent)
        }
        snackbarHostState?.takeIf { doc == null || typedDraft != null }?.let {
            AppSnackbarHost(
                hostState = it,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }
        if (state.showSheet && typedDraft == null) {
            AppBottomSheet(onDismissRequest = { onEvent(SignEvent.DismissSheet) }) {
                SignatureSheetBody(state = state, onEvent = onEvent)
            }
        }
        state.pendingDeleteId?.let { DeleteDialog(onEvent = onEvent) }
        if (doc != null) {
            doc.saveSheet?.let { sheet ->
                SaveOptionsSheet(sheet = sheet, isWriting = doc.isWriting, onEvent = onEvent)
            }
            if (doc.showDiscard) DiscardSignaturesDialog(onEvent = onEvent)
        }
    }
}

/** The P12.1 layout without a document: the top bar and the "Your signatures" empty view. */
@Composable
private fun SignaturesOnly(onEvent: (SignEvent) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = stringResource(R.string.sign_title),
            onBack = { onEvent(SignEvent.Close) }
        )
        EmptyView(
            title = stringResource(R.string.sign_empty_title),
            modifier = Modifier.fillMaxWidth(),
            body = stringResource(R.string.sign_empty_body),
            icon = painterResource(UiR.drawable.ic_tool_sign),
            actionText = stringResource(R.string.sign_open_pad),
            onAction = { onEvent(SignEvent.OpenSheet) }
        )
    }
}

/** "Delete this signature?" (kit `AppDialog`, destructive). */
@Composable
private fun DeleteDialog(onEvent: (SignEvent) -> Unit) {
    AppDialog(
        title = stringResource(R.string.sign_delete_title),
        confirmText = stringResource(R.string.sign_delete_confirm),
        onConfirm = { onEvent(SignEvent.DeleteConfirmed) },
        onDismissRequest = { onEvent(SignEvent.DeleteDismissed) },
        body = stringResource(R.string.sign_delete_body),
        dismissText = stringResource(UiR.string.action_cancel),
        destructive = true
    )
}
