/**
 * Text and displayed glyph bounds for a single PDF page (core:model, P15.2).
 */
package com.paperloom.pdf.core.model.search

/**
 * Keeps glyph positions aligned with UTF-16 offsets in the extracted page.
 *
 * @property text text in reading order.
 * @property boxes normalized glyph bounds, with null for separator spaces.
 * @property canHighlight whether the PDF allows annotation edits.
 */
data class SelectablePageText(
    val text: String,
    val boxes: List<NormalizedRect?>,
    val canHighlight: Boolean
) {
    /** Omits all extracted content. */
    override fun toString(): String = "SelectablePageText(<redacted>)"
}
