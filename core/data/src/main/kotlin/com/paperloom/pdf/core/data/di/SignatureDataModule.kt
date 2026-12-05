/**
 * Hilt bindings for saved signatures (`core:data`, P12.1 signature pad).
 *
 * Kept apart from `DataModule` so that module stays within the function-count limit; installed in
 * the same singleton component. The Room index it builds on (`SignatureIndexRepository`) is bound
 * in `DataModule`.
 */
package com.paperloom.pdf.core.data.di

import com.paperloom.pdf.core.data.signature.FileSignatureRepository
import com.paperloom.pdf.core.domain.signature.SignatureRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds `core:domain`'s signature contract to its `core:data` implementation. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class SignatureDataModule {

    /** Signature PNG + strokes files in app-private storage, registered in the Room index (P12.1). */
    @Binds
    @Singleton
    abstract fun bindSignatures(impl: FileSignatureRepository): SignatureRepository
}
