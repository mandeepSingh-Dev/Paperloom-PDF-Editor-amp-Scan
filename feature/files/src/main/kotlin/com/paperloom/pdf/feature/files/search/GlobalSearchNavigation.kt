/**
 * Type-safe global search destination (feature:files, P15.9).
 */
package com.paperloom.pdf.feature.files.search

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.compose.runtime.Composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.serialization.Serializable

/** Global search route. The typed query stays in the ViewModel. */
@Serializable
data object GlobalSearchRoute

/** Pushes global search above the current tab. */
fun NavController.navigateToGlobalSearch() {
    navigate(GlobalSearchRoute) { launchSingleTop = true }
}

/**
 * Adds the global search destination for [motion].
 * @param onBack returns to the opening screen.
 * @param onOpenPdf opens a result with an optional zero-based page destination.
 * @param onOpenTool uses the normal app access and routing.
 */
fun NavGraphBuilder.globalSearchScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onOpenPdf: (PdfDocumentRef, Int?) -> Unit,
    onOpenTool: (ToolId) -> Unit,
    searchAd: @Composable () -> Unit = {}
) {
    composable<GlobalSearchRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        GlobalSearchScreen(onBack, onOpenPdf, onOpenTool, searchAd = searchAd)
    }
}
