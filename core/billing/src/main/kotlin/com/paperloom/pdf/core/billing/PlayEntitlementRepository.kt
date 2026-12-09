/**
 * Play entitlement repository (core:billing). Reconciles active ownership, cached access and purchase updates.
 */
package com.paperloom.pdf.core.billing

import android.app.Activity
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.Purchase
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import com.paperloom.pdf.core.domain.billing.ProEntitlement
import com.paperloom.pdf.core.domain.billing.ProOffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Singleton that reconciles Play callbacks and foreground refreshes in order.
 *
 * @param client communicates with Play.
 * @param cache stores the last verified ownership bit.
 * @param processor validates and acknowledges Play receipts.
 * @param catalog loads the eligible purchase choices.
 * @param checkoutAnalytics correlates successful Play callbacks with the active checkout.
 * @param dispatchers provides the dispatcher for the process-lifetime callback collector.
 */
@Singleton
internal class PlayEntitlementRepository @Inject constructor(
    private val client: PlayBillingClient,
    private val cache: EntitlementCache,
    private val processor: PlayPurchaseProcessor,
    private val catalog: PlayOfferCatalog,
    dispatchers: DispatcherProvider,
    private val checkoutAnalytics: CheckoutAnalytics
) : EntitlementRepository {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
    private val reconciliation = Mutex()
    private val state = MutableStateFlow(ProEntitlement())
    private val errors = MutableSharedFlow<AppError>(extraBufferCapacity = 1)
    private var cachedPro = false

    /** Current tool and ad access. Billing reconciliation keeps the verified state separately. */
    override val entitlement = DevelopmentPro.observe(state, scope)

    /** Catalogue errors from purchase updates or acknowledged purchase processing. */
    override val purchaseErrors = errors.asSharedFlow()

    init {
        scope.launch { client.updates.collect { handleUpdate(it) } }
    }

    /** @return current localized plan choices, or E70 when billing is unavailable. */
    override suspend fun offers(): AppResult<List<ProOffer>> =
        if (processor.isConfigured) catalog.load().map { choices -> choices.map(PlayOffer::offer) }
        else AppResult.Failure(AppError.BillingUnavailable())

    /** @return refreshed ownership, or E70/E72 while retaining verified information. */
    override suspend fun refresh(): AppResult<ProEntitlement> = reconciliation.withLock { reconcile() }

    /** @return ownership after rechecking Play, or the matching billing catalogue error. */
    override suspend fun restore(): AppResult<ProEntitlement> = refresh().flatMap { current ->
        when {
            current.isPro -> AppResult.Success(current)
            current.hasPendingPurchase -> AppResult.Failure(AppError.PurchasePending())
            else -> AppResult.Failure(AppError.NothingToRestore())
        }
    }

    /**
     * Launches the Play confirmation UI for [offer] on [activity].
     *
     * @return success once Play opens the flow, or E70/E72 if the launch or price check fails.
     */
    suspend fun purchase(activity: Activity, offer: ProOffer): AppResult<Unit> {
        if (!processor.isConfigured) return AppResult.Failure(AppError.BillingUnavailable())
        return when (val result = catalog.load()) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                // Never silently substitute a paid offer if trial eligibility or price changed.
                val choice = result.value.firstOrNull { it.offer == offer }
                if (choice == null) AppResult.Failure(AppError.PurchaseFailed())
                else launchCheckout(activity, choice)
            }
        }
    }

    private suspend fun launchCheckout(activity: Activity, choice: PlayOffer): AppResult<Unit> {
        val attempt = checkoutAnalytics.begin(choice.offer.plan)
        var accepted = false
        try {
            return client.launch(activity, choice.params).flatMap { code ->
                accepted = code == BillingResponseCode.OK
                launchResult(code)
            }
        } finally {
            if (!accepted) checkoutAnalytics.clear(attempt)
        }
    }

    private suspend fun handleUpdate(update: PlayPurchaseUpdate) {
        if (update.code != BillingResponseCode.OK) checkoutAnalytics.cancel()
        val error = when (update.code) {
            BillingResponseCode.OK -> reconcileCallback(update.purchases, reportCheckout = true).errorOrNull()
            BillingResponseCode.ITEM_ALREADY_OWNED ->
                reconcileCallback(update.purchases, reportCheckout = false).errorOrNull()

            BillingResponseCode.USER_CANCELED -> null
            else -> AppError.PurchaseFailed()
        }
        error?.let { errors.tryEmit(it) }
    }

    private suspend fun reconcileCallback(
        observed: List<Purchase>,
        reportCheckout: Boolean
    ): AppResult<ProEntitlement> {
        val result = reconciliation.withLock { reconcile(observed, reportCheckout) }
        val finished = observed.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        // The UI callback can precede ownership appearing in Play's query response.
        return if (finished && result.getOrNull()?.isPro == false) {
            delay(OWNERSHIP_PROPAGATION_MILLIS)
            refresh()
        } else {
            result
        }
    }

    private suspend fun reconcile(
        observed: List<Purchase> = emptyList(),
        reportCheckout: Boolean = false
    ): AppResult<ProEntitlement> {
        if (!state.value.hasLoaded) {
            // Never expose cached Pro if the licensing configuration is missing.
            cachedPro = processor.isConfigured && cache.read()
            state.value = ProEntitlement(isPro = cachedPro, hasLoaded = true)
        }
        if (!processor.isConfigured) return AppResult.Failure(AppError.BillingUnavailable())

        val (subscriptions, products) = coroutineScope {
            val subs = async { client.purchases(ProductType.SUBS) }
            val inApp = async { client.purchases(ProductType.INAPP) }
            subs.await() to inApp.await()
        }
        val verified = processor.inspect(subscriptions.getOrNull().orEmpty() + products.getOrNull().orEmpty())
        val callback = processor.inspect(observed)
        if (reportCheckout) checkoutAnalytics.complete(callback.verified)
        val fetchError = subscriptions.errorOrNull() ?: products.errorOrNull()
        if (fetchError == null) {
            publish(verified, callback.hasPending)
        }
        // Ack a verified callback even if either authoritative query timed out or is catching up.
        val acknowledgementError = processor.acknowledge(verified.verified + callback.verified)
        acknowledgementError?.let { errors.tryEmit(it) }
        val error = fetchError ?: AppError.PurchaseFailed().takeIf { verified.rejected || callback.rejected }
        return if (error == null) AppResult.Success(state.value) else AppResult.Failure(error)
    }

    private suspend fun publish(batch: PlayPurchaseBatch, pendingCallback: Boolean) {
        val updated = ProEntitlement(
            isPro = batch.verified.isNotEmpty(),
            hasPendingPurchase = batch.hasPending || pendingCallback,
            hasLoaded = true
        )
        state.value = updated
        if (updated.isPro != cachedPro) {
            val error = cache.write(updated.isPro)
            if (error == null) cachedPro = updated.isPro else errors.tryEmit(error)
        }
    }

    private suspend fun launchResult(code: Int): AppResult<Unit> = when (code) {
        BillingResponseCode.OK, BillingResponseCode.USER_CANCELED -> AppResult.Success(Unit)
        BillingResponseCode.ITEM_ALREADY_OWNED -> restore().map { Unit }
        BillingResponseCode.BILLING_UNAVAILABLE, BillingResponseCode.SERVICE_DISCONNECTED ->
            AppResult.Failure(AppError.BillingUnavailable())

        else -> AppResult.Failure(AppError.PurchaseFailed())
    }

    private companion object {
        const val OWNERSHIP_PROPAGATION_MILLIS = 1_000L
    }
}
