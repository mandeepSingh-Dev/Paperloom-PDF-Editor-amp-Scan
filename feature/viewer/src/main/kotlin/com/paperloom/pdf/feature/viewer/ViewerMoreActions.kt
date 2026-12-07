/**
 * Viewer More actions and PDF link lookup (feature:viewer, P15.7).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.viewer.PdfLinkRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfLink
import com.paperloom.pdf.core.model.pdf.PdfLinkTarget
import com.paperloom.pdf.core.model.tool.PdfLinkAddress
import com.paperloom.pdf.core.model.tool.ToolId
import java.io.OutputStream
import java.net.URI
import java.net.URISyntaxException
import javax.inject.Inject

/** Actions offered by Viewer More. */
enum class MoreAction { Annotate, Pages, Protect, Bookmark, Share, Print, ReadAloud, SaveCopy, Rotate, Info }

/** More menu, copy picker and link events. */
sealed interface ViewerMoreEvent : ViewerEvent {
    /** Dismisses the menu or dialog. */
    data object Dismiss : ViewerMoreEvent

    /** Selects an [action] from More. */
    data class Select(val action: MoreAction) : ViewerMoreEvent

    /** A tap at page-relative coordinates [x], [y] on [page]. */
    data class PageTapped(val page: Int, val x: Float, val y: Float) : ViewerMoreEvent

    /** Confirms opening the displayed link. */
    data object OpenLink : ViewerMoreEvent

    /** Copies the displayed link. */
    data object CopyLink : ViewerMoreEvent

    /** The system picker returned a [destination]. */
    class SaveTo(val destination: PdfDocumentRef) : ViewerMoreEvent
}

/** A confirmed web or single-recipient email link kept out of diagnostics. */
class ViewerWebLink internal constructor(val address: String, val email: Boolean = false)

/** Platform actions emitted by More and the link sheet. */
sealed interface ViewerMoreEffect : ViewerEffect {
    /** Opens the existing configure route for [tool]. */
    data class Tool(val tool: ToolId) : ViewerMoreEffect

    /** Shares a [uri] through Android. */
    class Share(val uri: String) : ViewerMoreEffect

    /** Supplies an authorized [writer] and [title] to the print adapter. */
    class Print(val title: String, val writer: suspend (OutputStream) -> AppResult<Unit>) : ViewerMoreEffect

    /** Starts the system save picker with [name]. */
    class ChooseCopy(val name: String) : ViewerMoreEffect

    /** Opens or copies the confirmed [link]. */
    class Link(val link: ViewerWebLink, val copy: Boolean) : ViewerMoreEffect
}

/** Reuses the active document repositories for actions requested by the Viewer. */
class ViewerMoreActions @Inject constructor(
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val links: PdfLinkRepository
) {
    private var cachedPage: CachedLinks? = null

    /** @return a shareable URI for [document], or a catalogue error. */
    suspend fun share(document: PdfDocumentRef): AppResult<String> = files.shareableUri(document)

    /** @return a writer for [document] if printing is permitted and the Android spooler can read the PDF. */
    suspend fun print(
        document: PdfDocumentRef,
        password: String?
    ): AppResult<suspend (OutputStream) -> AppResult<Unit>> =
        pdf.inspect(document, password).flatMap { info ->
            if (!info.permissions.canPrint || info.isEncrypted) {
                AppResult.Failure(AppError.UnsupportedRestricted())
            } else {
                val writer: suspend (OutputStream) -> AppResult<Unit> = { output -> files.copyTo(document, output) }
                AppResult.Success(writer)
            }
        }

    /** @return success after copying [document] to [destination], or a file error. */
    suspend fun copy(document: PdfDocumentRef, destination: PdfDocumentRef): AppResult<Unit> =
        files.copyDocument(document, destination)

    /** @return the link under the [tap], if present. */
    suspend fun hit(document: PdfDocumentRef, password: String?, tap: ViewerMoreEvent.PageTapped): PdfLinkTarget? {
        val cached = cachedPage?.takeIf { it.document == document && it.page == tap.page }
        val entries = cached?.entries ?: links.links(document, tap.page, password).getOrNull()?.also {
            cachedPage = CachedLinks(document, tap.page, it)
        }
        return entries?.firstOrNull {
            tap.x in it.bounds.left..it.bounds.right && tap.y in it.bounds.top..it.bounds.bottom
        }
            ?.target
    }

    /** Drops the cached links when the page file may have changed outside Viewer. */
    fun releaseLinks() {
        cachedPage = null
    }

    private class CachedLinks(val document: PdfDocumentRef, val page: Int, val entries: List<PdfLink>)
}

/** @return an unambiguous HTTP(S) address with a host and no embedded credentials, or null. */
internal fun validatedWebLink(address: String): ViewerWebLink? = try {
    val uri = URI(address)
    if (uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) {
        address.takeIf { uri.host != null && uri.rawUserInfo == null && uri.toASCIIString() == address }
            ?.let(::ViewerWebLink)
    } else null
} catch (_: URISyntaxException) {
    null
}

/** Allows validated web links and single-recipient email links without address headers. */
internal fun validatedViewerLink(address: String): ViewerWebLink? {
    validatedWebLink(address)?.let { return it }
    return try {
        val uri = URI(address)
        val recipient = uri.schemeSpecificPart
        if (uri.scheme.equals("mailto", true) && uri.fragment == null && recipient != null &&
            PdfLinkAddress.isEmail(recipient)) {
            ViewerWebLink(URI("mailto", recipient, null).toASCIIString(), email = true)
        } else {
            null
        }
    } catch (_: URISyntaxException) {
        null
    }
}
