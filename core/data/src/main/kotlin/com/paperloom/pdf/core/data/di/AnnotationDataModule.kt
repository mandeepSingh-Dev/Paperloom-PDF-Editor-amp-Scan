/**
 * Hilt bindings for Annotate's persistence (`core:data`, P11.6 save flow).
 *
 * Kept apart from `DataModule` so that module stays within the function-count limit; installed in
 * the same singleton component.
 */
package com.paperloom.pdf.core.data.di

import com.paperloom.pdf.core.data.annotation.FileAnnotationDraftRepository
import com.paperloom.pdf.core.domain.annotation.AnnotationDraftRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds `core:domain` annotation contracts to their `core:data` implementations. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class AnnotationDataModule {

    /** Annotate's auto-saved draft, one folder per document in app-private storage (P11.6). */
    @Binds
    @Singleton
    abstract fun bindAnnotationDrafts(impl: FileAnnotationDraftRepository): AnnotationDraftRepository
}
