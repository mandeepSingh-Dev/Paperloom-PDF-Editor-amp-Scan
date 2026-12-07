/**
 * Typed navigation destination shared by Header & footer, Metadata and Bookmarks editor.
 */
package com.paperloom.pdf.feature.tools.pages

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.pages.documentedit.DocumentEditScreen
import kotlinx.serialization.Serializable

/**
 * Configures one document edit tool.
 *
 * @property toolKey identifies the tool.
 * @property documentUri private reference of the picked PDF.
 */
@Serializable
data class DocumentEditRoute(val toolKey: String, val documentUri: String) {
    /** Hides the source URI. */
    override fun toString(): String = "DocumentEditRoute($toolKey)"
}

/**
 * Registers the document edit configure screen.
 *
 * @param motion existing stack transition tokens.
 * @param onBack returns to the picker.
 * @param onStart queues Processing.
 */
fun NavGraphBuilder.documentEditScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<DocumentEditRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        DocumentEditScreen(onBack = onBack, onStart = onStart)
    }
}
