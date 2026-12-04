/**
 * Page thumbnail of a PDF (`core:ui`, component, P4K.3; canvas `Main`, `Files`, `FolderDetail`,
 * `MultiSelect`).
 *
 * Shows the real first-page thumbnail when one is cached; until then (or if loading fails) a
 * drawn placeholder page: paper, one pastel accent line and a few grey text lines, like the
 * canvas. A small red "PDF" tag can sit on the bottom-right corner, half outside the page.
 * Used by file rows, file cards, pickers and tool screens; with a page model (`PdfPageRequest`)
 * it shows any page, e.g. the page grids of Extract and Split (session 8B).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import coil3.compose.AsyncImage
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.absoluteValue

/**
 * PDF page thumbnail with placeholder.
 *
 * @param model what Coil loads: the content URI of a cached page thumbnail (never bytes or
 *   bitmaps, CLAUDE.md), or null to show only the placeholder page.
 * @param modifier size of the page (the tag may draw slightly outside it).
 * @param tintKey any stable value (e.g. the file name) that picks the placeholder's accent
 *   colour, so one file always gets the same colour; null uses the first tint.
 * @param showPdfTag draws the red "PDF" tag on the corner.
 * @param contentScale how the loaded image fills the page: [ContentScale.Crop] (default, file
 *   thumbnails) or [ContentScale.Fit] where the whole page must show (page grids, session 8B).
 */
@Composable
fun PdfThumbnail(
    model: Any?,
    modifier: Modifier = Modifier,
    tintKey: Any? = null,
    showPdfTag: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    val tints = colors.pageTints
    val tint = tints[(tintKey?.hashCode() ?: 0).absoluteValue % tints.size]
    // Outer box is not clipped so the tag can hang over the edge like on the canvas.
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(colors.pagePaper, shape)
                .border(PaperloomTheme.sizes.border, colors.outline, shape)
        ) {
            PlaceholderLines(accent = tint)
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            }
        }
        if (showPdfTag) {
            Text(
                text = stringResource(R.string.badge_pdf),
                style = PaperloomTheme.textStyles.badge,
                color = colors.onGradient,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = spacing.xs, y = spacing.xxs)
                    .background(colors.pdfBadge, RoundedCornerShape(PaperloomTheme.radii.sm / 2))
                    .padding(horizontal = spacing.xxs)
            )
        }
    }
}

/** The drawn page: a short accent line, then grey lines of varying length. */
@Composable
private fun PlaceholderLines(accent: androidx.compose.ui.graphics.Color) {
    val colors = PaperloomTheme.colors
    val line = PaperloomTheme.sizes.pageLineHeight
    val lineShape = RoundedCornerShape(line)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = PaperloomTheme.spacing.xs, vertical = PaperloomTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        Box(
            Modifier
                .fillMaxWidth(Thumb.ACCENT_WIDTH)
                .height(line + line / 2)
                .background(accent, lineShape)
        )
        Thumb.LINE_WIDTHS.forEach { width ->
            Box(
                Modifier
                    .fillMaxWidth(width)
                    .height(line)
                    .background(colors.pageLine, lineShape)
            )
        }
    }
}

/** Placeholder proportions from the canvas. */
private object Thumb {
    const val ACCENT_WIDTH = 0.7f
    val LINE_WIDTHS = listOf(1f, 1f, 0.6f)
}

@PreviewLightDark
@Composable
private fun PdfThumbnailPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(
                modifier = Modifier.padding(PaperloomTheme.spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.lg)
            ) {
                listOf("Invoice.pdf", "Offer.pdf", "Scan.pdf").forEach { name ->
                    PdfThumbnail(
                        model = null,
                        tintKey = name,
                        modifier = Modifier.size(
                            PaperloomTheme.sizes.rowThumbnailWidth,
                            PaperloomTheme.sizes.rowThumbnailHeight
                        )
                    )
                }
            }
        }
    }
}
