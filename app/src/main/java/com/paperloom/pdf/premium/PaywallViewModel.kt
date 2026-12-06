/**
 * Paywall state (:app). Reads current Play prices and ownership and coordinates checkout and restore.
 */
package com.paperloom.pdf.premium

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import com.paperloom.pdf.core.domain.billing.ProEntitlement
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.domain.billing.ProPlan
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** The mutually exclusive actions that temporarily disable plan selection. */
internal enum class PaywallWork { Idle, Loading, Launching, Restoring }

/**
 * Paywall presentation state.
 *
 * @property offers the currently eligible Play offers.
 * @property selected plan selected by the user.
 * @property entitlement known Pro and pending payment state.
 * @property work current operation.
 * @property catalogError why the offers could not be loaded.
 * @property actionError error from checkout or restore.
 */
@Immutable
internal data class PaywallState(
    val offers: List<ProOffer> = emptyList(),
    val selected: ProPlan = ProPlan.Yearly,
    val entitlement: ProEntitlement = ProEntitlement(),
    val work: PaywallWork = PaywallWork.Loading,
    val catalogError: UiMessage? = null,
    val actionError: UiMessage? = null
) {
    /** Offer matching the user's choice. */
    val selection: ProOffer? get() = offers.firstOrNull { it.plan == selected }

    /** Whether this account can start checkout from the current state. */
    val canBuy: Boolean get() = work == PaywallWork.Idle && entitlement.hasLoaded &&
        !entitlement.isPro && !entitlement.hasPendingPurchase && selection != null
}

/** Paywall inputs and checkout outcome. */
internal sealed interface PaywallEvent {
    /** Selects [plan] when it is eligible. */
    data class Select(val plan: ProPlan) : PaywallEvent

    /** Records the Play UI launch [result]. */
    data class CheckoutResult(val result: AppResult<Unit>) : PaywallEvent

    /** Requests newer prices. */
    data object Retry : PaywallEvent

    /** Starts checkout for the selected offer. */
    data object Buy : PaywallEvent

    /** Rechecks the current Play account for previously purchased Pro. */
    data object Restore : PaywallEvent

    /** Dismisses an action message. */
    data object DismissError : PaywallEvent
}

/** One-off actions owned by the current paywall destination. */
internal sealed interface PaywallEffect {
    /** Launches Android checkout for [offer]. */
    data class Checkout(val offer: ProOffer) : PaywallEffect

    /** Shows the welcome screen after newly verified Pro. */
    data object Welcome : PaywallEffect
}

/**
 * Holds Play offers and responds to purchases or restore.
 *
 * @param billing reads Play offers and observes verified entitlement.
 * @param savedState preserves whether the paywall initiated the upgrade while Play was open.
 */
@HiltViewModel
internal class PaywallViewModel @Inject constructor(
    private val billing: EntitlementRepository,
    private val savedState: SavedStateHandle
) : BaseViewModel<PaywallState, PaywallEvent, PaywallEffect>(PaywallState(entitlement = billing.entitlement.value)) {

    init {
        viewModelScope.launch {
            billing.entitlement.collect { entitlement ->
                setState { copy(entitlement = entitlement) }
                if (entitlement.isPro && savedState.get<Boolean>(AWAITING_UPGRADE) == true) {
                    savedState[AWAITING_UPGRADE] = false
                    sendEffect(PaywallEffect.Welcome)
                }
            }
        }
        viewModelScope.launch {
            billing.purchaseErrors.collect { error -> setState { copy(actionError = error.toUiMessage()) } }
        }
        loadOffers()
    }

    /** Routes a paywall [event] to its state or Play operation. */
    override fun onEvent(event: PaywallEvent) {
        when (event) {
            is PaywallEvent.Select -> if (currentState.work == PaywallWork.Idle) {
                setState { copy(selected = event.plan) }
            }
            is PaywallEvent.CheckoutResult -> finishCheckout(event.result)
            PaywallEvent.Retry -> if (currentState.work == PaywallWork.Idle) loadOffers()
            PaywallEvent.Buy -> if (currentState.canBuy) currentState.selection?.let(::checkout)
            PaywallEvent.Restore -> if (currentState.work == PaywallWork.Idle) restore()
            PaywallEvent.DismissError -> setState { copy(actionError = null) }
        }
    }

    private fun loadOffers() {
        setState { copy(work = PaywallWork.Loading, catalogError = null) }
        viewModelScope.launch {
            when (val result = billing.offers()) {
                is AppResult.Failure -> setState {
                    copy(work = PaywallWork.Idle, catalogError = result.error.toUiMessage())
                }
                is AppResult.Success -> showOffers(result.value)
            }
        }
    }

    private fun showOffers(offers: List<ProOffer>) {
        setState {
            val initial = offers.firstOrNull { it.plan == selected } ?: offers.firstOrNull()
            copy(
                work = PaywallWork.Idle,
                offers = offers,
                selected = initial?.plan ?: ProPlan.Yearly,
                catalogError = AppError.BillingUnavailable().toUiMessage().takeIf { offers.isEmpty() }
            )
        }
    }

    private fun checkout(offer: ProOffer) {
        savedState[AWAITING_UPGRADE] = true
        setState { copy(work = PaywallWork.Launching, actionError = null) }
        sendEffect(PaywallEffect.Checkout(offer))
    }

    private fun finishCheckout(result: AppResult<Unit>) {
        val error = (result as? AppResult.Failure)?.error
        if (error != null) savedState[AWAITING_UPGRADE] = false
        setState { copy(work = PaywallWork.Idle, actionError = error?.toUiMessage()) }
        if (error is AppError.PurchaseFailed) loadOffers()
    }

    private fun restore() {
        savedState[AWAITING_UPGRADE] = !currentState.entitlement.isPro
        setState { copy(work = PaywallWork.Restoring, actionError = null) }
        viewModelScope.launch {
            val error = (billing.restore() as? AppResult.Failure)?.error
            if (error != null && error !is AppError.PurchasePending) savedState[AWAITING_UPGRADE] = false
            setState { copy(work = PaywallWork.Idle, actionError = error?.toUiMessage()) }
        }
    }

    private companion object {
        const val AWAITING_UPGRADE = "paywall.awaitingUpgrade"
    }
}
