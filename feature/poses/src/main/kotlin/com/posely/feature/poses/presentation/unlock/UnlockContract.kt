package com.posely.feature.poses.presentation.unlock

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.feature.poses.presentation.unlock.model.UnlockNotice

data class UnlockUiState(
    val poseName: String = "",
    val unlockHours: Int = 24,
    val adsEnabled: Boolean = true,
    val isOnline: Boolean = true,
    val isWatchingAd: Boolean = false,
    val notice: UnlockNotice? = null,
) : UiState

sealed interface UnlockUiAction : UiAction {
    data object OnGoProClick : UnlockUiAction
    data object OnWatchAdClick : UnlockUiAction
    data object OnCloseClick : UnlockUiAction
}

sealed interface UnlockUiEffect : UiEffect {
    data object OpenPaywall : UnlockUiEffect
    data class Unlocked(val poseId: String, val variantKey: String) : UnlockUiEffect
    data object Close : UnlockUiEffect
}
