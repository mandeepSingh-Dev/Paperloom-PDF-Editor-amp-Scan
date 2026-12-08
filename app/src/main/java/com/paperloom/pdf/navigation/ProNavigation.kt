/**
 * Pro navigation contracts (:app). Preserves a locked tool's entry point while checkout is open.
 */
package com.paperloom.pdf.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.paperloom.pdf.core.analytics.UsageAnalytics
import com.paperloom.pdf.core.analytics.UsageEvent
import com.paperloom.pdf.core.analytics.UsageScreen
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.feature.tools.navigateToToolPicker
import com.paperloom.pdf.premium.PaywallScreen
import com.paperloom.pdf.premium.ProWelcomeScreen
import kotlinx.serialization.Serializable

/** Starts Processing with the checked tool, input references and selected options. */
internal typealias ToolStart = (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit

/** Which tool flow to resume when the gate allows it. */
internal enum class ProToolEntry { Start, Configure, Continue }

/**
 * Requested tool flow, retained while the locked sheet is visible.
 *
 * @property tool tool selected by the user.
 * @property files input document refs, if already selected.
 * @property entry navigation flow to resume.
 */
internal class ProToolRequest(val tool: ToolId, val files: List<PdfDocumentRef>, val entry: ProToolEntry)

private const val REQUEST_HEADER_SIZE = 2

/** Saveable locked request. It holds document references only, consistent with the tool routes. */
internal val proToolRequestSaver = listSaver<ProToolRequest?, String>(
    save = { request ->
        request?.let { listOf(it.tool.key, it.entry.name) + it.files.map(PdfDocumentRef::uri) }.orEmpty()
    },
    restore = { values ->
        decodeProRequest(values.firstOrNull(), values.getOrNull(1), values.drop(REQUEST_HEADER_SIZE))
    }
)

/**
 * Paywall route, optionally entered from a tool.
 *
 * @property toolKey registered tool key.
 * @property entryKey navigation flow to resume.
 * @property documentUris already selected input references.
 */
@Serializable
internal data class ProPaywallRoute(
    val toolKey: String? = null,
    val entryKey: String? = null,
    val documentUris: List<String> = emptyList()
) {
    /** Hides input references from logs. */
    override fun toString(): String = "ProPaywallRoute(tool=$toolKey)"
}

/**
 * Success route reusing the verified checkout origin.
 *
 * @property toolKey registered tool key.
 * @property entryKey navigation flow to resume.
 * @property documentUris already selected input references.
 */
@Serializable
internal data class ProWelcomeRoute(
    val toolKey: String? = null,
    val entryKey: String? = null,
    val documentUris: List<String> = emptyList()
) {
    /** Hides input references from logs. */
    override fun toString(): String = "ProWelcomeRoute(tool=$toolKey)"

    /** @return the decoded request, if checkout came from a tool. */
    fun request(): ProToolRequest? = decodeProRequest(toolKey, entryKey, documentUris)
}

/** Opens the paywall, retaining [request] when checkout was opened from a locked tool. */
internal fun NavHostController.openProPaywall(request: ProToolRequest? = null) {
    navigate(
        ProPaywallRoute(request?.tool?.key, request?.entry?.name, request?.files.orEmpty().map(PdfDocumentRef::uri))
    ) { launchSingleTop = true }
}

/**
 * Adds the checkout and completion destinations.
 *
 * @param navController handles navigation back to the origin.
 * @param onPurchase launches Play checkout.
 * @param onResumeTool re-applies the tool gate before resuming a paid tool.
 * @param analytics records entry and displayed error codes from the paywall.
 * @param modifier applied to these destinations.
 */
internal fun NavGraphBuilder.proDestinations(
    navController: NavHostController,
    onPurchase: suspend (ProOffer) -> AppResult<Unit>,
    onResumeTool: (ProToolRequest) -> Unit,
    analytics: UsageAnalytics,
    modifier: Modifier = Modifier
) {
    composable<ProPaywallRoute> { entry ->
        val route = entry.toRoute<ProPaywallRoute>()
        LaunchedEffect(entry.id) {
            analytics.record(UsageEvent.PaywallShown(route.toolKey?.let { ToolId.fromKey(it) }))
        }
        PaywallScreen(
            onClose = { navController.popBackStack() },
            onWelcome = {
                navController.navigate(ProWelcomeRoute(route.toolKey, route.entryKey, route.documentUris)) {
                    popUpTo<ProPaywallRoute> { inclusive = true }
                    launchSingleTop = true
                }
            },
            onPurchase = onPurchase,
            onErrorShown = { analytics.record(UsageEvent.ErrorShown(it, UsageScreen.Paywall)) },
            modifier = modifier
        )
    }
    composable<ProWelcomeRoute> { entry ->
        val origin = entry.toRoute<ProWelcomeRoute>().request()
        ProWelcomeScreen(
            onContinue = {
                if (navController.popBackStack()) origin?.let(onResumeTool)
            },
            modifier = modifier
        )
    }
}

/** Resolves [request] after the app has checked entitlement and tool availability. */
internal fun NavHostController.resumeTool(request: ProToolRequest) {
    when (request.entry) {
        ProToolEntry.Start -> openTool(request.tool)
        ProToolEntry.Configure -> openConfigure(request.tool, request.files)
        ProToolEntry.Continue -> if (ToolRegistry[request.tool].isMultiSelect) {
            navigateToToolPicker(request.tool, request.files)
        } else {
            openConfigure(request.tool, request.files)
        }
    }
}

private fun decodeProRequest(toolKey: String?, entryKey: String?, uris: List<String>): ProToolRequest? {
    val tool = toolKey?.let { ToolId.fromKey(it) }
    val entry = ProToolEntry.entries.firstOrNull { it.name == entryKey }
    return if (tool != null && entry != null) ProToolRequest(tool, uris.map(::PdfDocumentRef), entry) else null
}
