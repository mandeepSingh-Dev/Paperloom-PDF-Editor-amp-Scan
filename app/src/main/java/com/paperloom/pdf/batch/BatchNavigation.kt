/** Type-safe navigation for Phase 18 Batch A's configuration and translation screens. */
package com.paperloom.pdf.batch

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.feature.tools.returnToToolPicker
import com.paperloom.pdf.navigation.ToolStart
import kotlinx.serialization.Serializable

/** Opens the source-free text editor. */
@Serializable
internal data object TextPdfRoute

/** Opens cleanup with a single source PDF. */
@Serializable
internal class CleanPdfRoute(val uri: String) {
    override fun toString(): String = "CleanPdfRoute(<redacted>)"
}

/** Opens on-device translation with a single source PDF. */
@Serializable
internal class TranslatePdfRoute(val uri: String? = null, val draftId: String? = null) {
    override fun toString(): String = "TranslatePdfRoute(<redacted>)"
}

/** Adds Batch A to the shared tool navigation. */
internal fun NavGraphBuilder.batchDestinations(navController: NavHostController, start: ToolStart) {
    val back: () -> Unit = { navController.popBackStack() }
    composable<TextPdfRoute> {
        TextToPdfScreen(onBack = back, onStart = { options -> start(ToolId.TextToPdf, emptyList(), options) })
    }
    composable<CleanPdfRoute> { entry ->
        val source = PdfDocumentRef(entry.toRoute<CleanPdfRoute>().uri)
        CleanPdfScreen(
            ref = source,
            onBack = back,
            onChange = { navController.returnToToolPicker(ToolId.CleanUp, listOf(source)) },
            onStart = { options -> start(ToolId.CleanUp, listOf(source), options) }
        )
    }
    composable<TranslatePdfRoute> { entry ->
        val route = entry.toRoute<TranslatePdfRoute>()
        TranslatePdfScreen(route.uri?.let { PdfDocumentRef(it) }, onBack = back)
    }
}

/** Removes Batch A configuration when a tool reaches the regular worker result. */
internal fun NavHostController.popBatchFlow(tool: ToolId): Boolean = when (tool) {
    ToolId.TextToPdf -> popBackStack<TextPdfRoute>(inclusive = true)
    ToolId.CleanUp -> popBackStack<CleanPdfRoute>(inclusive = true)
    else -> false
}
