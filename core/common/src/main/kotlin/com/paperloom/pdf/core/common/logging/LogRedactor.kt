/**
 * Removes personal data from log text before it is written in release builds (ADR-007).
 *
 * A safety net, not a licence to log user data: exception messages from Android and PdfBox often
 * contain file paths or `content://` URIs (e.g. "open failed: ENOENT ... /storage/emulated/0/
 * Download/bank_statement.pdf"), so the release log backend passes every message and stack trace
 * through [redact].
 */
package com.paperloom.pdf.core.common.logging

/** Replaces URIs, file paths, PDF file names and e-mail addresses with placeholders. */
object LogRedactor {

    // Order matters: URIs first, so a file:// URI isn't half-replaced by the path rule.
    private val rules: List<Pair<Regex, String>> = listOf(
        // content://, file:// and other scheme URIs up to the next whitespace or quote.
        Regex("""\b(?:content|file|https?)://[^\s"'<>]+""", RegexOption.IGNORE_CASE) to "<uri>",
        // Absolute Unix paths with at least two segments (/storage/…, /data/user/0/…, /sdcard/…).
        Regex("""(?<![\w.])/(?:[^\s/"':]+/)+[^\s/"':]*""") to "<path>",
        // Bare file names that still slipped through (e.g. "statement.pdf"). The lookahead
        // `(?!\.?\w)` stops package names like `com.paperloom.pdf.core` from matching, which
        // would otherwise hide our own class names in stack traces.
        Regex("""[^\s/"'(]+\.(?:pdf|jpe?g|png|webp|heic|zip)(?!\.?\w)""", RegexOption.IGNORE_CASE) to "<file>",
        Regex("""[\w.+-]+@[\w-]+\.[\w.-]+""") to "<email>"
    )

    /**
     * Returns [text] with every personal-data match replaced.
     *
     * @param text a log message or stack trace.
     * @return the redacted text; unchanged if nothing matched.
     */
    fun redact(text: String): String = rules.fold(text) { acc, (regex, placeholder) ->
        regex.replace(acc, placeholder)
    }
}
