/**
 * Navigation entry of the viewer (`feature:viewer`, P6.1, navigation conventions from P2.3).
 *
 * The feature owns its route. `:app` adds the destination with [viewerScreen] and opens it with
 * [navigateToViewer] when Files or Home report a tap (features can't navigate to each other,
 * ADR-005). Only the document URI travels in the route, never bytes or bitmaps. P6.2 ("Open PDF"
 * from other apps) will enter through the same route.
 */
package com.paperloom.pdf.feature.viewer

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.serialization.Serializable

/**
 * The viewer, showing one document.
 *
 * @property documentUri the PDF's `content://` or `file://` URI (`PdfDocumentRef.uri`). Never
 *   logged (ADR-007).
 * @property pageIndex zero-based destination of a text result, or a negative value to restore the reading position.
 */
@Serializable
data class ViewerRoute(val documentUri: String, val pageIndex: Int = NO_DESTINATION_PAGE) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "ViewerRoute(<redacted>)"
}

/** Pushes the viewer for [document], optionally starting at [pageIndex]. */
fun NavController.navigateToViewer(document: PdfDocumentRef, pageIndex: Int? = null) {
    navigate(ViewerRoute(document.uri, pageIndex ?: NO_DESTINATION_PAGE)) { launchSingleTop = true }
}

/**
 * Adds the viewer destination. It slides in and out like every stack screen.
 *
 * @param motion the theme's motion values (read in the NavHost's composition).
 * @param onErrorShown receives a displayed document error code.
 * @param onBack leaves the viewer (pops it).
 * @param onAnnotate opens the document in Annotate (P11.3; `:app` pushes `feature:annotate`'s
 *   route, since features can't navigate to each other); the second argument is a
 *   `ToolSecretStore` password handle or null.
 * @param onSign opens the document in Fill & Sign (P12.2; `:app` pushes `feature:sign`'s route);
 *   arguments as [onAnnotate].
 * @param onOcr opens Make Searchable for the viewer document.
 * @param onHighlightSelection opens Annotate with a selected range.
 */
fun NavGraphBuilder.viewerScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onAnnotate: (PdfDocumentRef, String?) -> Unit = { _, _ -> },
    onSign: (PdfDocumentRef, String?) -> Unit = { _, _ -> },
    onOcr: (PdfDocumentRef) -> Unit = {},
    onHighlightSelection: (PdfDocumentRef, ViewerEffect.HighlightSelection) -> Unit = { _, _ -> },
    onMoreTool: (ToolId, PdfDocumentRef) -> Unit = { _, _ -> },
    onTranslateSelection: (String) -> Unit = {},
    onErrorShown: (ErrorCode) -> Unit = {}
) {
    composable<ViewerRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ViewerScreen(
            onBack = onBack,
            onAnnotate = onAnnotate,
            onSign = onSign,
            onOcr = onOcr,
            onHighlightSelection = onHighlightSelection,
            onMoreTool = onMoreTool,
            onTranslateSelection = onTranslateSelection,
            onErrorShown = onErrorShown
        )
    }
}

private const val NO_DESTINATION_PAGE = -1
