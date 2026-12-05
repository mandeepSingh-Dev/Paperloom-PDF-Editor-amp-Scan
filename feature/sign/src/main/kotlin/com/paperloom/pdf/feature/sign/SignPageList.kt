/**
 * Fill & Sign's page list (`feature:sign`, P12.2 signature placement).
 *
 * Every page is a kit `PdfPageImage` in a `LazyColumn` (only visible pages render), laid out from
 * its rendered size, with a `PlacementLayer` on top. One finger scrolls the list unless it lands on
 * a signature. There is no page zoom on this screen: the canvas uses the pinch to resize the
 * signature instead. The page most in view is reported, so a new signature is dropped there.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Scrollable list of every page with its placed signatures.
 *
 * @param doc the open document and its placed signatures.
 * @param onEvent receives placement events and the page in view.
 * @param contentPadding room above the first page and below the last (the dock floats there).
 * @param modifier size and position.
 */
@Composable
internal fun SignPageList(
    doc: SignDocumentState,
    onEvent: (SignEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val listState = rememberLazyListState()
    var widthPx by remember { mutableIntStateOf(0) }
    val currentOnEvent by rememberUpdatedState(onEvent)
    LaunchedEffect(listState) {
        snapshotFlow { listState.mostVisibleIndex() }
            .distinctUntilChanged()
            .collect { currentOnEvent(SignPlaceEvent.PageVisible(it)) }
    }
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { widthPx = it.width },
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        items(count = doc.pages.size, key = { it }) { index ->
            val page = doc.pages[index]
            Box(modifier = Modifier.padding(horizontal = spacing.md)) {
                PdfPageImage(
                    model = if (widthPx > 0) doc.pageImage(index, widthPx) else null,
                    aspectRatio = page.size.aspectRatio,
                    contentDescription = stringResource(R.string.sign_cd_page, index + 1, doc.pages.size)
                )
                PlacementLayer(
                    geometry = page.geometry,
                    placed = doc.placed.filter { it.isOn(index) },
                    selectedId = doc.selectedId,
                    onEvent = onEvent,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

/** The index of the item with the most visible pixels (the first visible one before layout). */
private fun LazyListState.mostVisibleIndex(): Int {
    val info = layoutInfo
    val top = info.viewportStartOffset
    val bottom = info.viewportEndOffset
    return info.visibleItemsInfo
        .maxByOrNull { item -> min(item.offset + item.size, bottom) - max(item.offset, top) }
        ?.index ?: firstVisibleItemIndex
}
