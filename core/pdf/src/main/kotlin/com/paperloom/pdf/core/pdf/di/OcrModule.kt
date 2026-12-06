/**
 * OCR bindings (core:pdf, P15.1). Exposes preflight through core:domain and registers the background processor.
 */
package com.paperloom.pdf.core.pdf.di

import com.paperloom.pdf.core.domain.ocr.OcrInspectionRepository
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.pdf.ocr.PdfOcrInspection
import com.paperloom.pdf.core.pdf.tools.OcrProcessor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Binds the OCR preflight and tool processor. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class OcrModule {
    /** @return [inspection] as the domain preflight implementation. */
    @Binds
    abstract fun bindInspection(inspection: PdfOcrInspection): OcrInspectionRepository

    /** @return [processor] in the registered WorkManager processor set. */
    @Binds
    @IntoSet
    abstract fun bindProcessor(processor: OcrProcessor): ToolProcessor
}
