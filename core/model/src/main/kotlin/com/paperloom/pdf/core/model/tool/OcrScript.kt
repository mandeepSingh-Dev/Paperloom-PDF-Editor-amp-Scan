/**
 * OCR script choices (core:model, P15.1). Serialized into tool jobs without carrying recognized text.
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** On-device OCR model selected for a document. */
@Serializable
enum class OcrScript {
    /** Latin letters, including English. */
    @SerialName("latin")
    Latin,

    /** Hindi and other Devanagari text, with Latin support for mixed-script scans. */
    @SerialName("devanagari")
    Devanagari
}
