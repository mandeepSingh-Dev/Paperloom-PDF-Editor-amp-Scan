/** Loads document details for Batch B without logging its source or contents. */
package com.paperloom.pdf.batch

import androidx.lifecycle.ViewModel
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.BatchPdfInspection
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Main-safe document readings backed by the existing repositories. */
@HiltViewModel
internal class BatchBViewModel @Inject constructor(
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val inspection: BatchPdfInspection
) : ViewModel() {
    /** Returns file provider metadata when available. */
    suspend fun file(ref: PdfDocumentRef) = files.describe(ref).getOrNull()

    /** Reads page and security facts. */
    suspend fun summary(ref: PdfDocumentRef) = pdf.inspect(ref)

    /** Reads document resources. */
    suspend fun content(ref: PdfDocumentRef) = inspection.content(ref)

    /** Lists drawn images. */
    suspend fun images(ref: PdfDocumentRef) = inspection.images(ref)

    /** Counts text in the requested page scope. */
    suspend fun words(ref: PdfDocumentRef, range: String?) = inspection.words(ref, range)
}
