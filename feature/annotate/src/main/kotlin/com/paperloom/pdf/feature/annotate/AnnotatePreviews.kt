/**
 * Light/dark previews of the Annotate screen (`feature:annotate`, P11.3): a page with a pen
 * stroke, a highlighter line, an ellipse and an arrow (canvas sample, Pen active), Shapes active
 * (shape chips shown), a file that needs a password (error view) and loading. Sample data only.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.domain.annotation.AnnotationEditor
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.InkKind
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRotation
import com.paperloom.pdf.core.model.geometry.PdfRect
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private val previewRef = PdfDocumentRef("content://preview/proposal")

/** One US Letter page (named arguments: detekt MagicNumber). */
private val previewPage = AnnotatePage(
    size = PageSize(widthPt = 612f, heightPt = 792f),
    geometry = PageGeometry(
        cropBox = PdfRect(left = 0f, bottom = 0f, right = 612f, top = 792f),
        rotation = PageRotation.None
    )
)

/** The canvas sample: a violet loop, an amber highlight, a coral arrow. */
private fun previewEditor(): AnnotationEditor = AnnotationEditor()
    .add { id ->
        Annotation.Ink(
            id = id,
            pageIndex = 0,
            colorArgb = PaperloomInks.swatches[InkColor.Violet.ordinal].toArgb(),
            kind = InkKind.Pen,
            strokes = listOf(
                listOf(
                    PagePoint(x = 380f, y = 300f),
                    PagePoint(x = 440f, y = 260f),
                    PagePoint(x = 520f, y = 280f),
                    PagePoint(x = 540f, y = 330f),
                    PagePoint(x = 470f, y = 360f),
                    PagePoint(x = 390f, y = 340f)
                )
            ),
            widthPt = 3f
        )
    }
    .add { id ->
        Annotation.Ink(
            id = id,
            pageIndex = 0,
            colorArgb = PaperloomInks.swatches[InkColor.Amber.ordinal].toArgb(),
            kind = InkKind.Highlighter,
            strokes = listOf(listOf(PagePoint(x = 60f, y = 180f), PagePoint(x = 420f, y = 180f))),
            widthPt = 12f,
            opacity = PaperloomInks.HIGHLIGHTER_OPACITY
        )
    }
    .add { id ->
        Annotation.Shape(
            id = id,
            pageIndex = 0,
            colorArgb = PaperloomInks.swatches[InkColor.Coral.ordinal].toArgb(),
            kind = ShapeKind.Arrow,
            start = PagePoint(x = 70f, y = 520f),
            end = PagePoint(x = 230f, y = 520f),
            widthPt = 3f
        )
    }

/** A loaded state with the sample annotations. */
private fun previewState(tool: AnnotateTool = AnnotateTool.Pen) = AnnotateUiState(
    document = previewRef,
    pages = listOf(previewPage, previewPage),
    isLoading = false,
    editor = previewEditor(),
    tool = tool,
    shape = ShapeChoice.Ellipse
)

/** Wraps the Annotate layout in the theme. */
@Composable
private fun AnnotatePreview(state: AnnotateUiState) {
    PaperloomTheme { AnnotateContent(state = state, onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun AnnotatePenPreview() {
    AnnotatePreview(previewState())
}

@PreviewLightDark
@Composable
private fun AnnotateShapesPreview() {
    AnnotatePreview(previewState(tool = AnnotateTool.Shapes))
}

@PreviewLightDark
@Composable
private fun AnnotateErrorPreview() {
    AnnotatePreview(
        AnnotateUiState(document = previewRef, isLoading = false, error = AppError.PasswordRequired().toUiMessage())
    )
}

@PreviewLightDark
@Composable
private fun AnnotateLoadingPreview() {
    AnnotatePreview(AnnotateUiState(document = previewRef))
}
