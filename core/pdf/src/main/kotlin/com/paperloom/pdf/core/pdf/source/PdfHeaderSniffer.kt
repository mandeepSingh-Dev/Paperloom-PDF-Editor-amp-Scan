/**
 * Cheap "is this a PDF at all?" check before any parser runs (`core:pdf`, P4.1).
 *
 * PdfBox's lenient parser happily "opens" files that are not PDFs or are empty, so the engine
 * reads the first bytes itself: an empty file is E20 `Corrupt` (catalogue: a `.pdf` with no
 * content is a broken PDF), bytes without a `%PDF-` marker are E10 `NotAPdf`.
 */
package com.paperloom.pdf.core.pdf.source

import java.io.InputStream

/** Classifies the start of a file. */
internal object PdfHeaderSniffer {

    /**
     * Acrobat accepts the `%PDF-` marker anywhere in the first 1024 bytes (ISO 32000 Annex H.3,
     * implementation note), so files with junk before the header still count as PDFs.
     */
    const val HEADER_WINDOW = 1024

    private val magic = "%PDF-".toByteArray(Charsets.US_ASCII)

    /** Result of [sniff]. */
    enum class Kind {
        /** Zero bytes. */
        Empty,

        /** Has bytes, but no PDF header in the first [HEADER_WINDOW] bytes. */
        NotPdf,

        /** Starts like a PDF (it may still be damaged further on). */
        Pdf
    }

    /**
     * Reads up to [HEADER_WINDOW] bytes from [input] (does not close it) and classifies them.
     *
     * @throws java.io.IOException if reading fails; callers map it through `pdfCatching`.
     */
    fun sniff(input: InputStream): Kind = classify(readHead(input))

    // Not InputStream.readNBytes: that is API 33+, and minSdk is 28. A single read() may return
    // fewer bytes than asked (pipes, content providers), so keep reading until full or EOF.
    private fun readHead(input: InputStream): ByteArray {
        val buffer = ByteArray(HEADER_WINDOW)
        var filled = 0
        while (filled < HEADER_WINDOW) {
            val read = input.read(buffer, filled, HEADER_WINDOW - filled)
            if (read < 0) break
            filled += read
        }
        return buffer.copyOf(filled)
    }

    /** Classifies [head], the first bytes of a file (at most [HEADER_WINDOW] are looked at). */
    fun classify(head: ByteArray): Kind = when {
        head.isEmpty() -> Kind.Empty
        indexOfMagic(head) >= 0 -> Kind.Pdf
        else -> Kind.NotPdf
    }

    private fun indexOfMagic(head: ByteArray): Int {
        val limit = minOf(head.size, HEADER_WINDOW) - magic.size
        for (start in 0..limit) {
            if (magic.indices.all { head[start + it] == magic[it] }) return start
        }
        return -1
    }
}
