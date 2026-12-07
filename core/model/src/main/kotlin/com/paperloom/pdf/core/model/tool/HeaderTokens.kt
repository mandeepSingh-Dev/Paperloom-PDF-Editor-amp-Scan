/**
 * Tokens used by the Header & footer preview and writer.
 */
package com.paperloom.pdf.core.model.tool

/** Recognized literal placeholders in the six page bands. */
object HeaderTokens {
    /** One-based page number. */
    const val NUMBER = "{n}"

    /** Document page count. */
    const val TOTAL = "{total}"

    /** Local date when the output is generated. */
    const val DATE = "{date}"

    /** Source display name. */
    const val NAME = "{name}"

    private val token = Regex("""\{(?:n|total|date|name)\}""")

    /**
     * Expands [template] once using [page], [total], [date] and [name].
     *
     * @return text with tokens inside substituted values kept literal.
     */
    fun expand(template: String, page: Int, total: Int, date: String, name: String): String =
        token.replace(template) { match ->
            when (match.value) {
                NUMBER -> page.toString()
                TOTAL -> total.toString()
                DATE -> date
                else -> name
            }
        }
}
