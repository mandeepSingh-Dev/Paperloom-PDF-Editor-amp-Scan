/**
 * Play offer selection (core:billing). Maps configured products and account-eligible prices to the domain catalog.
 */
package com.paperloom.pdf.core.billing

import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.QueryProductDetailsParams
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.domain.billing.ProPlan
import javax.inject.Inject

/**
 * Priced Play offer used to launch the purchase flow.
 *
 * @property offer user-facing price and trial.
 * @property params Play UI parameters for this exact offer.
 */
internal class PlayOffer(val offer: ProOffer, val params: BillingFlowParams)

/**
 * Selects known plans and rejects unexpected pricing phases.
 *
 * @param config configured product and offer IDs.
 * @param client Play catalog query adapter.
 */
internal class PlayOfferCatalog @Inject constructor(
    private val config: PlayBillingConfig,
    private val client: PlayBillingClient
) {
    /** @return each eligible offer, or E70 if the Play catalog cannot be loaded. */
    suspend fun load(): AppResult<List<PlayOffer>> = client.details(
        listOf(product(config.subscriptionId, ProductType.SUBS), product(config.lifetimeId, ProductType.INAPP))
    ).map { details ->
        val subscriptionDetails = details.firstOrNull {
            it.productId == config.subscriptionId && it.productType == ProductType.SUBS
        }
        val lifetimeDetails = details.firstOrNull {
            it.productId == config.lifetimeId && it.productType == ProductType.INAPP
        }
        listOfNotNull(
            subscriptionDetails?.let { monthly(it) },
            subscriptionDetails?.let { yearly(it) },
            lifetimeDetails?.let { lifetime(it) }
        )
    }

    private fun monthly(details: ProductDetails): PlayOffer? =
        basePlan(details, config.monthlyBasePlanId, MONTH_PERIOD)?.let { (offer, price) ->
            build(details, offer.offerToken, ProOffer(ProPlan.Monthly, price))
        }

    private fun yearly(details: ProductDetails): PlayOffer? {
        val eligibleTrial = details.subscriptionOfferDetails.orEmpty().firstOrNull {
            it.basePlanId == config.yearlyBasePlanId && it.offerId == config.yearlyTrialOfferId
        }
        return eligibleTrial?.let { trial ->
            trialPrice(trial)?.let { price ->
                build(details, trial.offerToken, ProOffer(ProPlan.Yearly, price, TRIAL_DAYS))
            }
        } ?: basePlan(details, config.yearlyBasePlanId, YEAR_PERIOD)?.let { (offer, price) ->
            build(details, offer.offerToken, ProOffer(ProPlan.Yearly, price))
        }
    }

    private fun lifetime(details: ProductDetails): PlayOffer? {
        val offer = details.oneTimePurchaseOfferDetailsList.orEmpty().singleOrNull {
            it.offerId == null && it.rentalDetails == null && it.preorderDetails == null
        }
        val token = offer?.offerToken ?: return null
        return build(details, token, ProOffer(ProPlan.Lifetime, offer.formattedPrice))
    }

    private fun basePlan(
        details: ProductDetails,
        planId: String,
        period: String
    ): Pair<ProductDetails.SubscriptionOfferDetails, String>? =
        details.subscriptionOfferDetails.orEmpty().firstOrNull { it.basePlanId == planId && it.offerId == null }
            ?.let { offer ->
                val phase = offer.pricingPhases.pricingPhaseList.singleOrNull()
                phase?.let { renewalPrice(it, period) }?.let { offer to it }
            }

    private fun trialPrice(offer: ProductDetails.SubscriptionOfferDetails): String? {
        val phases = offer.pricingPhases.pricingPhaseList
        val trial = phases.firstOrNull()
        val hasTrial = trial != null && trial.priceAmountMicros == 0L &&
            trial.billingPeriod in TRIAL_PERIODS && trial.billingCycleCount == 1
        return if (phases.size == TRIAL_PHASE_COUNT && hasTrial) renewalPrice(phases.last(), YEAR_PERIOD) else null
    }

    private fun renewalPrice(phase: ProductDetails.PricingPhase, period: String): String? =
        phase.formattedPrice.takeIf {
            phase.billingPeriod == period &&
                phase.recurrenceMode == ProductDetails.RecurrenceMode.INFINITE_RECURRING
        }

    private fun product(id: String, type: String): QueryProductDetailsParams.Product =
        QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(type).build()

    private fun build(details: ProductDetails, token: String, offer: ProOffer): PlayOffer {
        val product = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(token)
            .build()
        return PlayOffer(offer, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product)).build())
    }

    private companion object {
        const val MONTH_PERIOD = "P1M"
        const val YEAR_PERIOD = "P1Y"
        const val TRIAL_DAYS = 7
        const val TRIAL_PHASE_COUNT = 2
        val TRIAL_PERIODS = setOf("P7D", "P1W")
    }
}
