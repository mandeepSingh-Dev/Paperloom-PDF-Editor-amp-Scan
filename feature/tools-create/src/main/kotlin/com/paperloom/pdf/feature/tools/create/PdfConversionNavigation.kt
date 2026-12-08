/**
 * Configure and Result navigation for PDF to images and PDF to text.
 */
package com.paperloom.pdf.feature.tools.create

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImageExportTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.create.conversion.ConversionResultScreen
import com.paperloom.pdf.feature.tools.create.conversion.PdfImagesScreen
import kotlinx.serialization.Serializable

/**
 * Image conversion configuration for one PDF.
 *
 * @property sourceUri private input URI.
 */
@Serializable
data class PdfImagesRoute(val sourceUri: String) {
    /** Keeps the source out of diagnostic strings. */
    override fun toString(): String = "PdfImagesRoute(<redacted>)"
}

/**
 * Result for one conversion.
 *
 * @property toolKey identifies text or image conversion.
 * @property outputs the archive or plain/marked text pair.
 * @property destination preferred image export target, when applicable.
 */
@Serializable
data class PdfConversionResultRoute(
    val toolKey: String,
    val outputs: List<String>,
    val destination: String = ImageExportTarget.Zip.name
) {
    /** Keeps the result paths out of diagnostic strings. */
    override fun toString(): String = "PdfConversionResultRoute($toolKey, ${outputs.size} outputs)"
}

/** Opens image settings for [ref]. */
fun NavController.navigateToPdfImages(ref: PdfDocumentRef) = navigate(PdfImagesRoute(ref.uri))

/** Pops image configuration when it was reached outside the picker flow. */
fun NavController.popPdfImagesFlow(): Boolean = popBackStack<PdfImagesRoute>(inclusive = true)

/** Opens the specialized result for [tool], with [outputs] and the selected [destination]. */
fun NavController.navigateToPdfConversionResult(
    tool: ToolId,
    outputs: List<PdfDocumentRef>,
    destination: ImageExportTarget
) = navigate(PdfConversionResultRoute(tool.key, outputs.map { it.uri }, destination.name)) { launchSingleTop = true }

/**
 * Registers the image settings and conversion results.
 *
 * @param motion navigation transitions.
 * @param onBack leaves either configure or result.
 * @param onStart queues image Processing.
 * @param resultAd app-owned placement above successful conversion actions.
 */
fun NavGraphBuilder.pdfConversionScreens(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    resultAd: @Composable () -> Unit = {}
) {
    composable<PdfImagesRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        PdfImagesScreen(onBack = onBack, onStart = onStart)
    }
    composable<PdfConversionResultRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ConversionResultScreen(onBack = onBack, resultAd = resultAd)
    }
}
