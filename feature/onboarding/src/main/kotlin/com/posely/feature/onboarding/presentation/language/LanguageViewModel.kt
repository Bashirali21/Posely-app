package com.posely.feature.onboarding.presentation.language

import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.settings.domain.repository.SettingsRepository
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class LanguageViewModel(
    @InjectedParam fromSettings: Boolean,
    private val settings: SettingsRepository,
    private val analytics: Analytics,
) : BaseViewModel<LanguageUiAction, LanguageUiState, LanguageUiEffect>(
    LanguageUiState(selected = settings.getCurrentLanguage(), fromSettings = fromSettings),
) {

    override fun onAction(action: LanguageUiAction) {
        action.analyticsEvent()?.let(analytics::log)
        when (action) {
            is LanguageUiAction.OnLanguageClick -> updateState { copy(selected = action.language) }
            LanguageUiAction.OnContinueClick -> onContinue()
            LanguageUiAction.OnBackClick -> sendEffect(LanguageUiEffect.Close)
        }
    }

    private fun onContinue() {
        val language = currentState.selected ?: return
        // Navigate first: switching locale recreates the activity, and the restored
        // back stack then shows the next screen already in the new language.
        sendEffect(if (currentState.fromSettings) LanguageUiEffect.Close else LanguageUiEffect.OpenIntro)
        launchGuarded(onError = ::emitError) { settings.setLanguage(language) }
    }
}

/** The analytics event for an action; null when it isn't tracked. */
private fun LanguageUiAction.analyticsEvent(): String? = when (this) {
    is LanguageUiAction.OnLanguageClick -> AnalyticsEvents.languageClick(language.tag)
    LanguageUiAction.OnContinueClick -> AnalyticsEvents.LANGUAGE_CONTINUE_CLICK
    LanguageUiAction.OnBackClick -> null
}
