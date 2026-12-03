/**
 * Hilt bindings of the tool job system (`core:work`, P7.5).
 *
 * Binds [ToolJobRepository] to WorkManager and adds this module's processors to the
 * `Set<ToolProcessor>` that `ToolWorker` picks from. Tool modules add their own processors the same
 * way (`@Binds @IntoSet`). `DispatcherProvider`, `Logger`, `TimeSource` and the file/PDF
 * repositories come from the app's, core:data's and core:pdf's modules.
 */
package com.paperloom.pdf.core.work.di

import com.paperloom.pdf.core.domain.tool.ToolJobRepository
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.work.WorkManagerToolJobRepository
import com.paperloom.pdf.core.work.copy.CopyPdfProcessor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

/** Tool job bindings. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class WorkModule {

    /** Tool jobs run on WorkManager. */
    @Binds
    @Singleton
    abstract fun bindToolJobRepository(impl: WorkManagerToolJobRepository): ToolJobRepository

    /** Developer Copy PDF / Copy PDF (fails) (session 7B). */
    @Binds
    @IntoSet
    abstract fun bindCopyPdfProcessor(impl: CopyPdfProcessor): ToolProcessor
}
