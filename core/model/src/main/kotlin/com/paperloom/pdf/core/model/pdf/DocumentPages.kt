/**
 * Page layout of a document open in the viewer (`core:model`, P6.1).
 *
 * Returned by `ViewerRepository.open` (`core:domain`). The viewer lays out every page from these
 * sizes before any bitmap exists, so the list doesn't jump while pages render.
 */
package com.paperloom.pdf.core.model.pdf

/**
 * Sizes of all pages, in order.
 *
 * @property pageSizes one entry per page, in points; never empty.
 */
data class DocumentPages(val pageSizes: List<PageSize>) {

    /** Number of pages. */
    val pageCount: Int get() = pageSizes.size
}
