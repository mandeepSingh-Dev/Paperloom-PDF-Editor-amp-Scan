/**
 * Hilt bindings for the page tools' processors (`core:pdf`, session 8A, Phase 8).
 *
 * Adds Merge, Split, Extract and (session 8C) the Page organizer to the `ToolProcessor` set that
 * `ToolWorker` (`core:work`) picks from by `ToolId`. They live in `core:pdf` because they need PdfBox. A processor in the set does
 * nothing until its tool is marked Built in `ToolRegistry` and a screen starts it.
 */
package com.paperloom.pdf.core.pdf.di

import com.paperloom.pdf.core.domain.pages.CropBoundsRepository
import com.paperloom.pdf.core.domain.pages.DocumentEditRepository
import com.paperloom.pdf.core.domain.tool.BatchPdfInspection
import com.paperloom.pdf.core.domain.tool.PdfTranslation
import com.paperloom.pdf.core.domain.tool.SigningCertificates
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.pdf.tools.ExtractProcessor
import com.paperloom.pdf.core.pdf.tools.MergeProcessor
import com.paperloom.pdf.core.pdf.tools.OrganizeProcessor
import com.paperloom.pdf.core.pdf.tools.PageSizingProcessor
import com.paperloom.pdf.core.pdf.tools.PdfBoxCropBoundsRepository
import com.paperloom.pdf.core.pdf.tools.SplitProcessor
import com.paperloom.pdf.core.pdf.tools.batch.CleanPdfProcessor
import com.paperloom.pdf.core.pdf.tools.batch.MlKitPdfTranslation
import com.paperloom.pdf.core.pdf.tools.batch.TextPdfProcessor
import com.paperloom.pdf.core.pdf.tools.batchb.BatchBProcessor
import com.paperloom.pdf.core.pdf.tools.batchb.PdfBoxBatchInspection
import com.paperloom.pdf.core.pdf.tools.batchc.BatchCProcessor
import com.paperloom.pdf.core.pdf.tools.batchc.Pkcs12Certificates
import com.paperloom.pdf.core.pdf.tools.conversion.PdfConversionProcessor
import com.paperloom.pdf.core.pdf.tools.documentedit.DocumentEditProcessor
import com.paperloom.pdf.core.pdf.tools.documentedit.PdfBoxDocumentEditRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Binds the page-tool processors into the worker's processor set. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class PageToolsModule {

    /** Merge (P8.1). */
    @Binds
    @IntoSet
    abstract fun bindMergeProcessor(impl: MergeProcessor): ToolProcessor

    /** Split (P8.3; screen in session 8B). */
    @Binds
    @IntoSet
    abstract fun bindSplitProcessor(impl: SplitProcessor): ToolProcessor

    /** Extract pages (P8.4; screen in session 8B). */
    @Binds
    @IntoSet
    abstract fun bindExtractProcessor(impl: ExtractProcessor): ToolProcessor

    /** Page organizer (P8.2, session 8C). */
    @Binds
    @IntoSet
    abstract fun bindOrganizeProcessor(impl: OrganizeProcessor): ToolProcessor

    /** Crop and Resize (P16.4). */
    @Binds
    @IntoSet
    abstract fun bindPageSizingProcessor(impl: PageSizingProcessor): ToolProcessor

    /** Crop preview margin detection (P16.4). */
    @Binds
    abstract fun bindCropBoundsRepository(impl: PdfBoxCropBoundsRepository): CropBoundsRepository

    /** Header & footer, Metadata and Bookmarks (P16.5). */
    @Binds
    @IntoSet
    abstract fun bindDocumentEditProcessor(impl: DocumentEditProcessor): ToolProcessor

    /** Metadata and Bookmarks configure snapshots (P16.5). */
    @Binds
    abstract fun bindDocumentEditRepository(impl: PdfBoxDocumentEditRepository): DocumentEditRepository

    /** PDF to images and text (P16.6). */
    @Binds
    @IntoSet
    abstract fun bindPdfConversionProcessor(impl: PdfConversionProcessor): ToolProcessor

    /** PDF cleanup worker. */
    @Binds
    @IntoSet
    abstract fun bindCleanPdfProcessor(impl: CleanPdfProcessor): ToolProcessor

    /** Text to PDF worker. */
    @Binds
    @IntoSet
    abstract fun bindTextPdfProcessor(impl: TextPdfProcessor): ToolProcessor

    /** Private on-device PDF translation. */
    @Binds
    abstract fun bindTranslation(impl: MlKitPdfTranslation): PdfTranslation

    /** Embedded image and grayscale workers. */
    @Binds
    @IntoSet
    abstract fun bindBatchBProcessor(impl: BatchBProcessor): ToolProcessor

    /** Read-only PDF inventory and statistics. */
    @Binds
    abstract fun bindBatchPdfInspection(impl: PdfBoxBatchInspection): BatchPdfInspection

    /** Phase 18 Pro workers. */
    @Binds
    @IntoSet
    abstract fun bindBatchCProcessor(impl: BatchCProcessor): ToolProcessor

    /** On-device PKCS#12 identity inspection. */
    @Binds
    abstract fun bindSigningCertificates(impl: Pkcs12Certificates): SigningCertificates
}
