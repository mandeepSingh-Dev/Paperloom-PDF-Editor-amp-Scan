/**
 * Receipt handling (core:billing). Filters owned products, verifies completed receipts and acknowledges them.
 */
package com.paperloom.pdf.core.billing

import android.content.Context
import com.android.billingclient.api.Purchase
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.errorOrNull
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Validation result for a Play purchase batch. Kept private to billing because it contains receipts.
 *
 * @property verified completed Play purchases whose signatures matched this app.
 * @property hasPending whether Play reports incomplete payment for an app product.
 * @property rejected a completed receipt for this app failed verification.
 */
internal class PlayPurchaseBatch(
    val verified: List<Purchase>,
    val hasPending: Boolean,
    val rejected: Boolean
)

/**
 * Validates and acknowledges receipts for the configured products.
 *
 * @param context supplies the installed package name.
 * @param config specifies the two recognized product IDs.
 * @param signatures verifies settled purchase data.
 * @param client acknowledges completed purchases with Play.
 * @param dispatchers supplies a worker dispatcher for signature verification.
 */
internal class PlayPurchaseProcessor @Inject constructor(
    @ApplicationContext context: Context,
    config: PlayBillingConfig,
    private val signatures: PlaySignatureVerifier,
    private val client: PlayBillingClient,
    private val dispatchers: DispatcherProvider
) {
    private val packageName = context.packageName
    private val productIds = setOf(config.subscriptionId, config.lifetimeId)

    /** Checks that Play calls are configured for this build. */
    val isConfigured: Boolean get() = signatures.isConfigured && productIds.size == PRODUCT_COUNT &&
        productIds.none(String::isBlank)

    /**
     * Validates [purchases] without promoting pending payments to Pro.
     *
     * @return verified completed receipts and separate pending and invalid indicators.
     */
    suspend fun inspect(purchases: List<Purchase>): PlayPurchaseBatch = withContext(dispatchers.default) {
        val relevant = purchases.filter { receipt ->
            receipt.packageName == packageName && receipt.products.any(productIds::contains)
        }
        val completed = relevant.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        val verified = completed.filter(signatures::verify)
        val pending = relevant.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        PlayPurchaseBatch(verified, pending, rejected = verified.size != completed.size)
    }

    /**
     * Acknowledges every distinct, verified completed purchase in [purchases] that Play has not acknowledged.
     *
     * @return the last E70 failure if any acknowledgement still failed after a retry.
     */
    suspend fun acknowledge(purchases: List<Purchase>): AppError? {
        var failure: AppError? = null
        purchases.distinctBy { it.purchaseToken }.filterNot { it.isAcknowledged }.forEach { purchase ->
            val error = client.acknowledge(purchase).errorOrNull()
            if (error != null) {
                delay(ACK_RETRY_MILLIS)
                failure = client.acknowledge(purchase).errorOrNull() ?: failure
            }
        }
        return failure
    }

    private companion object {
        const val PRODUCT_COUNT = 2
        const val ACK_RETRY_MILLIS = 1_000L
    }
}
