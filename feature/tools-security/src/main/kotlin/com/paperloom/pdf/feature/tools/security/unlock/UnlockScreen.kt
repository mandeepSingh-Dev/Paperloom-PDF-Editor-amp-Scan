/**
 * The Unlock / Remove password screen (`feature:tools-security`, P9.3, canvas `Unlock`).
 *
 * [UnlockScreen] is the NavHost entry (ViewModel + effects); [UnlockContent] is the stateless
 * layout on kit `ToolScaffold`: "Remove password", the file card ("Locked · 1.9 MB", with
 * "Change" back to the picker as on the canvas; no thumbnail, a locked file can't be drawn), the
 * kit `PasswordField` ("Current password", or "Owner password" for files with limits), a green
 * kit `NoticeCard` ("The new copy will open without a password.") and the sticky "Remove
 * password" button. A file that can't be read shows the kit `ErrorView` instead.
 */
package com.paperloom.pdf.feature.tools.security.unlock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.NoticeCard
import com.paperloom.pdf.core.ui.component.NoticeTone
import com.paperloom.pdf.core.ui.component.PasswordField
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile
import com.paperloom.pdf.feature.tools.security.common.cardInfo

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 2

/**
 * Unlock destination.
 *
 * @param onBack leaves the tool (back to the picker); also the card's "Change" and a load error's
 *   "Choose another file".
 * @param onStart the button: `:app` starts Processing with the file and the options.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun UnlockScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: UnlockViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is UnlockEffect.Start -> onStart(ToolId.Unlock, listOf(effect.file), effect.options)
            UnlockEffect.Back -> onBack()
        }
    }
    UnlockContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Unlock layout.
 *
 * @param state what to show.
 * @param onEvent every keystroke and tap.
 * @param onBack the back arrow and the card's "Change".
 * @param modifier position; fills the screen.
 */
@Composable
fun UnlockContent(
    state: UnlockUiState,
    onEvent: (UnlockEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val file = state.file
    ToolScaffold(
        title = stringResource(R.string.unlock_title),
        onBack = onBack,
        cta = ToolCta(
            text = stringResource(R.string.unlock_cta),
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(UnlockEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        selectedFile = file?.let { it.cardInfo(details = state.cardDetails, withThumbnail = false) },
        onChangeFile = onBack,
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(UnlockEvent.ErrorAction(it)) },
                modifier = Modifier.fillMaxWidth()
            )

            state.isLoading -> SkeletonLoader(rowCount = SKELETON_ROWS)

            else -> UnlockOptions(state = state, onEvent = onEvent)
        }
    }
}

/** The password field (when one is needed) and the note. */
@Composable
private fun UnlockOptions(state: UnlockUiState, onEvent: (UnlockEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        if (state.needsPassword) {
            PasswordField(
                value = state.password,
                onValueChange = { onEvent(UnlockEvent.PasswordChanged(it)) },
                label = state.fieldLabel.asString(),
                error = state.passwordError,
                shakeTrigger = state.shakeTrigger,
                onImeAction = { onEvent(UnlockEvent.Start) }
            )
        }
        state.note?.let { note ->
            NoticeCard(
                text = note.asString(),
                tone = if (state.kind == UnlockKind.OpenPassword) NoticeTone.Success else NoticeTone.Info
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun UnlockContentPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val ref = PdfDocumentRef("file:///preview.pdf")
            UnlockContent(
                state = UnlockUiState(
                    tool = ToolRegistry[ToolId.Unlock],
                    ref = ref,
                    file = SecurityToolFile(ref, "Bank_Statement_Oct.pdf", 1_900_000),
                    kind = UnlockKind.OpenPassword,
                    password = "secret"
                ),
                onEvent = {},
                onBack = {}
            )
        }
    }
}
