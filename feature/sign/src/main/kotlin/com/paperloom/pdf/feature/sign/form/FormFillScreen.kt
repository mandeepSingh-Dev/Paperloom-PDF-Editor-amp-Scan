/**
 * The form fill screen (`feature:sign`, P12.3 form fill, canvas `FormFill`).
 *
 * [FormFillScreen] wires the ViewModel (effects: close, snackbar, error report, Android 9's storage permission; back
 * asks first with unsaved values). [FormFillContent] is the stateless layout: the top bar ("Fill form", back, clear),
 * the pages with tinted fields (`FormPageList`) and the bar above the keyboard (`FormFieldBar`), with the
 * drop-down sheet, date picker, dialogs and the save sheet on top (`FormOverlays.kt`).
 */
package com.paperloom.pdf.feature.sign.form

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.error.shareErrorReport
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.sign.R
import kotlinx.coroutines.launch

/**
 * Form fill destination.
 *
 * @param onClose leaves the screen (pops it).
 * @param modifier position; fills the screen, edge to edge.
 * @param viewModel injected by Hilt.
 */
@Composable
fun FormFillScreen(onClose: () -> Unit, modifier: Modifier = Modifier, viewModel: FormFillViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so they never block the effect collector.
    val scope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    // Android 9 only: saving a copy to Downloads needs WRITE_EXTERNAL_STORAGE there.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(FormSaveEvent.StoragePermissionResult(it))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            FormFillEffect.Close -> currentOnClose()
            is FormFillEffect.ShowMessage -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message.asString(context))
            }
            is FormFillEffect.ShareReport -> if (!shareErrorReport(context, effect.code)) {
                val message = context.getString(R.string.sign_report_none)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
            FormFillEffect.RequestStoragePermission ->
                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    // With unsaved values, back asks first (the ViewModel shows the discard dialog).
    BackHandler(enabled = state.hasUnsaved && state.overlay != FormOverlay.DiscardConfirm) {
        viewModel.onEvent(FormFillEvent.Close)
    }
    FormFillContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

/**
 * Stateless form fill layout.
 *
 * @param state what to show.
 * @param onEvent every tap and edit.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for the screen's messages, or null (previews).
 */
@Composable
fun FormFillContent(
    state: FormFillUiState,
    onEvent: (FormFillEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    val ready = !state.isLoading && state.error == null && state.fields.isNotEmpty()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.surfaceVariant)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(
                title = stringResource(R.string.form_title),
                onBack = { onEvent(FormFillEvent.Close) },
                actions = {
                    if (ready) {
                        AppIconButton(
                            icon = painterResource(R.drawable.ic_form_clear),
                            contentDescription = stringResource(R.string.form_clear),
                            onClick = { onEvent(FormEditEvent.ClearRequested) }
                        )
                    }
                }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                FormBody(state = state, onEvent = onEvent)
                snackbarHostState?.let {
                    AppSnackbarHost(
                        hostState = it,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(PaperloomTheme.spacing.md)
                    )
                }
            }
            // Above the keyboard (imePadding inside), the canvas's bottom bar.
            if (ready) FormFieldBar(state = state, onEvent = onEvent)
        }
        FormOverlays(state = state, onEvent = onEvent)
    }
}
