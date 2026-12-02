/**
 * Unit tests for [LogRedactor] (`core:common`): every kind of personal data that commonly shows
 * up in Android/PdfBox exception messages must be replaced, and harmless text must survive.
 */
package com.paperloom.pdf.core.common.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LogRedactorTest {

    @Test
    fun redactsContentUri() {
        val out = LogRedactor.redact("Cannot open content://com.whatsapp.provider/media/doc/42")
        assertEquals("Cannot open <uri>", out)
    }

    @Test
    fun redactsFileUriAsWholeUri() {
        assertEquals("at <uri> end", LogRedactor.redact("at file:///sdcard/Download/a.pdf end"))
    }

    @Test
    fun redactsAbsolutePathWithFileName() {
        val out = LogRedactor.redact("open failed: ENOENT /storage/emulated/0/Download/bank_statement.pdf")
        assertEquals("open failed: ENOENT <path>", out)
        assertFalse(out.contains("bank_statement"))
    }

    @Test
    fun redactsBareFileName() {
        assertEquals("Merging <file> now", LogRedactor.redact("Merging Aadhaar_card.pdf now"))
    }

    @Test
    fun redactsEmail() {
        assertEquals("user <email> failed", LogRedactor.redact("user someone@example.com failed"))
    }

    @Test
    fun keepsHarmlessText() {
        val text = "Compress finished in 1200 ms, code E41, page 7 of 24"
        assertEquals(text, LogRedactor.redact(text))
    }

    @Test
    fun keepsKotlinStackFrames() {
        // Stack frames carry class names and line numbers, which are needed to debug crashes.
        val frame = "at com.paperloom.pdf.core.pdf.Merge.run(Merge.kt:42)"
        assertEquals(frame, LogRedactor.redact(frame))
    }
}
