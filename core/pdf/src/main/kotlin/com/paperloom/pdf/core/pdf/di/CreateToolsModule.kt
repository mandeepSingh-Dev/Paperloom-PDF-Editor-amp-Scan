/**
 * Hilt bindings for the create & scan tools (`core:pdf`, Phase 10).
 *
 * Adds Images to PDF + Scan (one processor, P10.1 / P10.3) and Blank PDF (P10.2) to the
 * `ToolProcessor` set that `ToolWorker` (`core:work`) picks from by `ToolId`. They live in
 * `core:pdf` because they write PDFs with PdfBox.
 */
package com.paperloom.pdf.core.pdf.di

import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.pdf.tools.BlankPdfProcessor
import com.paperloom.pdf.core.pdf.tools.ImagePdfProcessor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Binds the Phase 10 processors. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class CreateToolsModule {

    /** Images to PDF (P10.1) and Scan (P10.3). */
    @Binds
    @IntoSet
    abstract fun bindImagePdfProcessor(impl: ImagePdfProcessor): ToolProcessor

    /** Blank PDF (P10.2). */
    @Binds
    @IntoSet
    abstract fun bindBlankPdfProcessor(impl: BlankPdfProcessor): ToolProcessor
}
