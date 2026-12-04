/**
 * Contract for the Compress screen's size estimates (`core:domain`, P9.1, Phase 9).
 *
 * Implemented by `core:pdf` `PdfBoxCompressRepository` (PdfBox + Android image codecs on the IO
 * dispatcher). The compression itself runs in the background job (`CompressProcessor`); this only
 * answers "about how big will it be?" for each level before the user starts. Pure Kotlin.
 */
package com.paperloom.pdf.core.domain.tool

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CompressEstimate

/** Compression estimates. Main-safe; never throws (except cancellation). */
interface CompressRepository {

    /**
     * Samples [document]'s biggest images, squeezes them at each level in memory and scales the
     * saving up to the whole file. Takes a second or two on big scans; nothing is written.
     *
     * @return the estimates, or E01/E02 (gone / no access), E04, E10/E20/E27 (not a PDF / damaged
     *   / empty), E21 (needs a password), E40 (out of memory).
     */
    suspend fun estimate(document: PdfDocumentRef): AppResult<CompressEstimate>
}
