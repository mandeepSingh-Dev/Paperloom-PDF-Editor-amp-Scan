/**
 * A tappable PDF link and its target (core:model, P15.7).
 */
package com.paperloom.pdf.core.model.pdf

import com.paperloom.pdf.core.model.search.NormalizedRect

/** Hit [bounds] in displayed page space for a [target]. */
data class PdfLink(val bounds: NormalizedRect, val target: PdfLinkTarget)

/** Supported PDF link destinations. */
sealed interface PdfLinkTarget {
    /** A zero-based page in the same PDF. */
    data class Page(val index: Int) : PdfLinkTarget

    /** An external address awaiting validation and confirmation. */
    class Web(val address: String) : PdfLinkTarget

    /** An action Viewer cannot open. */
    data object Unsupported : PdfLinkTarget
}
