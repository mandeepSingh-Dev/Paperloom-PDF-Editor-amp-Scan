/**
 * Navigation entry of the Annotate screen (`feature:annotate`, P11.3, navigation conventions from
 * P2.3).
 *
 * The feature owns its route. `:app` adds the destination with [annotateScreen] and opens it with
 * [navigateToAnnotate] from the viewer's Annotate dock button, the Files actions sheet and the
 * Tools hub (after the file picker) — features can't navigate to each other (ADR-005). Only the
 * document URI and, for a protected file opened in the viewer, a `ToolSecretStore` handle travel
 * in the route; never the password, bytes or bitmaps (ADR-010, CLAUDE.md).
 */
package com.paperloom.pdf.feature.annotate

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.serialization.Serializable

/**
 * The Annotate screen for one document.
 *
 * @property documentUri the PDF's `content://` or `file://` URI (`PdfDocumentRef.uri`). Never
 *   logged (ADR-007).
 * @property passwordId a `ToolSecretStore` id holding the password that opened the file in the
 *   viewer, or null (unprotected, or opened from Files / Tools: the remembered password is tried).
 * @property highlightPage initial page for a Viewer highlight.
 * @property highlightBounds normalized line geometry, without document text.
 */
@Serializable
data class AnnotateRoute(
    val documentUri: String,
    val passwordId: String? = null,
    val highlightPage: Int = 0,
    val highlightBounds: String? = null
) {
    /** Hides the URI and the handle (ADR-007). */
    override fun toString(): String = "AnnotateRoute(<redacted>)"
}

/**
 * Pushes the Annotate screen for [document] on top of the current stack.
 *
 * @param passwordId see [AnnotateRoute.passwordId].
 */
fun NavController.navigateToAnnotate(document: PdfDocumentRef, passwordId: String? = null) {
    navigate(AnnotateRoute(document.uri, passwordId)) { launchSingleTop = true }
}

/**
 * Opens the annotation editor at [pageIndex] of [document] with a Highlight of [lines].
 * @param passwordId optional in-memory password handle.
 */
fun NavController.navigateToTextHighlight(
    document: PdfDocumentRef,
    passwordId: String?,
    pageIndex: Int,
    lines: List<NormalizedRect>
) {
    val bounds = lines.joinToString(";") { "${it.left},${it.top},${it.right},${it.bottom}" }
    navigate(AnnotateRoute(document.uri, passwordId, pageIndex, bounds)) { launchSingleTop = true }
}

/**
 * Adds the Annotate destination. It slides in and out like every stack screen and draws edge to
 * edge (no bottom bar).
 *
 * @param motion the theme's motion values (read in the NavHost's composition).
 * @param onClose leaves the screen (pops it), after the discard question when there are drawings.
 */
fun NavGraphBuilder.annotateScreen(motion: PaperloomMotion, onClose: () -> Unit) {
    composable<AnnotateRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        AnnotateScreen(onClose = onClose)
    }
}
