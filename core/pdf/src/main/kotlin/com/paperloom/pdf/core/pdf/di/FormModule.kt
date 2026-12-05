/**
 * Hilt binding for form fill (`core:pdf`, P12.3).
 *
 * Binds `core:domain`'s [FormRepository] to the PdfBox implementation (`form/PdfBoxFormRepository`), used by the
 * form fill screen in `feature:sign`. A module of its own so `PdfModule` stays under detekt's function limit.
 */
package com.paperloom.pdf.core.pdf.di

import com.paperloom.pdf.core.domain.form.FormRepository
import com.paperloom.pdf.core.pdf.form.PdfBoxFormRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the form fill repository. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class FormModule {

    /** Reads and fills AcroForm fields with PdfBox (P12.3). */
    @Binds
    @Singleton
    abstract fun bindFormRepository(impl: PdfBoxFormRepository): FormRepository
}
