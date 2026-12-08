/**
 * Paywall screen (:app). Shows Play prices, pending and restore states, and the bundled legal documents.
 */
package com.paperloom.pdf.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.about.AboutDocument
import com.paperloom.pdf.about.AboutEvent
import com.paperloom.pdf.about.AboutReader
import com.paperloom.pdf.about.AboutViewModel
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.billing.ProEntitlement
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.domain.billing.ProPlan
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Hosts the subscription choices and checkout actions.
 *
 * @param onClose returns to the previous destination.
 * @param onWelcome opens the welcome screen after verified Pro.
 * @param onPurchase launches Play checkout for the displayed offer.
 * @param onErrorShown receives the catalogue code of a displayed paywall error.
 * @param modifier applied to the screen.
 * @param viewModel Paywall state holder.
 * @param legalViewModel reads bundled terms and privacy policy.
 */
@Composable
internal fun PaywallScreen(
    onClose: () -> Unit,
    onWelcome: () -> Unit,
    onPurchase: suspend (ProOffer) -> AppResult<Unit>,
    modifier: Modifier = Modifier,
    viewModel: PaywallViewModel = hiltViewModel(),
    legalViewModel: AboutViewModel = hiltViewModel(),
    onErrorShown: (ErrorCode) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val legalState by legalViewModel.state.collectAsStateWithLifecycle()
    val visibleCatalogError = state.catalogError.takeUnless {
        state.entitlement.isPro || state.work == PaywallWork.Loading
    }
    LaunchedEffect(visibleCatalogError) { visibleCatalogError?.code?.let(onErrorShown) }
    LaunchedEffect(state.actionError) { state.actionError?.code?.let(onErrorShown) }
    val checkoutScope = rememberCoroutineScope()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PaywallEffect.Checkout -> {
                // Play can put this lifecycle below STARTED before its launch call returns.
                checkoutScope.launch { viewModel.onEvent(PaywallEvent.CheckoutResult(onPurchase(effect.offer))) }
            }
            PaywallEffect.Welcome -> onWelcome()
        }
    }
    PaywallContent(state, viewModel::onEvent, onClose, { legalViewModel.onEvent(AboutEvent.Read(it)) }, modifier)
    AboutReader(legalState, legalViewModel::onEvent)
    state.actionError?.let { message ->
        val dismiss = { viewModel.onEvent(PaywallEvent.DismissError) }
        AppDialog(message.copy(primaryAction = null, secondaryAction = null), { dismiss() }, dismiss)
    }
}

@Composable
private fun PaywallContent(
    state: PaywallState,
    onEvent: (PaywallEvent) -> Unit,
    onClose: () -> Unit,
    onLegal: (AboutDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Column(
        modifier.fillMaxSize().background(colors.background).safeDrawingPadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        PaywallHero(onClose = onClose)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            PaywallPlans(state, onEvent)
            if (state.entitlement.hasPendingPurchase) {
                Text(
                    text = stringResource(R.string.paywall_pending),
                    style = PaperloomTheme.typography.bodyMedium,
                    color = colors.content
                )
            }
            PaywallFooter(state.work, onEvent, onLegal)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaywallFooter(
    work: PaywallWork,
    onEvent: (PaywallEvent) -> Unit,
    onLegal: (AboutDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        AppTextButton(
            text = stringResource(
                if (work == PaywallWork.Restoring) R.string.paywall_restoring else R.string.paywall_restore
            ),
            onClick = { onEvent(PaywallEvent.Restore) },
            enabled = work == PaywallWork.Idle
        )
        AppTextButton(stringResource(R.string.about_terms), onClick = { onLegal(AboutDocument.Terms) })
        AppTextButton(stringResource(R.string.paywall_privacy), onClick = { onLegal(AboutDocument.Privacy) })
    }
}

@PreviewLightDark
@Composable
private fun PaywallPreview() {
    PaperloomTheme(reduceMotion = true) {
        PaywallContent(
            state = PaywallState(
                offers = listOf(ProOffer(ProPlan.Yearly, "₹599", 7), ProOffer(ProPlan.Monthly, "₹99")),
                entitlement = ProEntitlement(hasLoaded = true),
                work = PaywallWork.Idle
            ),
            onEvent = {},
            onClose = {},
            onLegal = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PaywallLoadingPreview() {
    PaperloomTheme(reduceMotion = true) { PaywallContent(PaywallState(), {}, {}, {}) }
}

@PreviewLightDark
@Composable
private fun PaywallUnavailablePreview() {
    PaperloomTheme(reduceMotion = true) {
        PaywallContent(
            PaywallState(work = PaywallWork.Idle, catalogError = AppError.BillingUnavailable().toUiMessage()),
            {},
            {},
            {}
        )
    }
}
