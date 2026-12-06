/**
 * Play SDK adapter (core:billing). Owns one BillingClient and converts bounded callbacks into app results.
 */
package com.paperloom.pdf.core.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ThrowableMapper
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * SDK purchase update. Kept internal because [purchases] holds sensitive Play receipts.
 *
 * @property code Play response code.
 * @property purchases any receipts included by Play.
 */
internal class PlayPurchaseUpdate(val code: Int, val purchases: List<Purchase>)

/**
 * Process-wide SDK client. Call from the singleton billing repository.
 *
 * @param context application context for Play.
 * @param dispatchers main dispatcher for client setup and launching Play UI.
 */
internal class PlayBillingClient @Inject constructor(
    @ApplicationContext context: Context,
    private val dispatchers: DispatcherProvider
) {
    private val channel = Channel<PlayPurchaseUpdate>(Channel.UNLIMITED)
    private val connection = Mutex()
    private val client by lazy {
        BillingClient.newBuilder(context)
            .setListener { result, purchases ->
                channel.trySend(PlayPurchaseUpdate(result.responseCode, purchases.orEmpty()))
            }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
    }

    /** Purchase callbacks are delivered in order to the repository. */
    val updates = channel.receiveAsFlow()

    /** @return purchases of [type] from Play, or E70 on disconnect, timeout, or failed query. */
    suspend fun purchases(type: String): AppResult<List<Purchase>> = whenConnected {
        val params = QueryPurchasesParams.newBuilder().setProductType(type).build()
        awaitResponse { finish ->
            client.queryPurchasesAsync(params) { result, purchases -> finish(result.toResult(purchases)) }
        }
    }

    /** @return eligible details for [products], or E70 when querying Play fails. */
    suspend fun details(
        products: List<QueryProductDetailsParams.Product>
    ): AppResult<List<ProductDetails>> = whenConnected {
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        awaitResponse { finish ->
            client.queryProductDetailsAsync(params) { result, response ->
                finish(result.toResult(response.productDetailsList))
            }
        }
    }

    /** @return success if Play acknowledges [purchase], or E70 so it can be retried. */
    suspend fun acknowledge(purchase: Purchase): AppResult<Unit> = whenConnected {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        awaitResponse { finish ->
            client.acknowledgePurchase(params) { result -> finish(result.toResult(Unit)) }
        }
    }

    /** @return Play's launch response for [params] on [activity], or E70 if it cannot start. */
    suspend fun launch(activity: Activity, params: BillingFlowParams): AppResult<Int> = whenConnected {
        if (activity.isFinishing || activity.isDestroyed) AppResult.Failure(AppError.PurchaseFailed())
        else AppResult.Success(client.launchBillingFlow(activity, params).responseCode)
    }

    private suspend fun <T> whenConnected(operation: suspend () -> AppResult<T>): AppResult<T> =
        withContext(dispatchers.main) {
            when (val result = runCatchingApp(ThrowableMapper { AppError.BillingUnavailable(it) }) {
                if (connect()) operation() else AppResult.Failure(AppError.BillingUnavailable())
            }) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> result
            }
        }

    private suspend fun connect(): Boolean = connection.withLock {
        if (client.isReady) {
            true
        } else {
            val setup = awaitResponse<Unit> { finish ->
                client.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        finish(result.toResult(Unit))
                    }

                    override fun onBillingServiceDisconnected() = Unit
                })
            }
            setup is AppResult.Success
        }
    }

    private suspend fun <T> awaitResponse(start: ((AppResult<T>) -> Unit) -> Unit): AppResult<T> =
        withTimeoutOrNull(CALL_TIMEOUT_MILLIS) {
            suspendCancellableCoroutine { continuation ->
                start { result -> if (continuation.isActive) continuation.resume(result) }
            }
        } ?: AppResult.Failure(AppError.BillingUnavailable())

    private fun <T> BillingResult.toResult(value: T): AppResult<T> =
        if (responseCode == BillingClient.BillingResponseCode.OK) AppResult.Success(value)
        else AppResult.Failure(AppError.BillingUnavailable())

    private companion object {
        const val CALL_TIMEOUT_MILLIS = 15_000L
    }
}
