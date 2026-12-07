/** Serialized, non-secret Batch C settings and shared input validation. */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.Serializable

/** Target of a PDF link. */
@Serializable
enum class LinkKind { Web, Page, Email }

/** Border drawn by PDF readers for a link annotation. */
@Serializable
enum class LinkLook { Invisible, Underline, Box }

/** Shared Bates limits and number formatting. */
object BatesNumbering {
    /** Largest accepted initial sequence number. */
    const val MAX_START = 999_999_999L

    /** Longest affix supported by the built-in PDF font. */
    const val MAX_AFFIX = 20

    /** Longest zero-padding width. */
    const val MAX_DIGITS = 10

    private val affixPattern = Regex("[A-Za-z0-9 ._/-]*")

    /** Whether the label can be stamped with the built-in font. */
    fun accepts(value: String): Boolean = value.length <= MAX_AFFIX && affixPattern.matches(value)

    /** Number padded to a minimum of [digits], bracketed by optional affixes. */
    fun label(prefix: String, number: Long, digits: Int, suffix: String): String =
        prefix + number.toString().padStart(digits, '0') + suffix
}

/** Shared validation for a single email recipient in a PDF link. */
object PdfLinkAddress {
    private const val MAX_EMAIL = 254
    private val email = Regex("[A-Za-z0-9.!#$%&'*+/=^_`{|}~-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

    /** True for a bare recipient address without mailto headers or extra recipients. */
    fun isEmail(address: String): Boolean = address.length <= MAX_EMAIL && email.matches(address)
}
