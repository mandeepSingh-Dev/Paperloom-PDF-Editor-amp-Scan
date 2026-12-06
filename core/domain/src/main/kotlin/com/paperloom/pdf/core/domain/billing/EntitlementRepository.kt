/**
 * Billing contract (core:domain). Exposes Play plans and ownership without Android or Play SDK types.
 */
package com.paperloom.pdf.core.domain.billing

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The purchase options Paperloom can show. */
enum class ProPlan { Monthly, Yearly, Lifetime }

/**
 * An offer currently available to this Play account.
 *
 * @property plan which purchase option it represents.
 * @property price Play's localized price, including currency. For subscriptions this is the renewal price.
 * @property trialDays number of free days offered before renewal; null if no eligible trial was returned.
 */
data class ProOffer(val plan: ProPlan, val price: String, val trialDays: Int? = null)

/**
 * Latest known Pro entitlement.
 *
 * @property isPro a verified purchased plan grants access.
 * @property hasPendingPurchase Play reports an incomplete payment.
 * @property hasLoaded the local cache or Play has supplied an initial answer.
 */
data class ProEntitlement(
    val isPro: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val hasLoaded: Boolean = false
)

/** Device-verified Play entitlement, with an offline cache. */
interface EntitlementRepository {
    /** The current ownership state. Cached Pro may be emitted before Play responds. */
    val entitlement: StateFlow<ProEntitlement>

    /** Unexpected Play purchase or acknowledgement failures, as catalogue errors. */
    val purchaseErrors: Flow<AppError>

    /** @return purchasable offers at current Play prices, or E70 if Play is unavailable. */
    suspend fun offers(): AppResult<List<ProOffer>>

    /**
     * Reconciles active Play purchases. A failed query leaves the last known ownership available.
     *
     * @return the refreshed entitlement, or E70/E72 if a query or purchase verification fails.
     */
    suspend fun refresh(): AppResult<ProEntitlement>

    /** @return restored entitlement, E71 if payment is pending, E73 if nothing owns Pro, or a refresh error. */
    suspend fun restore(): AppResult<ProEntitlement>
}
