/**
 * One-time PdfBox-Android setup (`core:pdf`, P4.1, ADR-004).
 *
 * `PaperloomApplication.onCreate` calls [PdfEngine.initialize] before anything can touch PdfBox.
 * PdfBox is an `implementation` dependency of this module, so the app never imports PdfBox
 * classes itself; this object is its only entry point for setup.
 */
package com.paperloom.pdf.core.pdf

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

/** Process-wide PdfBox initialisation. */
object PdfEngine {

    /**
     * Gives PdfBox access to its bundled assets (fonts, glyph lists, CMaps). Without it, text and
     * font operations fail. Cheap (stores the asset manager; assets load lazily), so it is safe
     * on the main thread during startup. Calling it again is harmless.
     *
     * @param context any context; the application context is used.
     */
    fun initialize(context: Context) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }
}
