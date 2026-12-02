/**
 * Hilt module providing the app-wide [DispatcherProvider] (`:app`, DI, P2.1) and the
 * `@ApplicationScope` coroutine scope (P4.3).
 *
 * Repositories and use cases inject `DispatcherProvider` instead of using `Dispatchers.*`
 * directly, so tests can pass `TestDispatcherProvider` from `core:testing`.
 */
package com.paperloom.pdf.di

import com.paperloom.pdf.core.common.coroutines.DefaultDispatcherProvider
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/** Provides production coroutine dispatchers. */
@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {

    /** The real IO/Default/Main dispatchers. */
    @Provides
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider

    /**
     * Scope that lives as long as the process. `SupervisorJob` so one failing task (e.g. a
     * cleanup) doesn't cancel the others; `default` dispatcher because launched work switches to
     * IO itself inside repositories.
     */
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(dispatchers: DispatcherProvider): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.default)
}
