package com.posely.feature.onboarding.presentation.intro

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.data.settings.domain.model.GenderPreference

data class IntroUiState(
    val gender: GenderPreference = GenderPreference.Everyone,
    val isFinishing: Boolean = false,
) : UiState

sealed interface IntroUiAction : UiAction {
    data class OnGenderClick(val gender: GenderPreference) : IntroUiAction
    data object OnGetStartedClick : IntroUiAction
}

sealed interface IntroUiEffect : UiEffect {
    data object Finish : IntroUiEffect
}
