package com.posely.feature.onboarding.presentation.intro

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.settings.domain.repository.SettingsRepository
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class IntroViewModel(
    private val settings: SettingsRepository,
    private val analytics: Analytics,
) : BaseViewModel<IntroUiAction, IntroUiState, IntroUiEffect>(IntroUiState()) {

    override fun onAction(action: IntroUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            is IntroUiAction.OnGenderClick -> updateState { copy(gender = action.gender) }
            IntroUiAction.OnGetStartedClick -> finish()
        }
    }

    private fun finish() {
        if (currentState.isFinishing) return
        launchGuarded(
            onError = ::emitError,
            onStart = { updateState { copy(isFinishing = true) } },
            onComplete = { updateState { copy(isFinishing = false) } },
        ) {
            settings.setGenderPreference(currentState.gender)
            settings.setOnboardingDone()
            sendEffect(IntroUiEffect.Finish)
        }
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun IntroUiAction.analyticsEvent(): String? = when (this) {
    is IntroUiAction.OnGenderClick -> AnalyticsEvents.onboardingGenderClick(gender.name)
    IntroUiAction.OnGetStartedClick -> AnalyticsEvents.NEW_USER_DONE_CLICK
}
