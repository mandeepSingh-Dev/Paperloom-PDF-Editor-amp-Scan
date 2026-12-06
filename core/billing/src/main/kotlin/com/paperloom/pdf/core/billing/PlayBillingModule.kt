/**
 * Billing dependency bindings (core:billing). Gives application and feature code one entitlement source.
 */
package com.paperloom.pdf.core.billing

import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the device-verified Play implementation. */
@Module
@InstallIn(SingletonComponent::class)
internal interface PlayBillingModule {
    /** @return [repository] as the platform-neutral entitlement dependency. */
    @Binds
    fun bindEntitlementRepository(repository: PlayEntitlementRepository): EntitlementRepository
}
