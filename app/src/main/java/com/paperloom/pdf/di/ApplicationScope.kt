/**
 * Qualifier for the process-wide coroutine scope (`:app`, DI, P4.3).
 *
 * Work that must outlive any screen but not the process (startup temp-file cleanup) launches in
 * the `@ApplicationScope CoroutineScope` provided by `CoroutinesModule`.
 */
package com.paperloom.pdf.di

import javax.inject.Qualifier

/** Marks the app-lifetime `CoroutineScope`. */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class ApplicationScope
