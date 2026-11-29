package com.posely.feature.paywall.presentation.paywall.model

import androidx.compose.runtime.Immutable
import com.posely.data.monetization.domain.model.PlanPeriod

/** UiModel trigger: derived "best value" flag and trial label per plan. */
@Immutable
data class PlanUiModel(
    val basePlanId: String,
    val price: String,
    val period: PlanPeriod,
    val freeTrialPeriod: String?,
    val isBestValue: Boolean,
)
