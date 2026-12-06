/**
 * Type-safe configure destination for Page Numbers in feature:tools-security (P12.5).
 */
package com.paperloom.pdf.feature.tools.security

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.security.pagenumbers.PageNumbersScreen
import kotlinx.serialization.Serializable

/**
 * The PageNumbers configure screen (P12.5, session 12E).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class PageNumbersRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "PageNumbersRoute(<redacted>)"
}

/**
 * Adds the PageNumbers destination (P12.5; slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onStart "Add page numbers": `:app` starts Processing with the file and the [ToolOptions.PageNumbers].
 */
fun NavGraphBuilder.pageNumbersScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<PageNumbersRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        PageNumbersScreen(onBack = onBack, onStart = onStart)
    }
}
