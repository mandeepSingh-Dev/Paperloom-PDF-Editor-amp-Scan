/** Route and destination registration for the four Phase 18 Batch B tools. */
package com.paperloom.pdf.batch

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.paperloom.pdf.core.domain.billing.ProEntitlement
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.navigation.ToolStart
import com.paperloom.pdf.navigation.openProPaywall
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

/** One selected input, shared by Batch B's configure and read-only tools. */
@Serializable
internal data class BatchBRoute(val toolKey: String, val uri: String) {
    override fun toString(): String = "BatchBRoute($toolKey, <redacted>)"
}

/** Registers tool screens and preserves the existing Pro restriction for OCR. */
internal fun NavGraphBuilder.batchBDestinations(
    navController: NavHostController,
    start: ToolStart,
    entitlement: StateFlow<ProEntitlement>
) {
    composable<BatchBRoute> { entry ->
        val route = entry.toRoute<BatchBRoute>()
        val ref = PdfDocumentRef(route.uri)
        val back: () -> Unit = { navController.popBackStack() }
        val tool = BATCH_B_TOOLS.firstOrNull { it.key == route.toolKey } ?: return@composable
        when (tool) {
            ToolId.ExtractImages -> ExtractImagesScreen(ref, back, onStart = { start(tool, listOf(ref), it) })
            ToolId.Grayscale -> GrayscaleScreen(
                ref, back, entitlement.collectAsStateWithLifecycle().value.isPro,
                onUpgrade = { navController.openProPaywall() },
                onStart = { start(tool, listOf(ref), it) }
            )
            ToolId.WordCount -> WordCountScreen(ref, back)
            ToolId.DocumentInfo -> DocumentInfoScreen(ref, back)
            else -> Unit
        }
    }
}

/** Opens a Batch B tool and reports whether it owned the request. */
internal fun NavHostController.navigateToBatchB(tool: ToolId, ref: PdfDocumentRef?): Boolean {
    if (ref == null || tool !in BATCH_B_TOOLS) return false
    navigate(BatchBRoute(tool.key, ref.uri))
    return true
}

/** Removes the configuration pushed without a picker. */
internal fun NavHostController.popBatchBFlow(tool: ToolId): Boolean =
    tool in BATCH_B_TOOLS && popBackStack<BatchBRoute>(inclusive = true)

private val BATCH_B_TOOLS = setOf(ToolId.ExtractImages, ToolId.Grayscale, ToolId.WordCount, ToolId.DocumentInfo)
