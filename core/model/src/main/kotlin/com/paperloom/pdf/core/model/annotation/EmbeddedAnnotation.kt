/**
 * Read-only outline of PDF annotations already present on disk (core:model, P16.1).
 */
package com.paperloom.pdf.core.model.annotation

/** Kinds used by the editor's annotation list. */
enum class AnnotationListKind { Highlight, Underline, StrikeOut, Note, Text, Ink, Shape, Stamp, Picture }

/**
 * A saved PDF annotation's list entry.
 * @property pageIndex zero-based PDF page.
 * @property kind displayed annotation type.
 * @property contents optional authored snippet.
 * @property author optional name stored in the PDF.
 * @property createdAtMillis optional PDF creation time.
 */
data class EmbeddedAnnotation(
    val pageIndex: Int,
    val kind: AnnotationListKind,
    val contents: String = "",
    val author: String = "",
    val createdAtMillis: Long? = null
) {
    /** Keeps authored data out of diagnostics. */
    override fun toString(): String = "EmbeddedAnnotation(page=$pageIndex, kind=$kind)"
}
