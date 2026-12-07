/** Typed routes for Batch C's Pro PDF configuration screens. */
package com.paperloom.pdf.batch

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.navigation.ToolStart
import kotlinx.serialization.Serializable

/** Carries ordered PDF references only. */
@Serializable
internal data class BatchCRoute(val toolKey: String, val sources: List<String>) {
    override fun toString(): String = "BatchCRoute($toolKey, <redacted>)"
}

/** Registers the Pro screens. The app's shared tool gate checks access before entering and starting. */
internal fun NavGraphBuilder.batchCDestinations(nav: NavHostController, start: ToolStart) {
    composable<BatchCRoute> { entry ->
        val route = entry.toRoute<BatchCRoute>()
        val tool = BATCH_C_TOOLS.firstOrNull { it.key == route.toolKey } ?: return@composable
        val refs = route.sources.map { PdfDocumentRef(it) }
        val first = refs.firstOrNull() ?: return@composable
        val onBack: () -> Unit = { nav.popBackStack() }
        fun submit(options: ToolOptions) = start(tool, refs, options)
        when (tool) {
            ToolId.DigitalSignature -> DigitalSignatureScreen(onBack, ::submit)
            ToolId.Permissions -> PermissionsScreen(onBack, ::submit)
            ToolId.Bates -> BatesScreen(refs, onBack, ::submit)
            ToolId.Nup -> NupScreen(first, onBack, ::submit)
            ToolId.AddLink -> AddLinkScreen(first, onBack, ::submit)
            else -> Unit
        }
    }
}

/** Opens one of the five Pro tool routes if it has at least one source. */
internal fun NavHostController.navigateToBatchC(tool: ToolId, refs: List<PdfDocumentRef>): Boolean {
    if (tool !in BATCH_C_TOOLS || refs.isEmpty()) return false
    val sources = if (tool == ToolId.Bates) refs else refs.take(1)
    navigate(BatchCRoute(tool.key, sources.map(PdfDocumentRef::uri)))
    return true
}

/** Removes directly opened Batch C configuration once a result is available. */
internal fun NavHostController.popBatchCFlow(tool: ToolId): Boolean =
    tool in BATCH_C_TOOLS && popBackStack<BatchCRoute>(inclusive = true)

private val BATCH_C_TOOLS = setOf(ToolId.DigitalSignature, ToolId.Permissions, ToolId.Bates, ToolId.Nup, ToolId.AddLink)
