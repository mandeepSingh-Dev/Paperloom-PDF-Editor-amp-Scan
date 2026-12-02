/**
 * Hilt module binding the [Logger] facade to [TimberLogger] for the whole app (`:app`, DI, P1.7).
 *
 * Any class in any module can then take `logger: Logger` in its `@Inject` constructor.
 */
package com.paperloom.pdf.di

import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.logging.TimberLogger
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Provides the app-wide [Logger]. */
@Module
@InstallIn(SingletonComponent::class)
abstract class LoggingModule {

    /** Every `Logger` injection receives the singleton [TimberLogger]. */
    @Binds
    abstract fun bindLogger(impl: TimberLogger): Logger
}
