/**
 * Hilt module providing the app-wide [DispatcherProvider] (`:app`, DI, P2.1).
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

/** Provides production coroutine dispatchers. */
@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {

    /** The real IO/Default/Main dispatchers. */
    @Provides
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider
}
