/**
 * The Watermark screen's live preview (`feature:tools-security`, P12.4, session 12D, canvas `Watermark`).
 *
 * The file's real pages (kit `PdfPageImage`, rendered through the render session `WatermarkViewModel` holds open)
 * in a horizontal pager, each with the watermark drawn on top exactly where the saved file will get it: sizes and
 * centres come from `core:model` `WatermarkLayout`, the code `core:pdf` `WatermarkStamp` uses, here in pixels of
 * the shown page. Text is drawn in the system sans-serif bold (close to the PDF's Helvetica-Bold, so the measured
 * width matches); a picture uses kit `PhotoView` inside a square of the picture's long side, which shrinks to the
 * picture's shape once loaded. "Behind page content" can't be shown on a page image, so the preview draws the mark
 * on top either way (on white paper it looks the same).
 */
package com.paperloom.pdf.feature.tools.security.watermark

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.model.tool.WatermarkLayout
import com.paperloom.pdf.core.model.tool.WatermarkPoint
import com.paperloom.pdf.core.model.tool.WatermarkSize
import com.paperloom.pdf.core.ui.component.PhotoView
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.security.R
import kotlin.math.roundToInt

/** Width the preview pages are rendered at (sharp on a ~200 dp wide page at xxxhdpi). */
private const val PREVIEW_WIDTH_PX = 720

/** Text size used once to measure the watermark's width per unit of size. */
private const val REFERENCE_SP = 100f

/** The PDF writes Helvetica-Bold; the system sans-serif bold has nearly the same widths. */
private val MarkTextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)

/**
 * The swipeable preview pages.
 *
 * @param state the screen state (pages, choices).
 * @param markText the words to draw for a text watermark (the chosen preset's or the user's own).
 * @param pagerState the pager, hoisted so the title bar can say "Page 1 of 8".
 * @param modifier position; the pager is [PaperloomTheme.sizes] `watermarkPreviewHeight` tall.
 */
@Composable
internal fun WatermarkPreview(
    state: WatermarkUiState,
    markText: String,
    pagerState: PagerState,
    modifier: Modifier = Modifier
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxWidth()
            .height(PaperloomTheme.sizes.watermarkPreviewHeight),
        pageSpacing = PaperloomTheme.spacing.md
    ) { index ->
        val size = state.pageSizes[index]
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(size.aspectRatio, matchHeightConstraintsFirst = true)
            ) {
                PdfPageImage(
                    model = PdfPageRequest(state.ref, index, PREVIEW_WIDTH_PX),
                    aspectRatio = size.aspectRatio,
                    contentDescription = stringResource(
                        R.string.watermark_page_description,
                        index + 1,
                        state.pageCount
                    ),
                    modifier = Modifier.fillMaxSize()
                )
                WatermarkMarks(state = state, markText = markText, modifier = Modifier.matchParentSize())
            }
        }
    }
}

/**
 * Every copy of the watermark on one preview page, placed by [WatermarkLayout] in this page's pixels.
 *
 * Nothing is drawn while Image is chosen and no picture is picked yet.
 */
@Composable
private fun WatermarkMarks(state: WatermarkUiState, markText: String, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    // Width of the text at size 1, measured once per text (the PDF side uses the font's widths the same way).
    val widthPerUnit = remember(markText, density) {
        val reference = with(density) { REFERENCE_SP.sp.toPx() }
        val measured = measurer.measure(markText, MarkTextStyle.copy(fontSize = REFERENCE_SP.sp), maxLines = 1)
        measured.size.width / reference
    }
    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val page = WatermarkSize(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val image = state.previewImage
        val textSize = WatermarkLayout.textSize(page, widthPerUnit)
        // A picture's real shape is known only once PhotoView has loaded it: place a square of its long side.
        val mark = if (image != null) {
            WatermarkLayout.imageSize(page, 1f)
        } else {
            WatermarkSize(widthPerUnit * textSize, textSize)
        }
        val centres = remember(page, mark, state.position, state.angle, state.tile) {
            WatermarkLayout.centres(page, mark, state.position, state.angle, state.tile)
        }
        val showText = state.kind == WatermarkKind.Text && markText.isNotBlank()
        centres.forEach { centre ->
            val placed = Modifier
                .centredAt(centre)
                .rotate(state.angle.toFloat())
                .alpha(state.opacity)
            if (image != null) {
                val side = with(density) { mark.width.toDp() }
                PhotoView(
                    model = image,
                    contentDescription = null,
                    modifier = placed.sizeIn(maxWidth = side, maxHeight = side)
                )
            } else if (showText) {
                Text(
                    text = markText,
                    style = MarkTextStyle.copy(fontSize = with(density) { textSize.toSp() }),
                    color = PaperloomTheme.inks.watermark,
                    maxLines = 1,
                    softWrap = false,
                    modifier = placed
                )
            }
        }
    }
}

/**
 * Fills the parent and draws the content (measured without limits) centred on [point], in the parent's pixels.
 * Filling the parent keeps the reported size inside the parent's constraints, so Compose never re-centres it.
 */
private fun Modifier.centredAt(point: WatermarkPoint): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(
            (point.x - placeable.width / 2f).roundToInt(),
            (point.y - placeable.height / 2f).roundToInt()
        )
    }
}
