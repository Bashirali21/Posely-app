package com.posely.feature.onboarding.presentation.language

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.data.settings.domain.model.AppLanguage

data class LanguageUiState(
    val languages: List<AppLanguage> = AppLanguage.entries,
    val selected: AppLanguage? = null,
    val fromSettings: Boolean = false,
) : UiState

sealed interface LanguageUiAction : UiAction {
    data class OnLanguageClick(val language: AppLanguage) : LanguageUiAction
    data object OnContinueClick : LanguageUiAction
    data object OnBackClick : LanguageUiAction
}

sealed interface LanguageUiEffect : UiEffect {
    data object OpenIntro : LanguageUiEffect
    data object Close : LanguageUiEffect
}
