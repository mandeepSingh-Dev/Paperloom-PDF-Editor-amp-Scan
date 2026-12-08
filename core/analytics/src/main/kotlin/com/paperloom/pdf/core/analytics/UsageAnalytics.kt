/**
 * Typed usage events shared by app navigation and WorkManager. The API has no document payload.
 */
package com.paperloom.pdf.core.analytics

import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.model.tool.ToolId

/** Receives privacy-safe app usage events. */
fun interface UsageAnalytics {
    /** Records [event] when collection is allowed. */
    fun record(event: UsageEvent)
}

/** Allowed origins for app launches and document-open requests. */
enum class OpenSource(val value: String) {
    Launcher("launcher"),
    ViewIntent("view_intent"),
    ShareIntent("share_intent"),
    Library("library")
}

/** Allowed surfaces for displayed catalogue errors. */
enum class UsageScreen(val value: String) { Viewer("viewer"), Paywall("paywall") }

/** Plan labels sent instead of billing identifiers. */
enum class PurchaseProduct(val value: String) { Monthly("monthly"), Yearly("yearly"), Lifetime("lifetime") }

/** Fixed event catalog. Only known enum values may cross this boundary. */
sealed interface UsageEvent {
    /** An activity launch from [source]. */
    data class AppOpened(val source: OpenSource) : UsageEvent

    /** A document-open request from [source]. */
    data class PdfOpenRequested(val source: OpenSource) : UsageEvent

    /** The user selected [tool]. */
    data class ToolTapped(val tool: ToolId) : UsageEvent

    /** A worker began processing [tool]. */
    data class ToolStarted(val tool: ToolId) : UsageEvent

    /** A job configured to run OCR started from [tool]. */
    data class OcrStarted(val tool: ToolId) : UsageEvent

    /** A direct editor [tool] finished writing. [error] is null on success. */
    data class EditorSaveFinished(val tool: ToolId, val error: ErrorCode?) : UsageEvent

    /** Paywall shown from a known [tool], or directly when the tool is null. */
    data class PaywallShown(val tool: ToolId?) : UsageEvent

    /** Verified Play checkout for [product]. */
    data class PurchaseCompleted(val product: PurchaseProduct) : UsageEvent

    /** A catalogue [error] displayed on [screen]. */
    data class ErrorShown(val error: ErrorCode, val screen: UsageScreen) : UsageEvent

    /** A worker finished [tool]. [error] is null when output was produced. */
    data class ToolFinished(val tool: ToolId, val error: ErrorCode?) : UsageEvent
}
