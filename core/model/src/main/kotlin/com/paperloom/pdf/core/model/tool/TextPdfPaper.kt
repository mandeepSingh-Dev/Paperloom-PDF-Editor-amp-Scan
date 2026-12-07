/** Supported paper sizes for the Text to PDF tool. */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.Serializable

/** Page dimensions selected in the text draft. */
@Serializable
enum class TextPdfPaper { A4, Letter }
