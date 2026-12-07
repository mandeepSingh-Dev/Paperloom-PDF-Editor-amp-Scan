/**
 * Typed configure destination shared by the Crop and Resize tools.
 */
package com.paperloom.pdf.feature.tools.pages

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.pages.sizing.PageSizingScreen
import kotlinx.serialization.Serializable

/**
 * Configure Crop or Resize for one file.
 *
 * @property toolKey the selected tool key.
 * @property documentUri the private PDF reference.
 */
@Serializable
data class PageSizingRoute(val toolKey: String, val documentUri: String) {
    /** Keeps the source URI out of diagnostics. */
    override fun toString(): String = "PageSizingRoute($toolKey)"
}

/**
 * Registers the sizing configuration with the app's common tool flow.
 *
 * @param motion navigation transition tokens.
 * @param onBack returns to the file picker.
 * @param onStart starts Processing with the chosen tool options.
 */
fun NavGraphBuilder.pageSizingScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<PageSizingRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        PageSizingScreen(onBack = onBack, onStart = onStart)
    }
}
