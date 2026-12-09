/**
 * Tools hub screen (`feature:tools`, P7.2, canvas `Tools`).
 */
package com.paperloom.pdf.feature.tools.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.tool.ToolGroup
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SearchField
import com.paperloom.pdf.core.ui.component.ToolGridCard
import com.paperloom.pdf.core.ui.component.ToolGridItem
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.motion.scrollEdgeFade
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import kotlinx.coroutines.launch

/**
 * Tools hub route.
 *
 * @param onOpenTool callback when an available tool is selected.
 * @param modifier modifier applied to the root container.
 * @param viewModel ViewModel injected by Hilt.
 */
@Composable
fun ToolsHubRoute(
    onOpenTool: (ToolId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ToolsHubViewModel = hiltViewModel(),
    onToolInfo: ((ToolId) -> Unit)? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentOnOpenTool by rememberUpdatedState(onOpenTool)

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ToolsHubEffect.OpenTool -> currentOnOpenTool(effect.id)
            is ToolsHubEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ToolsHubScreen(state = state, onEvent = viewModel::onEvent, onToolInfo = onToolInfo)
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Stateless Tools hub screen.
 *
 * @param state state to render.
 * @param onEvent callback for user interactions.
 * @param modifier modifier applied to the root container.
 */
@Composable
fun ToolsHubScreen(
    state: ToolsHubUiState,
    onEvent: (ToolsHubEvent) -> Unit,
    modifier: Modifier = Modifier,
    onToolInfo: ((ToolId) -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ToolsGlow(modifier = Modifier.align(Alignment.TopStart))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEdgeFade(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.screenHorizontal)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            ScreenTitleBar(title = stringResource(R.string.tools_title))
            SearchField(
                query = state.query,
                onQueryChange = { onEvent(ToolsHubEvent.QueryChanged(it)) },
                placeholder = stringResource(R.string.tools_search_hint)
            )
            val chipLabels = buildList {
                add(stringResource(R.string.tools_chip_all))
                ToolGroup.entries.forEach { add(stringResource(it.labelRes)) }
            }
            ChipRow(
                labels = chipLabels,
                selectedIndex = state.selectedChipIndex,
                onSelect = { onEvent(ToolsHubEvent.ChipSelected(it)) }
            )
            state.recentlyUsedSection?.let { section ->
                ToolGridSectionCard(section = section, onEvent = onEvent, onToolInfo = onToolInfo)
            }
            state.sections.forEach { section ->
                ToolGridSectionCard(section = section, onEvent = onEvent, onToolInfo = onToolInfo)
            }
            if (state.noResults) {
                Text(
                    text = stringResource(R.string.tools_no_matches, state.query),
                    style = PaperloomTheme.typography.bodyMedium,
                    color = colors.contentMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.lg, bottom = spacing.md)
                )
            }
        }
    }
}

@Composable
private fun ToolGridSectionCard(
    section: ToolsHubSection,
    onEvent: (ToolsHubEvent) -> Unit,
    onToolInfo: ((ToolId) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val items = section.tools.map { item ->
        ToolGridItem(
            label = stringResource(item.labelRes),
            icon = painterResource(item.iconRes),
            pro = item.isPro,
            category = item.category,
            onInfo = onToolInfo?.let { open -> { open(item.id) } },
            onClick = { onEvent(ToolsHubEvent.ToolClicked(item.id)) }
        )
    }
    ToolGridCard(
        title = stringResource(section.titleRes),
        category = section.category,
        tools = items,
        modifier = modifier
    )
}

/** Soft sky-blue radial glow at top start. */
@Composable
private fun ToolsGlow(modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val alpha = if (colors.isDark) GLOW_ALPHA_DARK else GLOW_ALPHA_LIGHT
    val skyBlue = PaperloomTheme.gradients.forCategory(ToolCategory.CreateConvert).end
    val sizes = PaperloomTheme.sizes
    Box(
        modifier = modifier
            .offset(x = -sizes.toolsHubGlowOffsetX, y = -sizes.toolsHubGlowOffsetY)
            .size(sizes.toolsHubGlow)
            .background(Brush.radialGradient(listOf(skyBlue.copy(alpha = alpha), Color.Transparent)))
    )
}

private const val GLOW_ALPHA_LIGHT = 0.14f
private const val GLOW_ALPHA_DARK = 0.30f

@PreviewLightDark
@Composable
private fun ToolsHubScreenPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val sampleState = computeToolsHubUiState(
                query = "",
                chipIndex = 0,
                recentlyUsedKeys = listOf(ToolId.Merge.key, ToolId.Compress.key)
            )
            ToolsHubScreen(state = sampleState, onEvent = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun ToolsHubScreenNoResultsPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val sampleState = computeToolsHubUiState(
                query = "nonexistent",
                chipIndex = 0,
                recentlyUsedKeys = emptyList()
            )
            ToolsHubScreen(state = sampleState, onEvent = {})
        }
    }
}
