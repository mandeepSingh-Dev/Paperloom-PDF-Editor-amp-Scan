/**
 * Paywall pricing (:app). Renders eligible Play prices and explicit trial and renewal terms.
 */
package com.paperloom.pdf.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.paperloom.pdf.R
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.domain.billing.ProPlan
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Plan picker and checkout button for [state]; [onEvent] sends actions and [modifier] positions the group. */
@Composable
internal fun PaywallPlans(state: PaywallState, onEvent: (PaywallEvent) -> Unit, modifier: Modifier = Modifier) {
    val error = state.catalogError
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        when {
            state.entitlement.isPro -> Text(
                text = stringResource(R.string.paywall_already_pro),
                color = PaperloomTheme.colors.content,
                style = PaperloomTheme.typography.titleMedium
            )
            state.work == PaywallWork.Loading -> SkeletonLoader()
            error != null -> ErrorView(message = error, onAction = { onEvent(PaywallEvent.Retry) })
            else -> AvailablePlans(state, onEvent)
        }
    }
}

@Composable
private fun AvailablePlans(state: PaywallState, onEvent: (PaywallEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        state.offers.sortedBy { PLAN_ORDER.indexOf(it.plan) }.forEach { offer ->
            OptionCard(
                title = stringResource(offer.plan.labelRes),
                description = planTerms(offer),
                selected = state.selected == offer.plan,
                onClick = { onEvent(PaywallEvent.Select(offer.plan)) },
                enabled = state.work == PaywallWork.Idle,
                value = offer.price
            )
        }
        state.selection?.let { selection ->
            PrimaryButton(
                text = stringResource(selection.ctaRes),
                onClick = { onEvent(PaywallEvent.Buy) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canBuy || state.work == PaywallWork.Launching,
                loading = state.work == PaywallWork.Launching
            )
            Text(
                text = planTerms(selection),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = PaperloomTheme.typography.bodySmall,
                color = PaperloomTheme.colors.contentMuted
            )
        }
    }
}

@Composable
private fun planTerms(offer: ProOffer): String {
    val trial = offer.trialDays
    return when {
        offer.plan == ProPlan.Lifetime -> stringResource(R.string.paywall_lifetime_terms)
        trial != null -> stringResource(R.string.paywall_trial_terms, trial, offer.price)
        offer.plan == ProPlan.Yearly -> stringResource(R.string.paywall_yearly_terms, offer.price)
        else -> stringResource(R.string.paywall_monthly_terms, offer.price)
    }
}

private val PLAN_ORDER = listOf(ProPlan.Yearly, ProPlan.Monthly, ProPlan.Lifetime)

private val ProPlan.labelRes: Int get() = when (this) {
    ProPlan.Monthly -> R.string.paywall_monthly
    ProPlan.Yearly -> R.string.paywall_yearly
    ProPlan.Lifetime -> R.string.paywall_lifetime
}

private val ProOffer.ctaRes: Int get() = when {
    trialDays != null -> R.string.paywall_start_trial
    plan == ProPlan.Monthly -> R.string.paywall_buy_monthly
    plan == ProPlan.Yearly -> R.string.paywall_buy_yearly
    else -> R.string.paywall_buy_lifetime
}
