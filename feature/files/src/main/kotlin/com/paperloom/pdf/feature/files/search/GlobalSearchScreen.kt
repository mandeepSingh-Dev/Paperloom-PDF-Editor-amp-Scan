/**
 * Global search header, filters and status (feature:files, P15.9).
 */
package com.paperloom.pdf.feature.files.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.SearchField
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.files.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Global search destination wired to [onBack], [onOpenPdf] and [onOpenTool].
 * @param modifier applied to the search surface.
 */
@Composable
internal fun GlobalSearchScreen(
    onBack: () -> Unit,
    onOpenPdf: (PdfDocumentRef, Int?) -> Unit,
    onOpenTool: (ToolId) -> Unit,
    modifier: Modifier = Modifier,
    searchAd: @Composable () -> Unit = {}
) {
    val model: GlobalSearchViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val names = ToolRegistry.all.filter { it.isAvailable }.map {
        val aliases = if (it.id == ToolId.Scan) {
            it.keywords + stringResource(R.string.global_search_invoice_keyword)
        } else {
            it.keywords
        }
        SearchTool(it.id, stringResource(it.id.labelRes), aliases)
    }
    LaunchedEffect(names) { model.onEvent(GlobalSearchEvent.Tools(names)) }
    LifecycleResumeEffect(model) {
        model.onEvent(GlobalSearchEvent.Resumed)
        onPauseOrDispose { model.onEvent(GlobalSearchEvent.Paused) }
    }
    SearchContent(state, model::onEvent, onBack, onOpenPdf, onOpenTool, modifier, searchAd)
}

@Composable
private fun SearchContent(
    state: GlobalSearchState,
    onEvent: (GlobalSearchEvent) -> Unit,
    onBack: () -> Unit,
    onOpenPdf: (PdfDocumentRef, Int?) -> Unit,
    onOpenTool: (ToolId) -> Unit,
    modifier: Modifier = Modifier,
    searchAd: @Composable () -> Unit = {}
) {
    val spacing = PaperloomTheme.spacing
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Column(
        modifier = modifier.fillMaxSize().background(PaperloomTheme.colors.background)
            .statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Column(
            modifier = Modifier.weight(1f).imePadding()
                .padding(top = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            SearchHeader(state.query, onEvent, onBack)
            SearchTabs(state, onEvent, Modifier.padding(horizontal = spacing.screenHorizontal))
            SearchResults(state, onEvent, onOpenPdf, onOpenTool, Modifier.weight(1f))
        }
        if (!keyboardOpen) {
            Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                searchAd()
            }
        }
    }
}

@Composable
private fun SearchHeader(
    query: String,
    onEvent: (GlobalSearchEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    Row(
        modifier = modifier.fillMaxWidth().padding(end = PaperloomTheme.spacing.screenHorizontal),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconButton(
            painterResource(UiR.drawable.ic_arrow_back),
            stringResource(UiR.string.cd_navigate_back),
            onBack
        )
        SearchField(
            query = query,
            onQueryChange = { onEvent(GlobalSearchEvent.Query(it)) },
            placeholder = stringResource(R.string.global_search_hint),
            modifier = Modifier.weight(1f).focusRequester(focus)
        )
    }
}

@Composable
private fun SearchTabs(state: GlobalSearchState, onEvent: (GlobalSearchEvent) -> Unit, modifier: Modifier = Modifier) {
    val labels = listOf(
        stringResource(R.string.global_search_all),
        stringResource(R.string.global_search_files),
        stringResource(R.string.global_search_text),
        stringResource(R.string.global_search_tools)
    )
    val counts = listOf(state.files.size + state.text.size + state.tools.size, state.files.size, state.text.size,
        state.tools.size)
    ChipRow(
        labels = labels.mapIndexed { index, label ->
            if (state.query.isBlank()) label else stringResource(R.string.global_search_count, label, counts[index])
        },
        selectedIndex = state.tab.ordinal,
        onSelect = { onEvent(GlobalSearchEvent.Tab(SearchTab.entries[it])) },
        modifier = modifier
    )
}

/** Shows opt-in controls and progress for searching inside PDFs. */
@Composable
internal fun SearchTextStatus(
    state: GlobalSearchState,
    onEvent: (GlobalSearchEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val eligible = state.query.trim().length >= SearchLimits.MIN_TEXT_QUERY
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)) {
        when {
            !eligible -> SearchNote(stringResource(R.string.global_search_minimum))
            state.scanningText -> SearchNote(stringResource(R.string.global_search_scanning))
            state.textComplete && state.text.isEmpty() -> SearchNote(stringResource(R.string.global_search_no_text))
        }
        if (state.requestedText) {
            AppTextButton(stringResource(R.string.global_search_stop), { onEvent(GlobalSearchEvent.StopText) })
        } else if (eligible) {
            AppTextButton(
                stringResource(R.string.global_search_scan),
                { onEvent(GlobalSearchEvent.SearchText) },
                enabled = !state.loadingFiles && state.fileError == null
            )
        }
        if (state.skippedFiles > 0) {
            SearchNote(pluralStringResource(R.plurals.global_search_skipped, state.skippedFiles, state.skippedFiles))
        }
        if (state.limitedText) SearchNote(stringResource(R.string.global_search_limited))
    }
}

@Composable
private fun SearchNote(message: String, modifier: Modifier = Modifier) {
    Text(message, modifier, color = PaperloomTheme.colors.contentMuted, style = PaperloomTheme.typography.bodySmall)
}

@PreviewLightDark
@Composable
private fun GlobalSearchPreview(modifier: Modifier = Modifier) {
    PaperloomTheme {
        SearchContent(
            GlobalSearchState(query = "scan", loadingFiles = false), {}, {}, { _, _ -> }, {}, modifier
        )
    }
}
