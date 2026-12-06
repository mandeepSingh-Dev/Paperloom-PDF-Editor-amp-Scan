/**
 * Application billing configuration (:app). Wires the Play Console catalog into core:billing at build time.
 */
package com.paperloom.pdf.di

import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.core.billing.PlayBillingConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the Play configuration for this application variant. */
@Module
@InstallIn(SingletonComponent::class)
internal object PlayCatalogModule {
    /** @return configured Play catalog and public licensing key for this build. */
    @Provides
    @Singleton
    fun providePlayBillingConfig(): PlayBillingConfig = PlayBillingConfig(
        subscriptionId = BuildConfig.PLAY_SUBSCRIPTION_ID,
        monthlyBasePlanId = BuildConfig.PLAY_MONTHLY_BASE_PLAN_ID,
        yearlyBasePlanId = BuildConfig.PLAY_YEARLY_BASE_PLAN_ID,
        yearlyTrialOfferId = BuildConfig.PLAY_YEARLY_TRIAL_OFFER_ID,
        lifetimeId = BuildConfig.PLAY_LIFETIME_ID,
        licensingPublicKey = BuildConfig.PLAY_LICENSING_PUBLIC_KEY
    )
}
