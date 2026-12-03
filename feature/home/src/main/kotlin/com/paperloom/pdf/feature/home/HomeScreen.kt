/**
 * The Home tab UI (`feature:home`, P5.4, canvas `Main`, dark: `HomeDark`).
 *
 * [HomeScreen] is the NavHost entry: it owns the ViewModel, effects (snackbar, switching to the
 * Files tab) and resume handling. [HomeContent] is stateless and renders a [HomeUiState] from the
 * parts in `HomeSections.kt`, with the kit's `CreateFab` in the bottom-right corner and a
 * placeholder Create sheet (`AppBottomSheet` + `ActionListRow`s) that the FAB opens.
 *
 * Differences from the canvas are listed in `PROGRESS.md` (P5.4). Previews: `HomeScreenPreviews.kt`.
 */
package com.paperloom.pdf.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.component.ActionListRow
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.CreateFab
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Home tab destination.
 *
 * @param onOpenFiles switches to the Files tab ("See all", "Browse files", access errors).
 * @param onOpenPdf opens a document in the viewer ("Continue", Recent rows; P6.1).
 * @param modifier applied to the screen root.
 * @param viewModel injected by Hilt; scoped to the tab's back-stack entry.
 */
@Composable
fun HomeScreen(
    onOpenFiles: () -> Unit,
    onOpenPdf: (PdfDocumentRef) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so they never block the effect collector.
    val scope = rememberCoroutineScope()
    val currentOnOpenFiles by rememberUpdatedState(onOpenFiles)
    val currentOnOpenPdf by rememberUpdatedState(onOpenPdf)

    // Refresh the greeting, the saved page and the listing whenever the user comes back.
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(HomeEvent.Resumed)
        onPauseOrDispose { }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HomeEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }

            HomeEffect.OpenFiles -> currentOnOpenFiles()

            is HomeEffect.OpenViewer -> currentOnOpenPdf(effect.ref)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HomeContent(state = state, onEvent = viewModel::onEvent)
        AppSnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Stateless Home screen.
 *
 * @param state what to show.
 * @param onEvent receives every user action.
 * @param modifier applied to the root box.
 */
@Composable
fun HomeContent(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.background)
    ) {
        HomeGlow(modifier = Modifier.align(Alignment.TopEnd))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                // Bottom room so the last chips can scroll clear of the FAB.
                .padding(top = spacing.lg, bottom = PaperloomTheme.sizes.fab + spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            HomeHeader(
                greeting = state.greeting,
                onUpgrade = { onEvent(HomeEvent.Upgrade) },
                onSearch = { onEvent(HomeEvent.Search) }
            )
            state.continueReading?.let { item ->
                HomeContinueCard(item = item, onContinue = { onEvent(HomeEvent.ContinueReading) })
            }
            HomeQuickActions(onSelect = { onEvent(HomeEvent.QuickActionSelected(it)) })
            HomeRecentSection(state = state, onEvent = onEvent)
            HomeToolChips(onSelect = { onEvent(HomeEvent.ToolSelected(it)) })
        }
        CreateFab(
            contentDescription = stringResource(R.string.home_cd_create),
            onClick = { onEvent(HomeEvent.OpenCreate) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing.screenHorizontal)
        )
        // The sheet opens in its own window, so it takes no space in this box.
        if (state.showCreateSheet) {
            CreateSheet(
                onSelect = { onEvent(HomeEvent.CreateSelected(it)) },
                onDismissRequest = { onEvent(HomeEvent.DismissCreate) }
            )
        }
    }
}

/**
 * Placeholder Create sheet: the ways to make a new PDF, each "coming in a later update" until
 * Phase 10's create & scan tools.
 */
@Composable
private fun CreateSheet(onSelect: (CreateOption) -> Unit, onDismissRequest: () -> Unit) {
    AppBottomSheet(onDismissRequest = onDismissRequest, title = stringResource(R.string.home_create_title)) {
        CreateOption.entries.forEach { option ->
            ActionListRow(
                label = stringResource(option.label),
                icon = painterResource(option.icon),
                onClick = { onSelect(option) }
            )
        }
    }
}
