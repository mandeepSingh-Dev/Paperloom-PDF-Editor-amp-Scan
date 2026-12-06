/**
 * The viewer's floating controls (`feature:viewer`, P6.1, canvas `Viewer`).
 *
 * - [ViewerTopBar]: translucent bar with back, file name, "3 pages · 2.4 MB", Search, Bookmark
 *   and More.
 * - [ViewerDock]: dark rounded dock with Pages, Outline, Annotate (gradient pill), Sign, Reader.
 * - [PageIndicator]: the "1 / 3" pill above the dock.
 * - [FastScrollHandle]: thumb on the right edge; dragging it jumps through the pages and shows a
 *   "Page 4" bubble.
 *
 * All of them hide together when the user taps the pages (immersive mode, `ViewerScreen`). They
 * are viewer-only, so they live here rather than in `core:ui`; buttons reuse `AppIconButton`.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R as UiR
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ReaderColors
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Top bar.
 *
 * @param title file name; one line, ellipsized.
 * @param subtitle "3 pages · 2.4 MB", or null (loading, error).
 * @param onBack the back arrow.
 * @param onTool Search / Bookmark / More; null hides them (loading, error).
 * @param modifier position; the bar pads itself below the status bar.
 * @param readerColors optional reader colours for the active PDF mode.
 * @param currentPageBookmarked shows the filled bookmark for the current page.
 */
@Composable
internal fun ViewerTopBar(
    title: String,
    subtitle: UiText?,
    onBack: () -> Unit,
    onTool: ((ViewerTool) -> Unit)?,
    modifier: Modifier = Modifier,
    readerColors: ReaderColors? = null,
    currentPageBookmarked: Boolean = false,
    showMore: Boolean = false,
    onMoreEvent: (ViewerEvent) -> Unit = {}
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val background = readerColors?.stage ?: colors.background
    val ink = readerColors?.chrome ?: colors.content
    Column(modifier = modifier.background(background.copy(alpha = ChromeAlpha.TOP_BAR))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(PaperloomTheme.sizes.viewerTopBar)
                .padding(horizontal = spacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_arrow_back),
                contentDescription = stringResource(UiR.string.cd_navigate_back),
                onClick = onBack,
                tint = ink
            )
            TitleBlock(
                title = title,
                subtitle = subtitle,
                modifier = Modifier.weight(1f),
                readerColors = readerColors
            )
            if (onTool != null) {
                ViewerTool.entries.filterNot { it.inDock }.forEach { tool ->
                    val saved = tool == ViewerTool.Bookmark && currentPageBookmarked
                    val icon = if (saved) R.drawable.ic_viewer_bookmark_saved else tool.icon
                    val label = if (saved) R.string.viewer_cd_bookmark_saved else tool.label
                    Box {
                        AppIconButton(
                            icon = painterResource(icon),
                            contentDescription = stringResource(label),
                            onClick = { onTool(tool) },
                            tint = ink
                        )
                        if (tool == ViewerTool.More && showMore) ViewerMoreMenu(currentPageBookmarked, onMoreEvent)
                    }
                }
            }
        }
        // Hairline under the bar, as on the canvas.
        Box(
            Modifier
                .fillMaxWidth()
                .height(PaperloomTheme.sizes.border)
                .background(colors.outlineSubtle)
        )
    }
}

/** File name over "3 pages · 2.4 MB", both one line. */
@Composable
private fun TitleBlock(
    title: String,
    subtitle: UiText?,
    modifier: Modifier = Modifier,
    readerColors: ReaderColors? = null
) {
    val colors = PaperloomTheme.colors
    Column(modifier = modifier) {
        Text(
            text = title,
            style = PaperloomTheme.typography.titleSmall,
            color = readerColors?.chrome ?: colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        subtitle?.let { text ->
            Text(
                text = text.asString(),
                style = PaperloomTheme.typography.bodySmall,
                color = readerColors?.chrome ?: colors.contentMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * The floating tool dock.
 *
 * @param onTool receives the tapped dock item.
 * @param modifier position and outer padding (the caller adds the navigation-bar inset).
 */
@Composable
internal fun ViewerDock(onTool: (ViewerTool) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.hero)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PaperloomTheme.sizes.viewerDock)
            .shadow(PaperloomTheme.elevation.modal, shape)
            .background(colors.inverseSurface.copy(alpha = ChromeAlpha.DOCK), shape)
            .padding(horizontal = PaperloomTheme.spacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ViewerTool.entries.filter { it.inDock }.forEach { tool ->
            DockItem(tool = tool, onClick = { onTool(tool) }, modifier = Modifier.weight(1f))
        }
    }
}

/** One dock item: icon pill (gradient for Annotate, the featured tool) and label. */
@Composable
private fun DockItem(tool: ViewerTool, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val featured = tool == ViewerTool.Annotate
    val interaction = remember { MutableInteractionSource() }
    val pillShape = RoundedCornerShape(PaperloomTheme.radii.md)
    Column(
        modifier = modifier
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
            .padding(vertical = PaperloomTheme.spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        Box(
            modifier = Modifier
                .size(sizes.viewerDockPillWidth, sizes.viewerDockPillHeight)
                .then(
                    if (featured) {
                        Modifier
                            .shadow(PaperloomTheme.elevation.floating, pillShape)
                            .background(PaperloomTheme.gradients.brandVividLinear(), pillShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(tool.icon),
                // The label below says what it is.
                contentDescription = null,
                tint = if (featured) colors.onGradient else colors.onInverseSurface,
                modifier = Modifier.size(sizes.iconSm + PaperloomTheme.spacing.xxs)
            )
        }
        Text(
            text = stringResource(tool.label),
            style = PaperloomTheme.textStyles.navLabel,
            color = colors.onInverseSurface,
            maxLines = 1
        )
    }
}

/**
 * "1 / 3" pill.
 *
 * @param page 1-based current page.
 * @param count page count.
 */
@Composable
internal fun PageIndicator(page: Int, count: Int, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    Box(
        modifier = modifier
            .height(PaperloomTheme.sizes.pageIndicatorHeight)
            .background(colors.inverseSurface.copy(alpha = ChromeAlpha.PILL), PaperloomTheme.radii.pill)
            .padding(horizontal = PaperloomTheme.spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.viewer_page_indicator, page, count),
            style = PaperloomTheme.typography.labelLarge,
            color = colors.onInverseSurface
        )
    }
}

/**
 * Fast-scroll thumb on the right edge. Its position follows the list; dragging it scrolls
 * straight to the matching page and shows a "Page N" bubble beside it.
 *
 * @param listState the page list's state.
 * @param pageCount number of pages (the handle is pointless below 2; the caller hides it).
 * @param modifier the track area: fill the height between the bars.
 */
@Composable
internal fun FastScrollHandle(listState: LazyListState, pageCount: Int, modifier: Modifier = Modifier) {
    val sizes = PaperloomTheme.sizes
    val scope = rememberCoroutineScope()
    val thumbPx = with(LocalDensity.current) { sizes.fastScrollThumbHeight.toPx() }
    var trackPx by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val listFraction by remember(listState, pageCount) { derivedStateOf { scrollFraction(listState, pageCount) } }
    val travel = (trackPx - thumbPx).coerceAtLeast(0f)
    val dragState = rememberDraggableState { delta ->
        if (travel > 0f) {
            dragFraction = (dragFraction + delta / travel).coerceIn(0f, 1f)
            // Each call cancels the previous scroll, so only the latest target wins.
            scope.launch { listState.scrollToItem((dragFraction * (pageCount - 1)).roundToInt()) }
        }
    }
    val fraction = if (dragging) dragFraction else listFraction
    Box(modifier = modifier.onSizeChanged { trackPx = it.height }) {
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, (fraction * travel).roundToInt()) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dragging) PageBubble(page = (dragFraction * (pageCount - 1)).roundToInt() + 1)
            // 48 dp wide touch area around the thin visible thumb.
            Box(
                modifier = Modifier
                    .size(PaperloomTheme.spacing.minTouchTarget, sizes.fastScrollThumbHeight)
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        onDragStarted = {
                            dragFraction = listFraction
                            dragging = true
                        },
                        onDragStopped = { dragging = false }
                    ),
                contentAlignment = Alignment.Center
            ) {
                FastScrollThumb()
            }
        }
    }
}

/** The thin visible thumb, with its accessibility label. */
@Composable
private fun FastScrollThumb() {
    val label = stringResource(R.string.viewer_cd_fast_scroll)
    Box(
        Modifier
            .size(PaperloomTheme.sizes.fastScrollThumbWidth, PaperloomTheme.sizes.fastScrollThumbHeight)
            .background(PaperloomTheme.colors.content.copy(alpha = ChromeAlpha.THUMB), PaperloomTheme.radii.pill)
            .semantics { contentDescription = label }
    )
}

/** "Page 4" bubble shown beside the thumb while dragging. */
@Composable
private fun PageBubble(page: Int) {
    val colors = PaperloomTheme.colors
    Box(
        modifier = Modifier
            .height(PaperloomTheme.sizes.pageIndicatorHeight)
            .background(colors.inverseSurface, RoundedCornerShape(PaperloomTheme.radii.md))
            .padding(horizontal = PaperloomTheme.spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.viewer_page_bubble, page),
            style = PaperloomTheme.typography.labelLarge,
            color = colors.onInverseSurface
        )
    }
}

/**
 * How far through the document the list is, 0–1: first visible page plus the scrolled part of it,
 * over the last page index; 1 once the list can't scroll further (the last page may never be the
 * first visible one).
 */
private fun scrollFraction(state: LazyListState, pageCount: Int): Float {
    val first = state.layoutInfo.visibleItemsInfo.firstOrNull()
    return when {
        pageCount <= 1 || first == null -> 0f
        !state.canScrollForward -> 1f
        else -> {
            val within = if (first.size > 0) state.firstVisibleItemScrollOffset.toFloat() / first.size else 0f
            ((state.firstVisibleItemIndex + within) / (pageCount - 1)).coerceIn(0f, 1f)
        }
    }
}

/** Translucency of the floating controls (canvas: 82 %, 90 % and 78 % opaque). */
private object ChromeAlpha {
    const val TOP_BAR = 0.9f
    const val DOCK = 0.92f
    const val PILL = 0.8f
    const val THUMB = 0.3f
}
