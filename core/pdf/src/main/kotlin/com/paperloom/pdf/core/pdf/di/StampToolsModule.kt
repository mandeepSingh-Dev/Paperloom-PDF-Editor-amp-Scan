/**
 * Hilt bindings for the stamping tools (`core:pdf`, Phase 12).
 *
 * Adds Watermark (P12.4, session 12D) to the `ToolProcessor` set that `ToolWorker` (`core:work`) picks from by
 * `ToolId`. It lives in `core:pdf` because it writes PDFs with PdfBox. Page numbers (P12.5) use the same processor set.
 */
package com.paperloom.pdf.core.pdf.di

import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.pdf.tools.PageNumbersProcessor
import com.paperloom.pdf.core.pdf.tools.WatermarkProcessor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Binds the Phase 12 stamping processors. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class StampToolsModule {

    /** Binds [impl] for Page Numbers (P12.5). */
    @Binds
    @IntoSet
    abstract fun bindPageNumbersProcessor(impl: PageNumbersProcessor): ToolProcessor

    /** Watermark (P12.4). */
    @Binds
    @IntoSet
    abstract fun bindWatermarkProcessor(impl: WatermarkProcessor): ToolProcessor
}
