/**
 * Navigation entries of the size & security tools (`feature:tools-security`, Phase 9;
 * conventions from P2.3 and the Phase 8 page tools).
 *
 * Each Phase 9 tool replaces the generic configure step of the tool framework with its own
 * screen: [CompressRoute] (P9.1), [ProtectRoute] (P9.2) and [UnlockRoute] (P9.3). `:app` opens
 * them through [navigateToSecurityTool] when the picker (or Result's "Continue with") hands over a
 * file, and decides where each screen leads: `onStart` → Processing with the screen's
 * `ToolOptions`. Only URI strings travel in routes, never bytes or passwords (CLAUDE.md, ADR-010).
 * Since P12.4 (session 12D) the Watermark screen ([WatermarkRoute]) lives here too: it has the same shape (one
 * picked PDF → configure → Processing), so it reuses this module's wiring. Page Numbers (P12.5) uses that flow too.
 */
package com.paperloom.pdf.feature.tools.security

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.security.compress.CompressScreen
import com.paperloom.pdf.feature.tools.security.protect.ProtectScreen
import com.paperloom.pdf.feature.tools.security.unlock.UnlockScreen
import com.paperloom.pdf.feature.tools.security.watermark.WatermarkScreen
import kotlinx.serialization.Serializable

/**
 * The Compress configure screen (P9.1).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class CompressRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "CompressRoute(<redacted>)"
}

/**
 * The Protect configure screen (P9.2).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class ProtectRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "ProtectRoute(<redacted>)"
}

/**
 * The Unlock (Remove password) configure screen (P9.3).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class UnlockRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "UnlockRoute(<redacted>)"
}

/**
 * The Watermark configure screen (P12.4, session 12D).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class WatermarkRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "WatermarkRoute(<redacted>)"
}

/**
 * Opens [tool]'s own configure screen with the first of [files], if this module has one.
 *
 * @return true if a screen was opened; false for other tools (`:app` then tries the next feature
 *   or the generic configure screen).
 */
fun NavController.navigateToSecurityTool(tool: ToolId, files: List<PdfDocumentRef>): Boolean {
    val uri = files.firstOrNull()?.uri ?: return false
    val route: Any = when (tool) {
        ToolId.Compress -> CompressRoute(uri)
        ToolId.Protect -> ProtectRoute(uri)
        ToolId.Unlock -> UnlockRoute(uri)
        ToolId.Watermark -> WatermarkRoute(uri)
        ToolId.PageNumbers -> PageNumbersRoute(uri)
        else -> return false
    }
    navigate(route)
    return true
}

/**
 * Removes this module's configure screen of a finished or abandoned flow that wasn't opened from
 * the picker (the picker case is handled by `feature:tools` `popToolFlow`).
 *
 * @return true if a screen was removed.
 */
fun NavController.popSecurityToolFlow(): Boolean =
    popBackStack<CompressRoute>(inclusive = true) ||
        popBackStack<ProtectRoute>(inclusive = true) ||
        popBackStack<UnlockRoute>(inclusive = true) ||
        popBackStack<WatermarkRoute>(inclusive = true) ||
        popBackStack<PageNumbersRoute>(inclusive = true)

/**
 * Adds the Compress destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onStart the CTA: `:app` starts Processing with the file and the [ToolOptions.Compress].
 */
fun NavGraphBuilder.compressScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<CompressRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        CompressScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Protect destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onStart the CTA: `:app` starts Processing with the file and the [ToolOptions.Protect]
 *   (which carries only a `ToolSecretStore` handle, never the password).
 */
fun NavGraphBuilder.protectScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<ProtectRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ProtectScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Unlock destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker); also the file card's "Change".
 * @param onStart the CTA: `:app` starts Processing with the file and the [ToolOptions.Unlock]
 *   (a `ToolSecretStore` handle only).
 */
fun NavGraphBuilder.unlockScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<UnlockRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        UnlockScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Watermark destination (P12.4; slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onStart "Add to all N pages": `:app` starts Processing with the file and the [ToolOptions.Watermark].
 */
fun NavGraphBuilder.watermarkScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<WatermarkRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        WatermarkScreen(onBack = onBack, onStart = onStart)
    }
}
