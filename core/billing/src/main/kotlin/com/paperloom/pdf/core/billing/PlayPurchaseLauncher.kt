/**
 * Android billing entry point (core:billing). Lets the app pass an Activity without exposing Play SDK types.
 */
package com.paperloom.pdf.core.billing

import android.app.Activity
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.billing.ProOffer
import javax.inject.Inject

/**
 * Activity-bound launcher for the Play confirmation screen.
 *
 * @param repository current Play billing engine.
 */
class PlayPurchaseLauncher @Inject internal constructor(private val repository: PlayEntitlementRepository) {
    /**
     * Starts Play checkout for the [offer] last shown to the user, using [activity].
     *
     * @return success if Play accepts the launch, or E70/E72 if unavailable or the offer changed.
     * Completion is reflected by the entitlement repository.
     */
    suspend fun launch(activity: Activity, offer: ProOffer): AppResult<Unit> = repository.purchase(activity, offer)
}
