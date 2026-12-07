/** Owner permissions, visual link annotations and incremental signature output. */
package com.paperloom.pdf.core.pdf.tools.batchc

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.model.tool.LinkKind
import com.paperloom.pdf.core.model.tool.LinkLook
import com.paperloom.pdf.core.model.tool.PageNumberPosition
import com.paperloom.pdf.core.model.tool.PdfLinkAddress
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.paperloom.pdf.core.pdf.tools.PdfProtection
import com.paperloom.pdf.core.pdf.tools.stampPageNumber
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination
import java.io.File
import java.net.URI
import java.net.URISyntaxException
import java.util.Calendar

/** Applies AES owner permissions while leaving the open password empty. */
internal fun PDDocument.applyPermissionPolicy(
    options: ToolOptions.Permissions,
    owner: String,
    output: File
): AppResult<Unit> {
    if (owner.isBlank() || owner.toByteArray(Charsets.UTF_8).size > OWNER_MAX_BYTES) {
        return AppResult.Failure(AppError.PasswordRequired())
    }
    val limits = AccessPermission().apply {
        setCanPrint(options.print)
        setCanPrintFaithful(options.print && options.highQualityPrint)
        setCanExtractContent(options.copy)
        setCanModify(options.edit)
        setCanAssembleDocument(options.edit)
        setCanModifyAnnotations(options.comments)
        setCanFillInForm(options.forms)
        setCanExtractForAccessibility(true)
    }
    PdfProtection.protect(this, userPassword = "", ownerPassword = owner, permissions = limits)
    save(output)
    return AppResult.Success(Unit)
}

/** Attaches an annotation to the same upright rectangle chosen in the page preview. */
internal fun PDDocument.addDocumentLink(options: ToolOptions.AddLink, target: String): AppResult<Unit> {
    if (options.page !in 1..numberOfPages) return AppResult.Failure(AppError.InvalidRange(numberOfPages))
    val bounds = options.bounds
    val edges = listOf(bounds.left, bounds.top, bounds.right, bounds.bottom)
    if (edges.any { it !in 0f..1f } || bounds.width <= LINK_MIN_SIDE || bounds.height <= LINK_MIN_SIDE) {
        return AppResult.Failure(AppError.ToolFailed())
    }
    val page = getPage(options.page - 1)
    val geometry = page.toGeometry()
    val normalized = NormalizedRect(bounds.left, bounds.top, bounds.right, bounds.bottom)
    val rect = geometry.toPdf(geometry.fromNormalized(normalized))
    val link = PDAnnotationLink()
    link.rectangle = PDRectangle(rect.left, rect.bottom, rect.right - rect.left, rect.top - rect.bottom)
    link.borderStyle = PDBorderStyleDictionary().apply {
        width = if (options.look == LinkLook.Invisible) 0f else 1f
        style = if (options.look == LinkLook.Underline) {
            PDBorderStyleDictionary.STYLE_UNDERLINE
        } else {
            PDBorderStyleDictionary.STYLE_SOLID
        }
    }
    if (options.kind == LinkKind.Page) {
        val destination = target.trim().toIntOrNull()
        if (destination == null || destination !in 1..numberOfPages) {
            return AppResult.Failure(AppError.InvalidRange(numberOfPages))
        }
        link.setDestination(PDPageFitDestination().apply { setPage(getPage(destination - 1)) })
    } else {
        val address = externalAddress(options.kind, target) ?: return AppResult.Failure(AppError.ToolFailed())
        link.setAction(PDActionURI().apply { setURI(address) })
    }
    page.annotations = page.annotations + link
    return AppResult.Success(Unit)
}

private fun externalAddress(kind: LinkKind, input: String): String? {
    val target = input.trim()
    return try {
        when (kind) {
            LinkKind.Web -> {
                val address = URI(target)
                address.takeIf { it.scheme.equals("http", true) || it.scheme.equals("https", true) }
                    ?.takeIf { !it.host.isNullOrBlank() && it.userInfo == null }?.toASCIIString()
            }
            LinkKind.Email -> if (PdfLinkAddress.isEmail(target)) URI("mailto", target, null).toASCIIString() else null
            LinkKind.Page -> null
        }
    } catch (_: URISyntaxException) {
        null
    }
}

/** Optional first-page stamp and metadata embedded in the signature dictionary. */
internal data class SignAppearance(val visible: Boolean, val reason: String, val location: String) {
    override fun toString(): String = "SignAppearance(<redacted>)"
}

/** Signs a prepared copy incrementally, leaving all signed byte ranges intact after writing. */
internal fun PDDocument.signCopy(
    job: TempJob,
    output: File,
    identity: CertificateKey,
    appearance: SignAppearance
): AppResult<Unit> {
    if (appearance.visible) stampPageNumber(this, getPage(0), "Digitally signed", PageNumberPosition.BottomRight)
    val prepared = job.file("before-signing.pdf")
    save(prepared)
    PDDocument.load(prepared, "", PdfMemory.heavy(job.directory)).use { signed ->
        val signature = PDSignature().apply {
            setFilter(PDSignature.FILTER_ADOBE_PPKLITE)
            setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED)
            setName(identity.leaf.subjectX500Principal.name)
            if (appearance.reason.isNotBlank()) setReason(appearance.reason)
            if (appearance.location.isNotBlank()) setLocation(appearance.location)
            setSignDate(Calendar.getInstance())
        }
        SignatureOptions().use { options ->
            options.preferredSignatureSize = SIGNATURE_BYTES
            signed.addSignature(signature, SignatureInterface(identity::sign), options)
            output.outputStream().buffered().use { signed.saveIncremental(it) }
        }
    }
    return AppResult.Success(Unit)
}

private const val LINK_MIN_SIDE = 0.004f
private const val OWNER_MAX_BYTES = 127
private const val SIGNATURE_BYTES = 65_536
