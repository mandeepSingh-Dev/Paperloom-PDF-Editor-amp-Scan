/** Private on-device translation of selected pages and explicit text export. */
package com.paperloom.pdf.core.domain.tool

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Source and target language tags and an optional 1-based page range. A null range selects all pages. */
data class TranslationRequest(
    val source: String,
    val target: String,
    val pages: String?,
    val allowMobileData: Boolean = false
)

/** An expected result of evaluating or translating a PDF selection. */
sealed interface TranslationOutcome {
    /** One or more packs are missing and Wi-Fi-only download is unavailable. */
    data class DownloadConfirmation(val modelCount: Int) : TranslationOutcome

    /** The page scope is invalid for the source PDF. */
    data object InvalidPages : TranslationOutcome

    /** No extractable text exists in the selected pages. */
    data object NoText : TranslationOutcome

    /** The selection is too large for this translation preview. */
    data object TooLong : TranslationOutcome

    /** Source and translated plain text remain in memory until the user shares or saves. */
    data class Text(val original: String, val translated: String) : TranslationOutcome {
        override fun toString(): String = "TranslationOutcome.Text(<redacted>)"
    }
}

/** Reads source PDF text locally and manages offline translation packs. */
interface PdfTranslation {
    /** Language tags the on-device engine accepts. */
    val languageTags: List<String>

    /** Translates [ref] according to [request] and returns catalogue errors for IO and SDK failures. */
    suspend fun translate(ref: PdfDocumentRef, request: TranslationRequest): AppResult<TranslationOutcome>

    /** Translates a selection already extracted by the viewer under its access rules. */
    suspend fun translateSelection(text: String, request: TranslationRequest): AppResult<TranslationOutcome>

    /** Writes the explicitly selected translation as UTF-8 to the save picker's [destination]. */
    suspend fun saveText(destination: PdfDocumentRef, text: String): AppResult<Unit>
}
