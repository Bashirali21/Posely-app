package com.posely.feature.paywall.presentation.paywall

import com.posely.core.error.AppError
import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.feature.paywall.presentation.paywall.model.PlanUiModel

data class PaywallUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val plans: List<PlanUiModel> = emptyList(),
    val selectedBasePlanId: String? = null,
    val isPurchasing: Boolean = false,
    val isRestoring: Boolean = false,
    val isOnline: Boolean = true,
) : UiState

sealed interface PaywallUiAction : UiAction {
    data class OnPlanClick(val basePlanId: String) : PaywallUiAction
    data object OnContinueClick : PaywallUiAction
    data object OnRestoreClick : PaywallUiAction
    data object OnCloseClick : PaywallUiAction
    data object OnRetryClick : PaywallUiAction
}

sealed interface PaywallUiEffect : UiEffect {
    data object Purchased : PaywallUiEffect
    data object NothingToRestore : PaywallUiEffect
    data object PaymentPending : PaywallUiEffect
    data object Close : PaywallUiEffect
}
