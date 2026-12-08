/**
 * Correlates this process's checkout choices with verified Play purchase callbacks in core:billing.
 */
package com.paperloom.pdf.core.billing

import com.android.billingclient.api.Purchase
import com.paperloom.pdf.core.domain.analytics.PurchaseReporter
import com.paperloom.pdf.core.domain.billing.ProPlan
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

/**
 * Reports a checkout once, after a verified callback matches its product.
 * @param config maps app plans to configured Play products.
 * @param reporter receives only the matched plan.
 */
internal class CheckoutAnalytics @Inject constructor(
    private val config: PlayBillingConfig,
    private val reporter: PurchaseReporter
) {
    /** Identity of one local checkout, carrying its chosen [plan]. */
    class Attempt(val plan: ProPlan)

    private val current = AtomicReference<Attempt?>(null)

    /** Remembers [plan] before Play can deliver a callback. Returns the new attempt identity. */
    fun begin(plan: ProPlan): Attempt = Attempt(plan).also(current::set)

    /** Clears [attempt] if it still owns the current checkout. */
    fun clear(attempt: Attempt) {
        current.compareAndSet(attempt, null)
    }

    /** Clears a cancelled or failed checkout. */
    fun cancel() {
        current.set(null)
    }

    /** Reports the active checkout only when [verified] contains its purchased product. */
    fun complete(verified: List<Purchase>) {
        val attempt = current.get() ?: return
        val product = if (attempt.plan == ProPlan.Lifetime) config.lifetimeId else config.subscriptionId
        if (verified.any { product in it.products } && current.compareAndSet(attempt, null)) {
            reporter.recordPurchase(attempt.plan)
        }
    }
}
