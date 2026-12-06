/**
 * Sentence highlight drawn in the Viewer page coordinate system (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Draws the spoken sentence [bounds]. The [modifier] must match the PDF page image. */
@Composable
internal fun SpeechHighlight(bounds: List<NormalizedRect>, modifier: Modifier = Modifier) {
    val color = PaperloomTheme.colors.primary
    val border = PaperloomTheme.sizes.border
    Canvas(modifier) {
        bounds.forEach { rect ->
            val start = Offset(rect.left * size.width, rect.top * size.height)
            val extent = Size((rect.right - rect.left) * size.width, (rect.bottom - rect.top) * size.height)
            drawRect(color.copy(alpha = HighlightLook.FILL), start, extent)
            drawRect(color.copy(alpha = HighlightLook.OUTLINE), start, extent, style = Stroke(border.toPx()))
        }
    }
}

private object HighlightLook {
    const val FILL = 0.18f
    const val OUTLINE = 0.55f
}
