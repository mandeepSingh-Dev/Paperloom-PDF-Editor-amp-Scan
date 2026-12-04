/**
 * Hilt bindings for the size & security tools (`core:pdf`, Phase 9).
 *
 * Adds Compress (P9.1), Protect (P9.2) and Unlock (P9.3) to the `ToolProcessor` set that
 * `ToolWorker` (`core:work`) picks from by `ToolId`, and binds the Compress screen's estimates
 * (`CompressRepository`). They live in `core:pdf` because they need PdfBox. The passwords Protect
 * and Unlock need come from `ToolSecretStore` (bound in `core:data`, ADR-010).
 */
package com.paperloom.pdf.core.pdf.di

import com.paperloom.pdf.core.domain.tool.CompressRepository
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.pdf.tools.CompressProcessor
import com.paperloom.pdf.core.pdf.tools.ProtectProcessor
import com.paperloom.pdf.core.pdf.tools.UnlockProcessor
import com.paperloom.pdf.core.pdf.tools.compress.PdfBoxCompressRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Binds the Phase 9 processors and the compression estimates. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class SecurityToolsModule {

    /** Compress (P9.1). */
    @Binds
    @IntoSet
    abstract fun bindCompressProcessor(impl: CompressProcessor): ToolProcessor

    /** Protect (P9.2). */
    @Binds
    @IntoSet
    abstract fun bindProtectProcessor(impl: ProtectProcessor): ToolProcessor

    /** Unlock (P9.3). */
    @Binds
    @IntoSet
    abstract fun bindUnlockProcessor(impl: UnlockProcessor): ToolProcessor

    /** The Compress screen's size estimates (P9.1). */
    @Binds
    abstract fun bindCompressRepository(impl: PdfBoxCompressRepository): CompressRepository
}
