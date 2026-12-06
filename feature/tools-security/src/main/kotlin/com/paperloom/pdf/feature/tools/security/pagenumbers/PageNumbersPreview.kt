/**
 * Side-by-side previews of real PDF pages in feature:tools-security (P12.5).
 */
package com.paperloom.pdf.feature.tools.security.pagenumbers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.model.tool.PageNumberPosition
import com.paperloom.pdf.core.model.tool.PageNumbering
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.security.R

private const val PAGES_PER_SPREAD = 2
private const val RENDER_WIDTH_PX = 528
// Match the existing PdfPageImage limits so its drawing never falls outside the overlay bounds.
private const val MIN_ASPECT = 0.125f
private const val MAX_ASPECT = 8f

/**
 * Swipeable page spreads with live stamps from the same formatting rules as the PDF processor.
 *
 * @param state the open document and its numbering settings.
 * @param modifier positions the pager.
 */
@Composable
internal fun PageNumbersPreview(state: PageNumbersUiState, modifier: Modifier = Modifier) {
    val count = state.pages.size
    val pager = rememberPagerState { (count - 1) / PAGES_PER_SPREAD + 1 }
    HorizontalPager(
        state = pager,
        modifier = modifier.fillMaxWidth().height(PaperloomTheme.sizes.pageNumbersPreviewHeight),
        pageSpacing = PaperloomTheme.spacing.md
    ) { spread ->
        val first = spread * PAGES_PER_SPREAD
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in first until minOf(first + PAGES_PER_SPREAD, count)) {
                NumberedPage(state, index, Modifier.weight(1f, fill = false))
            }
        }
    }
}

@Composable
private fun NumberedPage(state: PageNumbersUiState, index: Int, modifier: Modifier = Modifier) {
    val count = state.pages.size
    val aspect = state.pages[index].aspectRatio.coerceIn(MIN_ASPECT, MAX_ASPECT)
    val label = state.options.label(index, count)
    val sizes = PaperloomTheme.sizes
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, sizes.pageNumbersPreviewWidth, sizes.pageNumbersPreviewHeight * aspect)
        Box(Modifier.width(width).aspectRatio(aspect).clipToBounds()) {
            PdfPageImage(
                model = PdfPageRequest(state.ref, index, RENDER_WIDTH_PX),
                aspectRatio = aspect,
                contentDescription = stringResource(R.string.page_numbers_preview_page, index + 1, count),
                modifier = Modifier.matchParentSize()
            )
            if (label != null) {
                val shortSide = minOf(width, width / aspect)
                val inset = shortSide * PageNumbering.INSET
                Text(
                    text = label,
                    color = PaperloomTheme.inks.pageNumbers,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = with(LocalDensity.current) { (shortSide * PageNumbering.TEXT_SIZE).toSp() },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.align(state.options.position.alignment()).padding(inset)
                )
            }
        }
    }
}

private fun PageNumberPosition.alignment(): Alignment = when (this) {
    PageNumberPosition.TopLeft -> AbsoluteAlignment.TopLeft
    PageNumberPosition.TopCentre -> Alignment.TopCenter
    PageNumberPosition.TopRight -> AbsoluteAlignment.TopRight
    PageNumberPosition.BottomLeft -> AbsoluteAlignment.BottomLeft
    PageNumberPosition.BottomCentre -> Alignment.BottomCenter
    PageNumberPosition.BottomRight -> AbsoluteAlignment.BottomRight
}
