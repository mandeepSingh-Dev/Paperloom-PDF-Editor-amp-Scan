/**
 * The Home tab UI (`feature:home`, P5.4, canvas `Main`, dark: `HomeDark`).
 *
 * [HomeScreen] is the NavHost entry: it owns the ViewModel, effects (snackbar, switching to the
 * Files tab, opening tools, the "Import from device" picker) and resume handling. [HomeContent] is
 * stateless and renders a [HomeUiState] from the parts in `HomeSections.kt`, with the kit's
 * `CreateFab` in the bottom-right corner and the Create sheet (P10.2, canvas `CreateSheet` "Create
 * PDF": gradient icon square, title, grey subtitle, chevron per row) that the FAB opens.
 *
 * Differences from the canvas are listed in `PROGRESS.md` (P5.4). Previews: `HomeScreenPreviews.kt`.
 */
package com.paperloom.pdf.feature.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.scrollEdgeFade
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.R as UiR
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
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ContinueReadingCard
import com.paperloom.pdf.core.ui.component.CreateFab
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Home tab destination.
 *
 * @param onOpenFiles switches to the Files tab ("See all", "Browse files", access errors).
 * @param onOpenPdf opens a document in the viewer ("Continue", Recent rows, Import; P6.1).
 * @param modifier applied to the screen root.
 * @param onOpenTool opens a built tool (quick actions, tool chips, Create sheet; P10.2). `:app`
 *   sends tools without files to their screen and the rest to the file picker.
 * @param viewModel injected by Hilt; scoped to the tab's back-stack entry.
 * @param onUpgrade opens the paywall.
 * @param nativeAd optional app-owned placement between Recent and popular tools.
 * @param notificationDisclaimer app-owned notification permission explanation.
 */
@Composable
fun HomeScreen(
    onOpenFiles: () -> Unit,
    onOpenPdf: (PdfDocumentRef) -> Unit,
    modifier: Modifier = Modifier,
    onOpenTool: (ToolId) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
    onUpgrade: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onToolInfo: ((ToolId) -> Unit)? = null,
    nativeAd: @Composable () -> Unit = {},
    notificationDisclaimer: @Composable () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so they never block the effect collector.
    val scope = rememberCoroutineScope()
    val currentOnOpenFiles by rememberUpdatedState(onOpenFiles)
    val currentOnOpenPdf by rememberUpdatedState(onOpenPdf)
    val currentOnOpenTool by rememberUpdatedState(onOpenTool)
    // "Import from device": the system picker for one PDF (no storage permission needed).
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        viewModel.onEvent(HomeEvent.Imported(uri?.toString()))
    }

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
            HomeEffect.OpenSearch -> onOpenSearch()
            HomeEffect.OpenPaywall -> onUpgrade()

            is HomeEffect.OpenViewer -> currentOnOpenPdf(effect.ref)

            is HomeEffect.OpenTool -> currentOnOpenTool(effect.tool)

            HomeEffect.PickPdf -> importLauncher.launch(arrayOf(PDF_MIME))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HomeContent(
            state = state,
            onEvent = viewModel::onEvent,
            onToolInfo = onToolInfo,
            nativeAd = nativeAd,
            notificationDisclaimer = notificationDisclaimer
        )
        AppSnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Stateless Home screen.
 *
 * @param state what to show.
 * @param onEvent receives every user action.
 * @param modifier applied to the root box.
 * @param nativeAd optional placement owned by the app.
 * @param notificationDisclaimer inserted below the Home heading.
 */
@Composable
fun HomeContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    onToolInfo: ((ToolId) -> Unit)? = null,
    nativeAd: @Composable () -> Unit = {},
    notificationDisclaimer: @Composable () -> Unit = {}
) {
    val spacing = PaperloomTheme.spacing
    val scrollState = rememberScrollState()
    // The modal sheet has its own window, so this layer blurs only Home.
    val motion = PaperloomTheme.motion
    val blurRadius by animateDpAsState(
        targetValue = if (state.showCreateSheet) PaperloomTheme.sizes.homeCreateBlur else 0.dp,
        animationSpec = motion.standard(motion.shortMillis),
        label = "createSheetBackdrop"
    )
    val backdrop = if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backdrop)
            .background(PaperloomTheme.colors.background)
    ) {
        HomeGlow(modifier = Modifier.align(Alignment.TopEnd))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEdgeFade(scrollState)
                .verticalScroll(scrollState)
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
            notificationDisclaimer()
            HomeReadingTransition(item = state.continueReading, onEvent = onEvent)
            HomeQuickActions(
                onSelect = { onEvent(HomeEvent.QuickActionSelected(it)) },
                onSelectEditingTool = { onEvent(HomeEvent.ToolSelected(it)) }
            )
            PinnedHomeTools(state.pinnedTools, { onEvent(HomeEvent.OpenPinnedTool(it)) }, onToolInfo)
            HomeRecentSection(state = state, onEvent = onEvent)
            nativeAd()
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

/** Crossfades first-use and saved-page content in the same reading card footprint. */
@Composable
private fun HomeReadingTransition(item: ContinueItem?, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    PaperloomCrossfade(targetState = item, modifier = modifier, label = "homeReading") { reading ->
        if (reading != null) {
            HomeContinueCard(item = reading, onContinue = { onEvent(HomeEvent.ContinueReading) })
        } else {
            ContinueReadingCard(
                overline = stringResource(R.string.home_continue_overline),
                title = stringResource(R.string.home_continue_first_use),
                actionLabel = stringResource(R.string.home_continue_open_pdf),
                onOpenPdf = { onEvent(HomeEvent.PickReadingPdf) }
            )
        }
    }
}

/** MIME type the Import picker asks for. */
private const val PDF_MIME = "application/pdf"

/**
 * The Create sheet (canvas `CreateSheet`): Scan, Images to PDF, Text to PDF (Phase 18, "coming
 * soon"), Blank PDF and Import from device.
 */
@Composable
private fun CreateSheet(onSelect: (CreateOption) -> Unit, onDismissRequest: () -> Unit) {
    AppBottomSheet(onDismissRequest = onDismissRequest, title = stringResource(R.string.home_create_title)) {
        CreateOption.entries.forEachIndexed { index, option ->
            CreateRow(
                option = option,
                onClick = { onSelect(option) },
                showDivider = index < CreateOption.entries.lastIndex
            )
        }
    }
}

/** The row's gradient: the Home quick-action colour where the canvas reuses it, else its group's. */
@Composable
private fun CreateOption.gradient(): GradientPair {
    val gradients = PaperloomTheme.gradients
    return quickAction?.let(gradients::forQuickAction) ?: gradients.forCategory(category)
}

/** One Create row: gradient icon square, title + subtitle, chevron; a divider under all but the last. */
@Composable
private fun CreateRow(option: CreateOption, onClick: () -> Unit, showDivider: Boolean) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = sizes.createRowHeight)
                .pressScale(interaction)
                .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm + spacing.xxs / 2)
        ) {
            Box(
                modifier = Modifier
                    .size(sizes.createRowIcon)
                    .clip(RoundedCornerShape(PaperloomTheme.radii.md + spacing.xxs / 2))
                    .background(option.gradient().linear()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(option.icon),
                    contentDescription = null,
                    tint = colors.onGradient,
                    modifier = Modifier.size(sizes.iconSm + spacing.xxs / 2)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs / 2)) {
                Text(
                    text = stringResource(option.label),
                    style = PaperloomTheme.typography.titleSmall,
                    color = colors.content
                )
                Text(
                    text = stringResource(option.subtitle),
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.contentMuted
                )
            }
            Icon(
                painter = painterResource(UiR.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.contentSubtle,
                modifier = Modifier.size(sizes.iconSm)
            )
        }
        if (showDivider) HorizontalDivider(color = colors.divider, thickness = sizes.border)
    }
}
