/**
 * Parses incoming VIEW and SEND intents into PDF document references (`:app`, intent, P6.2).
 *
 * Extracts document URIs from external applications (WhatsApp, Gmail, Files by Google, etc.)
 * securely using AndroidX [IntentCompat] for SDK 33+ compatibility. URIs are never logged (ADR-007).
 */
package com.paperloom.pdf.intent

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Parses external intents into [PdfDocumentRef]. */
object ExternalOpenParser {

    /**
     * Parses [intent], returning a [PdfDocumentRef] if it is a valid VIEW or SEND intent with a PDF URI.
     *
     * @param intent the incoming intent from another application.
     * @return the document reference, or null if unparseable or not a PDF intent.
     */
    fun parse(intent: Intent?): PdfDocumentRef? {
        val uri = intent?.let(::extractUri) ?: return null
        // An explicit intent can reach the exported activity without matching its manifest filter.
        if (uri.scheme != ContentResolver.SCHEME_CONTENT || uri.authority.isNullOrBlank()) return null
        return PdfDocumentRef(uri = uri.toString())
    }

    /** Extracts URI based on action type (VIEW vs SEND). */
    private fun extractUri(intent: Intent): Uri? {
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            }
            else -> null
        }
    }
}
