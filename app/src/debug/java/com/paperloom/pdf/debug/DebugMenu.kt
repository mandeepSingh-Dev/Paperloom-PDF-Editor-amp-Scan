/**
 * Debug menu (`:app`, debug source set, P3.5; completes the P1.6 "gallery menu entry").
 *
 * Two hooks used by the main navigation code, with no-op twins in `src/release`:
 * - [DebugMenuEntries]: buttons shown on the Settings tab: "Component gallery" and the developer
 *   Copy PDF tools (session 7B) that run the whole flow: picker → configure → Processing →
 *   Result (or the failure view for "Copy PDF (fails)"). The "Try file picker: Merge / Compress /
 *   Unlock" shortcuts (P7.3) were removed in 7D: the Tools hub (P7.2) opens those tools now.
 * - [debugDestinations]: registers the debug-only routes in the NavHost.
 * Because the release twin is empty, release builds contain neither the entry nor the gallery.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.R
import com.paperloom.pdf.core.billing.DevelopmentPro
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.ToolPickerRoute

/**
 * Debug entries for the Settings tab.
 *
 * @param onNavigate navigates to a debug route (`navController.navigate(route)`).
 * @param modifier position.
 */
@Composable
fun DebugMenuEntries(onNavigate: (Any) -> Unit, modifier: Modifier = Modifier) {
    val developmentPro by DevelopmentPro.enabled.collectAsStateWithLifecycle()
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppSwitch(
            checked = developmentPro,
            onCheckedChange = DevelopmentPro::setEnabled,
            label = stringResource(R.string.debug_development_pro),
            description = stringResource(R.string.debug_development_pro_description)
        )
        AppTextButton(
            text = stringResource(R.string.debug_gallery_entry),
            onClick = { onNavigate(ComponentGalleryRoute) }
        )
        DebugToolEntries.forEach { (labelRes, tool) ->
            AppTextButton(text = stringResource(labelRes), onClick = { onNavigate(ToolPickerRoute(tool.key)) })
        }
    }
}

/**
 * Developer tool shortcuts (session 7B): label → tool. They stay, since developer tools are never
 * in the Tools hub.
 */
private val DebugToolEntries = listOf(
    R.string.debug_tool_copy_pdf to ToolId.CopyPdf,
    R.string.debug_tool_copy_pdf_fails to ToolId.CopyPdfFails
)

/**
 * Registers debug-only screens. Pushed screens slide in like every stack screen.
 *
 * @param navController pops the gallery on back.
 * @param motion motion tokens for the transitions (read from `PaperloomTheme.motion`).
 * @param contentPadding the app shell's insets + bottom-bar padding (P6.1: the NavHost no longer
 *   pads every destination, because the viewer draws edge to edge).
 */
fun NavGraphBuilder.debugDestinations(
    navController: NavController,
    motion: PaperloomMotion,
    contentPadding: PaddingValues = PaddingValues()
) {
    composable<ComponentGalleryRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ComponentGalleryScreen(
            onBack = { navController.popBackStack() },
            modifier = Modifier.padding(contentPadding)
        )
    }
}
