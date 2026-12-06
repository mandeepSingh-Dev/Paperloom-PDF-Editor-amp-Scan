/**
 * OCR configure route (feature:tools-create, P15.1). Passes the selected document and options to Processing.
 */
package com.paperloom.pdf.feature.tools.create

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.create.ocr.OcrScreen
import kotlinx.serialization.Serializable

/** Make Searchable for the selected [documentUri]. */
@Serializable
data class OcrRoute(val documentUri: String) {
    /** Omits the document URI. */
    override fun toString(): String = "OcrRoute(<redacted>)"
}

/** Opens Make Searchable for [document]. */
fun NavController.navigateToOcr(document: PdfDocumentRef) {
    navigate(OcrRoute(document.uri)) { launchSingleTop = true }
}

/** @return true when the OCR configure route was removed from this flow. */
fun NavController.popOcrFlow(): Boolean = popBackStack<OcrRoute>(inclusive = true)

/**
 * Registers Make Searchable with the normal navigation transitions.
 *
 * @param motion shared screen transition settings.
 * @param onBack closes configuration.
 * @param onStart starts the background OCR job.
 */
fun NavGraphBuilder.ocrScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<OcrRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        OcrScreen(onBack = onBack, onStart = onStart)
    }
}
