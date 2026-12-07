/**
 * Typed signature data shared by the Fill & Sign editor and private signature storage.
 */
package com.paperloom.pdf.core.model.signature

import kotlinx.serialization.Serializable

/**
 * A single line of signature text.
 *
 * @property text the private name to render.
 * @property style the selected Android font style.
 */
@Serializable
data class TypedSignature(val text: String, val style: TypedSignatureStyle) {
    /** Signature text is personal data. */
    override fun toString(): String = "TypedSignature(<redacted>)"
}

/**
 * Android system font choices used for signature previews and saved images.
 *
 * @property family Android typeface family.
 * @property bold whether to use the family's bold face.
 * @property italic whether to use the family's italic face.
 */
@Serializable
enum class TypedSignatureStyle(
    val family: String,
    val bold: Boolean = false,
    val italic: Boolean = false
) {
    /** The standard script face. */
    Script("cursive"),

    /** A heavier script face. */
    BoldScript("cursive", bold = true),

    /** A casual handwritten face. */
    Handwritten("casual"),

    /** An italic serif face. */
    Serif("serif", italic = true)
}
