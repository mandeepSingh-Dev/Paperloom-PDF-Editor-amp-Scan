/**
 * Source kinds serialized in an Insert pages job. Source URIs use the existing input list.
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The source type for one insertion into an organizer job. */
@Serializable
enum class InsertPageSource {
    /** A single empty page. */
    @SerialName("blank")
    Blank,

    /** All pages of the one extra PDF input. */
    @SerialName("pdf")
    Pdf,

    /** One page per additional picture, in input order. */
    @SerialName("images")
    Images
}
