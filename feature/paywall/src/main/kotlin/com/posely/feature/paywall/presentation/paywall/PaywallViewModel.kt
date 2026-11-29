package com.posely.feature.paywall.presentation.paywall

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.monetization.domain.model.PaywallPlan
import com.posely.data.monetization.domain.model.PlanPeriod
import com.posely.data.monetization.domain.model.PurchaseOutcome
import com.posely.data.monetization.domain.repository.BillingRepository
import com.posely.data.monetization.domain.repository.NetworkStatusRepository
import com.posely.feature.paywall.presentation.paywall.model.PlanUiModel
import kotlinx.coroutines.Job
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class PaywallViewModel(
    private val billing: BillingRepository,
    private val network: NetworkStatusRepository,
    private val analytics: Analytics,
) : BaseViewModel<PaywallUiAction, PaywallUiState, PaywallUiEffect>(PaywallUiState()) {

    private var plans: List<PaywallPlan> = emptyList()
    private var loadJob: Job? = null

    init {
        load()
        launchGuarded(onError = ::emitError) {
            network.getIsOnlineStream().collect { online ->
                updateState { copy(isOnline = online) }
                // Coming back online after a failed first load retries by itself.
                if (online && currentState.error != null && plans.isEmpty()) load()
            }
        }
    }

    init {
        analytics.log(AnalyticsEvents.PAYWALL_VIEW)
    }

    override fun onAction(action: PaywallUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            is PaywallUiAction.OnPlanClick -> updateState { copy(selectedBasePlanId = action.basePlanId) }
            PaywallUiAction.OnContinueClick -> purchase()
            PaywallUiAction.OnRestoreClick -> restore()
            PaywallUiAction.OnCloseClick -> sendEffect(PaywallUiEffect.Close)
            PaywallUiAction.OnRetryClick -> load()
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        loadJob = launchGuarded(
            onError = { error -> updateState { copy(isLoading = false, error = error) } },
            onStart = { updateState { copy(isLoading = true, error = null) } },
        ) {
            plans = billing.getPlans()
            val yearly = plans.firstOrNull { it.period == PlanPeriod.Year }?.basePlanId
//            updateState {
//                copy(
//                    isLoading = false,
//                    plans = plans.map { it.toUiModel(isBestValue = it.basePlanId == yearly && plans.size > 1) },
//                    // Preselect the best value so one tap on Continue buys it.
//                    selectedBasePlanId = yearly ?: plans.firstOrNull()?.basePlanId,
//                )
//            }
        }
    }

    private fun purchase() {
        if (!currentState.isOnline) return
        val plan = plans.firstOrNull { it.basePlanId == currentState.selectedBasePlanId } ?: return
        if (currentState.isPurchasing) return
        launchGuarded(
            onError = ::emitError,
            onStart = { updateState { copy(isPurchasing = true) } },
            onComplete = { updateState { copy(isPurchasing = false) } },
        ) {
            when (billing.purchase(plan)) {
                PurchaseOutcome.Purchased -> sendEffect(PaywallUiEffect.Purchased)
                // Pending (e.g. cash payment at a shop) unlocks later on its own.
                PurchaseOutcome.Pending -> sendEffect(PaywallUiEffect.PaymentPending)
                PurchaseOutcome.Canceled -> Unit
            }
        }
    }

    private fun restore() {
        if (currentState.isRestoring) return
        launchGuarded(
            onError = ::emitError,
            onStart = { updateState { copy(isRestoring = true) } },
            onComplete = { updateState { copy(isRestoring = false) } },
        ) {
            sendEffect(if (billing.restore()) PaywallUiEffect.Purchased else PaywallUiEffect.NothingToRestore)
        }
    }

    private fun PaywallPlan.toUiModel(isBestValue: Boolean) = PlanUiModel(
        basePlanId = basePlanId,
        price = formattedPrice,
        period = period,
        freeTrialPeriod = freeTrialPeriod,
        isBestValue = isBestValue,
    )
}

/** The analytics event for an action; null when it isn't tracked. */
private fun PaywallUiAction.analyticsEvent(): String? = when (this) {
    PaywallUiAction.OnContinueClick -> AnalyticsEvents.PAYWALL_SUBSCRIBE_CLICK
    PaywallUiAction.OnRestoreClick -> AnalyticsEvents.PAYWALL_RESTORE_CLICK
    PaywallUiAction.OnCloseClick -> AnalyticsEvents.PAYWALL_CLOSE_CLICK
    else -> null
}
