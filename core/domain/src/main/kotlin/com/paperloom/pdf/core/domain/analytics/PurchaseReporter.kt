/**
 * Verified purchase reporting contract in core:domain. The app provides the opt-in implementation.
 */
package com.paperloom.pdf.core.domain.analytics

import com.paperloom.pdf.core.domain.billing.ProPlan

/** Receives verified purchases matched to an in-app checkout. */
fun interface PurchaseReporter {
    /**
     * Records the completed checkout's plan.
     * @param plan fixed monthly, yearly or lifetime plan.
     */
    fun recordPurchase(plan: ProPlan)
}
