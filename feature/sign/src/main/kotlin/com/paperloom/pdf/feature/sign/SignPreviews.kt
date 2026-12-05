/**
 * Light/dark previews of Fill & Sign (`feature:sign`, P12.1): the "Your signatures" sheet body with
 * a saved default signature and a signature on the pad (canvas `Sign`), the same in Manage mode,
 * and the screen behind with the sheet closed. Sample data only.
 * P12.2: the placement dock with a selected signature set to "Apply to all pages", and the
 * placement screen while the document opens.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.SignaturePoint
import com.paperloom.pdf.core.model.signature.SignatureStroke
import com.paperloom.pdf.core.model.signature.StoredSignature
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** A short loop-and-tail scribble in pad pixels (named arguments: detekt MagicNumber). */
private val previewStroke = SignatureStroke(
    listOf(
        SignaturePoint(x = 40f, y = 110f, width = 6f),
        SignaturePoint(x = 90f, y = 40f, width = 4f),
        SignaturePoint(x = 120f, y = 60f, width = 5f),
        SignaturePoint(x = 110f, y = 120f, width = 7f),
        SignaturePoint(x = 160f, y = 90f, width = 5f),
        SignaturePoint(x = 210f, y = 100f, width = 4f),
        SignaturePoint(x = 260f, y = 70f, width = 3f),
        SignaturePoint(x = 320f, y = 95f, width = 5f)
    )
)

/** A saved default signature in black ink. */
private val previewSaved = StoredSignature(
    id = 1L,
    isDefault = true,
    createdMillis = 0L,
    drawing = SignatureDrawing(
        padWidth = 360f,
        padHeight = 170f,
        colorArgb = PaperloomInks.signatureSwatches.first().toArgb(),
        strokes = listOf(previewStroke)
    ),
    imageUri = "file:///preview/sig-1.png"
)

/** The canvas state: one saved signature, selected, and a fresh one on the pad. */
private val previewState = SignUiState(
    signatures = listOf(previewSaved),
    isLoading = false,
    selectedId = previewSaved.id,
    strokes = listOf(previewStroke)
)

@PreviewLightDark
@Composable
private fun SignatureSheetPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            SignatureSheetBody(
                state = previewState,
                onEvent = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.screenHorizontal)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SignatureSheetManagePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            SignatureSheetBody(
                state = previewState.copy(isManaging = true, strokes = emptyList()),
                onEvent = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.screenHorizontal)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SignScreenPreview() {
    PaperloomTheme {
        SignContent(state = previewState.copy(showSheet = false), onEvent = {})
    }
}

/** P12.2: a document with one placed signature, selected and stamped on every page. */
private val previewDoc = SignDocumentState(
    document = PdfDocumentRef(uri = "file:///preview/offer.pdf"),
    isLoading = false,
    placed = listOf(
        PlacedSignature(
            id = 1L,
            pageIndex = 0,
            rect = PageRect(left = 200f, top = 600f, right = 380f, bottom = 660f),
            imageUri = previewSaved.imageUri,
            allPages = true
        )
    ),
    selectedId = 1L
)

@PreviewLightDark
@Composable
private fun SignDockPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surfaceVariant) {
            SignDock(
                doc = previewDoc,
                inkColor = PaperloomInks.signatureSwatches.first(),
                onEvent = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SignPlacementLoadingPreview() {
    PaperloomTheme(reduceMotion = true) {
        SignContent(
            state = previewState.copy(showSheet = false, doc = previewDoc.copy(isLoading = true)),
            onEvent = {}
        )
    }
}
