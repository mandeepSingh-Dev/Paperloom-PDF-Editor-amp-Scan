/**
 * Main-safe access to a page's suggested visible crop bounds, used by Crop configuration.
 */
package com.paperloom.pdf.core.domain.pages

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CropRect

/** Detects light outer margins in an upright preview without changing the source. */
interface CropBoundsRepository {
    /**
     * Detects the crop for the zero-based [page] of [document].
     *
     * @return bounds in upright page fractions, full bounds for a blank page, or a catalogue error.
     */
    suspend fun detect(document: PdfDocumentRef, page: Int): AppResult<CropRect>
}
