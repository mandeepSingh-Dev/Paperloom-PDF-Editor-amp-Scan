/**
 * Thumbnails grid overlay of the viewer (`feature:viewer`, P6.4, canvas `Thumbnails`).
 *
 * Shows all pages in a 3-column vertical grid with the current page outlined and highlighted.
 * Tapping any page jumps straight to it in the viewer; tapping back or using system back closes
 * the grid.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R as UiR
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Full-screen thumbnails grid overlay.
 *
 * @param state viewer state containing pages and current page.
 * @param onEvent receives [ViewerEvent.ThumbnailsClosed], [ViewerEvent.PageJumpRequested], etc.
 * @param modifier applied to the root container.
 */
@Composable
internal fun ViewerThumbnails(
    state: ViewerUiState,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = state.currentPage.coerceIn(0, (state.pageCount - 1).coerceAtLeast(0))
    )
    val subtitleText = UiText.Plural(R.plurals.viewer_pages, state.pageCount, listOf(state.pageCount))
    val subtitle = UiText.Resource(R.string.viewer_thumbnails_subtitle, listOf(state.title, subtitleText)).asString()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceVariant)
            .semantics { contentDescription = subtitle }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ThumbnailsTopBar(
                title = stringResource(R.string.viewer_thumbnails_title),
                subtitle = subtitle,
                onBack = { onEvent(ViewerEvent.ThumbnailsClosed) },
                onOrganize = { onEvent(ViewerEvent.ToolSelected(ViewerTool.More)) }
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(ThumbnailConfig.COLUMNS),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = ThumbnailConfig.gridContentPadding(),
                horizontalArrangement = Arrangement.spacedBy(ThumbnailConfig.COLUMN_GAP),
                verticalArrangement = Arrangement.spacedBy(ThumbnailConfig.ROW_GAP)
            ) {
                items(count = state.pageCount, key = { it }) { index ->
                    ThumbnailCell(
                        state = state,
                        index = index,
                        onJump = { onEvent(ViewerEvent.PageJumpRequested(index)) }
                    )
                }
            }
        }
    }
}

/** Top bar of the thumbnails grid. */
@Composable
private fun ThumbnailsTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onOrganize: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    Column(modifier = Modifier.background(colors.background.copy(alpha = 0.9f))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(sizes.viewerTopBar)
                .padding(horizontal = spacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.viewer_cd_close_thumbnails),
                onClick = onBack
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = spacing.xxs)
            ) {
                Text(
                    text = title,
                    style = PaperloomTheme.typography.titleMedium,
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.contentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OrganizeButton(onClick = onOrganize)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(sizes.border)
                .background(colors.outlineSubtle)
        )
    }
}

/** Organize gradient pill on the right of the thumbnails top bar. */
@Composable
private fun OrganizeButton(onClick: () -> Unit) {
    val sizes = PaperloomTheme.sizes
    val shape = PaperloomTheme.radii.pill
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .height(sizes.thumbnailsOrganizePillHeight)
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
            .shadow(PaperloomTheme.elevation.floating, shape)
            .background(PaperloomTheme.gradients.brandVividLinear(), shape)
            .padding(horizontal = sizes.thumbnailsOrganizePillHorizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.viewer_thumbnails_organize),
            style = PaperloomTheme.typography.labelLarge,
            color = PaperloomTheme.colors.onGradient
        )
    }
}

/** One thumbnail cell: page sheet with outline if current, plus page number below. */
@Composable
private fun ThumbnailCell(state: ViewerUiState, index: Int, onJump: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val isCurrent = index == state.currentPage
    val description = stringResource(R.string.viewer_cd_page, index + 1, state.pageCount)
    val interaction = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, role = Role.Button, onClick = onJump)
    ) {
        val thumbWidthPx = with(LocalDensity.current) { maxWidth.toPx().toInt() }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xxs)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isCurrent) {
                            Modifier
                                .padding(sizes.thumbnailsCurrentOffset)
                                .border(
                                    sizes.thumbnailsCurrentBorder,
                                    colors.primary,
                                    RoundedCornerShape(PaperloomTheme.radii.sm)
                                )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                PdfPageImage(
                    model = if (thumbWidthPx > 0) state.pageImage(index, thumbWidthPx) else null,
                    aspectRatio = state.pages[index].aspectRatio,
                    contentDescription = description
                )
            }
            Text(
                text = (index + 1).toString(),
                style = PaperloomTheme.typography.labelMedium,
                color = if (isCurrent) colors.primaryStrong else colors.contentMuted
            )
        }
    }
}

/** Layout metrics of the thumbnails grid. */
private object ThumbnailConfig {
    const val COLUMNS = 3
    val COLUMN_GAP = 14.dp
    val ROW_GAP = 16.dp

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    fun gridContentPadding(): PaddingValues {
        val spacing = PaperloomTheme.spacing
        val bottomInset = androidx.compose.foundation.layout.WindowInsets.navigationBarsIgnoringVisibility
            .asPaddingValues()
            .calculateBottomPadding()
        return PaddingValues(
            top = spacing.md,
            bottom = bottomInset + spacing.lg,
            start = spacing.md,
            end = spacing.md
        )
    }
}
